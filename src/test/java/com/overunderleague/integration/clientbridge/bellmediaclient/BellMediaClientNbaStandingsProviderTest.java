package com.overunderleague.integration.clientbridge.bellmediaclient;

import com.overunderleague.core.overunder.Team;
import com.overunderleague.core.standing.NbaTeamStanding;
import com.overunderleague.integration.bellmediaclient.BellMediaClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.http.HttpMethod.GET;

/**
 * Runs the provider against a real Bell Media response saved on 2026-12-18.
 */
class BellMediaClientNbaStandingsProviderTest {

	private static final String URL = "https://example.test/v2/standings/basketball/nba/conference";

	private MockRestServiceServer server;
	private BellMediaClientNbaStandingsProvider provider;

	@BeforeEach
	void setUp() {
		RestTemplate restTemplate = new RestTemplate();
		server = MockRestServiceServer.bindTo(restTemplate).build();
		provider = new BellMediaClientNbaStandingsProvider(new BellMediaClient(restTemplate, URL, "https://example.test/v2/schedule?grouping={date}"));
	}

	@Test
	void returnsAllThirtyTeamsOnce() {
		expectFixture();

		List<NbaTeamStanding> standings = provider.getStandings();

		assertThat(standings).hasSize(30);
		assertThat(standings).extracting(NbaTeamStanding::getTeam)
				.containsExactlyInAnyOrderElementsOf(Arrays.asList(Team.values()));
		server.verify();
	}

	@Test
	void mapsRecordsFromBothConferences() {
		expectFixture();

		List<NbaTeamStanding> standings = provider.getStandings();

		assertStanding(standings, Team.CELTICS, 19, 8, 8);       // Eastern
		assertStanding(standings, Team.BUCKS, 5, 23, 3);         // Eastern
		assertStanding(standings, Team.SPURS, 23, 5, 8);         // Western
		assertStanding(standings, Team.CLIPPERS, 5, 20, 1);      // Western
	}

	private void expectFixture() {
		server.expect(requestTo(URL)).andExpect(method(GET))
				.andRespond(withSuccess(new ClassPathResource("bellmedia/nba-conference-standings.json"), MediaType.APPLICATION_JSON));
	}

	private static void assertStanding(List<NbaTeamStanding> standings, Team team, int wins, int losses, int lastTen) {
		NbaTeamStanding standing = standings.stream().filter(s -> s.getTeam() == team).findFirst().orElseThrow();
		assertThat(standing.getWins()).as("%s wins", team).isEqualTo(wins);
		assertThat(standing.getLosses()).as("%s losses", team).isEqualTo(losses);
		assertThat(standing.getLastTenGameWins()).as("%s last ten", team).isEqualTo(lastTen);
	}
}
