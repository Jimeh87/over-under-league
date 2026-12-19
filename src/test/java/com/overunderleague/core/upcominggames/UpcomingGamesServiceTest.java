package com.overunderleague.core.upcominggames;

import com.overunderleague.controller.api.BackerDto;
import com.overunderleague.controller.api.GamePickDto;
import com.overunderleague.controller.api.GameSideDto;
import com.overunderleague.controller.api.UpcomingGameDto;
import com.overunderleague.controller.api.UpcomingGamesDto;
import com.overunderleague.controller.api.UserPickDto;
import com.overunderleague.controller.api.UserPicksDto;
import com.overunderleague.core.overunder.OverUnderService;
import com.overunderleague.core.overunder.OverUnderTeamDto;
import com.overunderleague.core.overunder.Team;
import com.overunderleague.core.schedule.GameState;
import com.overunderleague.core.schedule.NbaGame;
import com.overunderleague.core.schedule.NbaScheduleProvider;
import com.overunderleague.core.standing.NbaStandingsService;
import com.overunderleague.core.standing.NbaTeamStanding;
import com.overunderleague.core.userscore.UserPicksService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static com.overunderleague.controller.api.WagerType.OVER;
import static com.overunderleague.controller.api.WagerType.UNDER;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class UpcomingGamesServiceTest {

	private static final LocalDate DATE = LocalDate.of(2026, 12, 19);
	private static final Map<Team, String> LINES = Map.of(
			Team.HAWKS, "43.5",
			Team.MAGIC, "47.5",
			Team.TRAIL_BLAZERS, "40.5",
			Team.HORNETS, "30.5",
			Team.BULLS, "41.5",
			Team.MAVERICKS, "33.5",
			Team.KNICKS, "50.5",
			Team.NETS, "25.5");

	private final NbaScheduleProvider scheduleProvider = mock(NbaScheduleProvider.class);
	private final UserPicksService userPicksService = mock(UserPicksService.class);
	private final OverUnderService overUnderService = mock(OverUnderService.class);
	private final NbaStandingsService standingsService = mock(NbaStandingsService.class);
	private final UpcomingGamesService service = new UpcomingGamesService(scheduleProvider, userPicksService, overUnderService, standingsService);

	@BeforeEach
	void setUp() {
		when(overUnderService.get(any())).thenAnswer(invocation -> {
			Team team = invocation.getArgument(0);
			return OverUnderTeamDto.of(team, new BigDecimal(LINES.get(team)));
		});
		when(standingsService.getStandings()).thenReturn(List.of());
	}

	@Test
	void sideCarriesRecordLineAndPace() {
		games(scheduled(Team.MAGIC, Team.HAWKS, "2026-12-20T00:00:00Z"));
		picks(UserPicksDto.of("Jim", UserPickDto.of(Team.HAWKS, OVER)));
		standings(new Standing(Team.HAWKS, 16, 10), new Standing(Team.MAGIC, 14, 12));

		UpcomingGameDto game = onlyGame();

		// Pace is the record carried over 82 games: 16 × 82 / 26 = 50.46 → 50; 14 × 82 / 26 = 44.15 → 44
		assertThat(game.home()).extracting(GameSideDto::wins, GameSideDto::losses, GameSideDto::winOverUnder, GameSideDto::projectedWins)
				.containsExactly(16, 10, new BigDecimal("43.5"), 50);
		assertThat(game.away()).extracting(GameSideDto::wins, GameSideDto::losses, GameSideDto::winOverUnder, GameSideDto::projectedWins)
				.containsExactly(14, 12, new BigDecimal("47.5"), 44);
	}

	@Test
	void noGamesPlayedMeansNoPace() {
		games(scheduled(Team.MAGIC, Team.HAWKS, "2026-12-20T00:00:00Z"));
		picks(UserPicksDto.of("Jim", UserPickDto.of(Team.HAWKS, OVER)));
		standings(new Standing(Team.HAWKS, 0, 0), new Standing(Team.MAGIC, 0, 0));

		UpcomingGameDto game = onlyGame();

		assertThat(game.home()).extracting(GameSideDto::wins, GameSideDto::losses, GameSideDto::projectedWins)
				.containsExactly(0, 0, null);
	}

	@Test
	void teamMissingFromStandingsStillShowsItsLine() {
		games(scheduled(Team.MAGIC, Team.HAWKS, "2026-12-20T00:00:00Z"));
		picks(UserPicksDto.of("Jim", UserPickDto.of(Team.HAWKS, OVER)));
		standings(new Standing(Team.MAGIC, 14, 12));

		UpcomingGameDto game = onlyGame();

		assertThat(game.home()).extracting(GameSideDto::wins, GameSideDto::losses, GameSideDto::winOverUnder, GameSideDto::projectedWins)
				.containsExactly(null, null, new BigDecimal("43.5"), null);
	}

	@Test
	void overPickCheersOwnTeam() {
		games(scheduled(Team.MAGIC, Team.HAWKS, "2026-12-20T00:00:00Z"));
		picks(UserPicksDto.of("Jim", UserPickDto.of(Team.HAWKS, OVER)));

		UpcomingGameDto game = onlyGame();

		assertThat(game.away().teamNickname()).isEqualTo("Magic");
		assertThat(game.away().backers()).isEmpty();
		assertThat(game.home().teamNickname()).isEqualTo("Hawks");
		assertThat(game.home().backers()).containsExactly(
				new BackerDto("Jim", 0.47, List.of(new GamePickDto("Hawks", OVER, new BigDecimal("43.5")))));
	}

	@Test
	void underPickCheersOpponent() {
		games(scheduled(Team.TRAIL_BLAZERS, Team.HORNETS, "2026-12-19T23:00:00Z"));
		picks(UserPicksDto.of("Stu", UserPickDto.of(Team.TRAIL_BLAZERS, UNDER)));

		UpcomingGameDto game = onlyGame();

		assertThat(game.away().backers()).isEmpty();
		assertThat(game.home().backers()).extracting(BackerDto::userNickname, BackerDto::value)
				.containsExactly(tuple("Stu", 0.49));
	}

	@Test
	void memberOnBothSidesGetsSameNetUnderBoth() {
		games(scheduled(Team.MAGIC, Team.HAWKS, "2026-12-20T00:00:00Z"));
		picks(UserPicksDto.of("Jim", UserPickDto.of(Team.MAGIC, OVER), UserPickDto.of(Team.HAWKS, OVER)));

		UpcomingGameDto game = onlyGame();

		List<GamePickDto> bothPicks = List.of(
				new GamePickDto("Magic", OVER, new BigDecimal("47.5")),
				new GamePickDto("Hawks", OVER, new BigDecimal("43.5")));
		assertThat(game.away().backers()).containsExactly(new BackerDto("Jim", -0.11, bothPicks));
		assertThat(game.home().backers()).containsExactly(new BackerDto("Jim", -0.11, bothPicks));
	}

	@Test
	void gamesWithoutStakesAreLeftOut() {
		games(scheduled(Team.KNICKS, Team.NETS, "2026-12-20T00:30:00Z"));
		picks(UserPicksDto.of("Jim", UserPickDto.of(Team.HAWKS, OVER)));

		UpcomingGamesDto result = service.list(DATE);

		assertThat(result.date()).isEqualTo(DATE);
		assertThat(result.games()).isEmpty();
	}

	@Test
	void valuesRoundedToTwoDecimals() {
		games(scheduled(Team.BULLS, Team.MAVERICKS, "2026-12-20T01:00:00Z"));
		// Bulls Over 41.5 → 1 − 41.5/82 = 0.4939… ; Mavericks Under 33.5 if Bulls win → 33.5/82 = 0.4085…
		picks(UserPicksDto.of("Ann", UserPickDto.of(Team.BULLS, OVER)),
				UserPicksDto.of("Bea", UserPickDto.of(Team.MAVERICKS, UNDER)));

		UpcomingGameDto game = onlyGame();

		assertThat(game.away().backers()).extracting(BackerDto::value).containsExactly(0.49, 0.41);
	}

	@Test
	void sideCarriesWinnerFromFinal() {
		games(new NbaGame(Instant.parse("2026-12-19T23:00:00Z"), GameState.FINAL, "Final", null,
				Team.TRAIL_BLAZERS, Team.HORNETS, false, true));
		picks(UserPicksDto.of("Stu", UserPickDto.of(Team.TRAIL_BLAZERS, UNDER)));

		UpcomingGameDto game = onlyGame();

		assertThat(game.state()).isEqualTo(GameState.FINAL);
		assertThat(game.statusText()).isEqualTo("Final");
		assertThat(game.home().won()).isTrue();
		assertThat(game.away().won()).isFalse();
	}

	@Test
	void backersOrderedByValueThenName() {
		games(scheduled(Team.MAGIC, Team.HAWKS, "2026-12-20T00:00:00Z"));
		picks(UserPicksDto.of("Cal", UserPickDto.of(Team.HAWKS, OVER)),        // 0.47
				UserPicksDto.of("Bob", UserPickDto.of(Team.MAGIC, UNDER)),     // 47.5/82 = 0.58
				UserPicksDto.of("Amy", UserPickDto.of(Team.HAWKS, OVER)));     // 0.47

		UpcomingGameDto game = onlyGame();

		assertThat(game.home().backers()).extracting(BackerDto::userNickname).containsExactly("Bob", "Amy", "Cal");
	}

	@Test
	void gamesOrderedLiveThenScheduledThenFinal() {
		games(new NbaGame(Instant.parse("2026-12-19T22:00:00Z"), GameState.FINAL, "Final", null,
						Team.TRAIL_BLAZERS, Team.HORNETS, false, true),
				scheduled(Team.MAGIC, Team.HAWKS, "2026-12-20T00:00:00Z"),
				scheduled(Team.BULLS, Team.MAVERICKS, "2026-12-19T23:00:00Z"),
				new NbaGame(Instant.parse("2026-12-20T01:00:00Z"), GameState.LIVE, "Q3", null,
						Team.KNICKS, Team.NETS, false, false));
		picks(UserPicksDto.of("Jim", UserPickDto.of(Team.TRAIL_BLAZERS, UNDER), UserPickDto.of(Team.HAWKS, OVER),
				UserPickDto.of(Team.BULLS, OVER)),
				UserPicksDto.of("Kay", UserPickDto.of(Team.KNICKS, OVER)));

		List<UpcomingGameDto> games = service.list(DATE).games();

		assertThat(games).extracting(game -> game.home().teamNickname())
				.containsExactly("Nets", "Mavericks", "Hawks", "Hornets");
	}

	private UpcomingGameDto onlyGame() {
		List<UpcomingGameDto> games = service.list(DATE).games();
		assertThat(games).hasSize(1);
		return games.getFirst();
	}

	private void games(NbaGame... games) {
		when(scheduleProvider.getGames(DATE)).thenReturn(List.of(games));
	}

	private void picks(UserPicksDto... picks) {
		when(userPicksService.list()).thenReturn(List.of(picks));
	}

	private void standings(NbaTeamStanding... standings) {
		when(standingsService.getStandings()).thenReturn(List.of(standings));
	}

	private record Standing(Team team, int wins, int losses) implements NbaTeamStanding {
		@Override
		public Team getTeam() {
			return team;
		}

		@Override
		public int getWins() {
			return wins;
		}

		@Override
		public int getLosses() {
			return losses;
		}

		@Override
		public int getLastTenGameWins() {
			return 0;
		}
	}

	private static NbaGame scheduled(Team away, Team home, String startTime) {
		return new NbaGame(Instant.parse(startTime), GameState.SCHEDULED, null, null, away, home, false, false);
	}
}
