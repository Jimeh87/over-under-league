package com.overunderleague.integration.clientbridge.bellmediaclient;

import com.overunderleague.core.overunder.Team;
import com.overunderleague.core.schedule.GameState;
import com.overunderleague.core.schedule.NbaGame;
import com.overunderleague.integration.bellmediaclient.BellMediaClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

import static com.overunderleague.integration.clientbridge.bellmediaclient.BellMediaClientNbaScheduleProvider.shortPeriod;
import static com.overunderleague.integration.clientbridge.bellmediaclient.BellMediaClientNbaScheduleProvider.toState;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/**
 * Runs the provider against real Bell Media schedule responses saved on 2026-12-19
 * (Dec 18: all final; Dec 19: all pre-game).
 */
class BellMediaClientNbaScheduleProviderTest {

	private static final String STANDINGS_URL = "https://example.test/v2/standings";
	private static final String SCHEDULE_URL = "https://example.test/v2/schedule?grouping={date}";
	private static final LocalDate DEC_18 = LocalDate.of(2026, 12, 18);
	private static final LocalDate DEC_19 = LocalDate.of(2026, 12, 19);

	private MockRestServiceServer server;
	private BellMediaClientNbaScheduleProvider provider;

	@BeforeEach
	void setUp() {
		RestTemplate restTemplate = new RestTemplate();
		server = MockRestServiceServer.bindTo(restTemplate).build();
		provider = new BellMediaClientNbaScheduleProvider(new BellMediaClient(restTemplate, STANDINGS_URL, SCHEDULE_URL));
	}

	@Test
	void mapsScheduledGames() {
		expectFixture(DEC_19);

		List<NbaGame> games = provider.getGames(DEC_19);

		assertThat(games).hasSize(4);
		NbaGame first = games.getFirst();
		assertThat(first.away()).isEqualTo(Team.TRAIL_BLAZERS);
		assertThat(first.home()).isEqualTo(Team.HORNETS);
		assertThat(first.startTime()).isEqualTo(Instant.parse("2026-12-19T23:00:00Z"));
		assertThat(first.state()).isEqualTo(GameState.SCHEDULED);
		assertThat(first.statusText()).isNull();
		assertThat(first.broadcast()).isNull();
		assertThat(first.awayWon()).isFalse();
		assertThat(first.homeWon()).isFalse();
		server.verify();
	}

	@Test
	void mapsTsnPlusBroadcast() {
		expectFixture(DEC_19);

		NbaGame bullsAtMavericks = find(provider.getGames(DEC_19), Team.BULLS, Team.MAVERICKS);

		assertThat(bullsAtMavericks.broadcast()).isEqualTo("TSN+");
	}

	@Test
	void mapsFinalsWithWinner() {
		expectFixture(DEC_18);

		List<NbaGame> games = provider.getGames(DEC_18);

		assertThat(games).hasSize(12);
		assertThat(games).allSatisfy(game -> {
			assertThat(game.state()).isEqualTo(GameState.FINAL);
			assertThat(game.statusText()).isEqualTo("Final");
		});
		NbaGame thunderAtHornets = find(games, Team.THUNDER, Team.HORNETS);
		assertThat(thunderAtHornets.homeWon()).isTrue();
		assertThat(thunderAtHornets.awayWon()).isFalse();
	}

	@Test
	void ordersByStartTime() {
		expectFixture(DEC_18);

		List<NbaGame> games = provider.getGames(DEC_18);

		assertThat(games).extracting(NbaGame::startTime).isSorted();
		assertThat(games.getLast().startTime()).isEqualTo(Instant.parse("2026-12-19T01:00:00Z"));
	}

	@Test
	void missingDateKeyMeansNoGames() {
		expectJson(DEC_19, "{}");

		assertThat(provider.getGames(DEC_19)).isEmpty();
	}

	@Test
	void skipsNonRegularSeasonAndUnknownTeams() {
		expectJson(DEC_19, """
				{"2026-12-19": [
				  {"seasonTypeId": 2, "event": {"dateGMT": "2026-12-19T23:00:00", "status": "Pre-Game", "statusId": 1,
				    "top": {"seoIdentifier": "chicago-bulls"}, "bottom": {"seoIdentifier": "dallas-mavericks"}}},
				  {"seasonTypeId": 1, "event": {"dateGMT": "2026-12-19T23:00:00", "status": "Pre-Game", "statusId": 1,
				    "top": {"seoIdentifier": "nope"}, "bottom": {"seoIdentifier": "dallas-mavericks"}}}
				]}
				""");

		assertThat(provider.getGames(DEC_19)).isEmpty();
	}

	@Test
	void malformedEventsAreSkippedNotFatal() {
		expectJson(DEC_19, """
				{"2026-12-19": [
				  null,
				  {"seasonTypeId": 1, "event": {"dateGMT": "not a time", "status": "Pre-Game", "statusId": 1,
				    "top": {"seoIdentifier": "orlando-magic"}, "bottom": {"seoIdentifier": "atlanta-hawks"}}},
				  {"seasonTypeId": 1, "event": {"dateGMT": "2026-12-20T01:00:00", "status": "Pre-Game", "statusId": 1,
				    "top": {"seoIdentifier": "chicago-bulls"}, "bottom": {"seoIdentifier": "dallas-mavericks"}}}
				]}
				""");

		List<NbaGame> games = provider.getGames(DEC_19);

		assertThat(games).extracting(NbaGame::away).containsExactly(Team.BULLS);
	}

	@Test
	void nullGamesListMeansNoGames() {
		expectJson(DEC_19, "{\"2026-12-19\": null}");

		assertThat(provider.getGames(DEC_19)).isEmpty();
	}

	@Test
	void gameNotYetStartedIsNeverLive() {
		RestTemplate restTemplate = new RestTemplate();
		MockRestServiceServer delayedServer = MockRestServiceServer.bindTo(restTemplate).build();
		Clock beforeTipOff = Clock.fixed(Instant.parse("2026-12-19T22:00:00Z"), ZoneOffset.UTC);
		BellMediaClientNbaScheduleProvider clockedProvider = new BellMediaClientNbaScheduleProvider(
				new BellMediaClient(restTemplate, STANDINGS_URL, SCHEDULE_URL), beforeTipOff);
		delayedServer.expect(requestTo("https://example.test/v2/schedule?grouping=" + DEC_19))
				.andRespond(withSuccess("""
						{"2026-12-19": [
						  {"seasonTypeId": 1, "event": {"dateGMT": "2026-12-19T23:00:00", "status": "Delayed", "statusId": 2,
						    "top": {"seoIdentifier": "chicago-bulls"}, "bottom": {"seoIdentifier": "dallas-mavericks"}}},
						  {"seasonTypeId": 1, "event": {"dateGMT": "2026-12-19T21:00:00", "status": "3rd Qtr 4:12", "statusId": 2,
						    "top": {"seoIdentifier": "orlando-magic"}, "bottom": {"seoIdentifier": "atlanta-hawks"}}}
						]}
						""", MediaType.APPLICATION_JSON));

		List<NbaGame> games = clockedProvider.getGames(DEC_19);

		NbaGame notStarted = find(games, Team.BULLS, Team.MAVERICKS);
		assertThat(notStarted.state()).isEqualTo(GameState.SCHEDULED);
		assertThat(notStarted.statusText()).isNull();
		NbaGame underway = find(games, Team.MAGIC, Team.HAWKS);
		assertThat(underway.state()).isEqualTo(GameState.LIVE);
		assertThat(underway.statusText()).isEqualTo("Q3");
	}

	@Test
	void toStateMapsStatuses() {
		assertThat(toState(1, "Pre-Game")).isEqualTo(GameState.SCHEDULED);
		assertThat(toState(4, "Final")).isEqualTo(GameState.FINAL);
		assertThat(toState(4, "Final/OT")).isEqualTo(GameState.FINAL);
		assertThat(toState(2, "3rd Qtr 4:12")).isEqualTo(GameState.LIVE);
		assertThat(toState(5, "Postponed")).isEqualTo(GameState.SCHEDULED);
		assertThat(toState(9, "Cancelled")).isEqualTo(GameState.SCHEDULED);
		assertThat(toState(3, "Suspended")).isEqualTo(GameState.SCHEDULED);
	}

	@Test
	void shortPeriodForLiveGames() {
		assertThat(shortPeriod("3rd Qtr 4:12")).isEqualTo("Q3");
		assertThat(shortPeriod("1st Quarter")).isEqualTo("Q1");
		assertThat(shortPeriod("Halftime")).isEqualTo("Half");
		assertThat(shortPeriod("End of 3rd Quarter")).isEqualTo("End Q3");
		assertThat(shortPeriod("OT 1:02")).isEqualTo("OT");
		assertThat(shortPeriod("2nd OT")).isEqualTo("2OT");
		assertThat(shortPeriod("Delayed")).isEqualTo("Live");
	}

	private static NbaGame find(List<NbaGame> games, Team away, Team home) {
		return games.stream()
				.filter(game -> game.away() == away && game.home() == home)
				.findFirst()
				.orElseThrow();
	}

	private void expectFixture(LocalDate date) {
		server.expect(requestTo("https://example.test/v2/schedule?grouping=" + date))
				.andExpect(method(GET))
				.andRespond(withSuccess(new ClassPathResource("bellmedia/nba-schedule-" + date + ".json"), MediaType.APPLICATION_JSON));
	}

	private void expectJson(LocalDate date, String json) {
		server.expect(requestTo("https://example.test/v2/schedule?grouping=" + date))
				.andExpect(method(GET))
				.andRespond(withSuccess(json, MediaType.APPLICATION_JSON));
	}
}
