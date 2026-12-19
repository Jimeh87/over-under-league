package com.overunderleague.core.userscore;

import com.overunderleague.controller.api.OverUnderTeamPaceDto;
import com.overunderleague.controller.api.UserPickDto;
import com.overunderleague.controller.api.UserPicksDto;
import com.overunderleague.controller.api.UserStandingDto;
import com.overunderleague.controller.api.UserTeamScoreDto;
import com.overunderleague.core.overunder.Team;
import com.overunderleague.core.overunderpace.OverUnderTeamPaceService;
import com.overunderleague.core.overunderpace.PaceCalculator;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static com.overunderleague.controller.api.WagerType.OVER;
import static com.overunderleague.controller.api.WagerType.UNDER;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class UserStandingsServiceTest {

	private final OverUnderTeamPaceService teamPaceService = mock(OverUnderTeamPaceService.class);
	private final UserPicksService userPicksService = mock(UserPicksService.class);
	private final UserStandingsService service = new UserStandingsService(teamPaceService, userPicksService, new TeamTemperatureService());

	// Every team below is 6–4. Against a 45.5 line: 6 − 45.5 × 10/82 = +0.4512 wins ahead of the line.
	private static final double JUST_UNDER_HALF = 45.5;
	// Against a 44.5 line: 6 − 44.5 × 10/82 = +0.5732.
	private static final double JUST_OVER_HALF = 44.5;
	// Against a 50.5 line: 6 − 50.5 × 10/82 = −0.1585.
	private static final double BEHIND = 50.5;

	@Test
	void pointsShowOneDecimal() {
		teams(team(Team.KNICKS, JUST_OVER_HALF));
		picks(UserPicksDto.of("Bob", UserPickDto.of(Team.KNICKS, OVER)),
				UserPicksDto.of("Cal", UserPickDto.of(Team.KNICKS, UNDER)));

		List<UserStandingDto> standings = service.list();

		assertThat(standings).extracting(UserStandingDto::getUserNickname, UserStandingDto::getPoints)
				.containsExactly(tuple("Bob", new BigDecimal("0.6")), tuple("Cal", new BigDecimal("-0.6")));
	}

	@Test
	void totalIsRoundedOnceAfterAddingUpThePicks() {
		teams(team(Team.CELTICS, JUST_UNDER_HALF), team(Team.HEAT, JUST_UNDER_HALF),
				team(Team.HAWKS, JUST_UNDER_HALF), team(Team.MAGIC, JUST_UNDER_HALF), team(Team.KNICKS, JUST_OVER_HALF));
		picks(UserPicksDto.of("Ann", UserPickDto.of(Team.CELTICS, OVER), UserPickDto.of(Team.HEAT, OVER),
						UserPickDto.of(Team.HAWKS, OVER), UserPickDto.of(Team.MAGIC, OVER)),
				UserPicksDto.of("Bob", UserPickDto.of(Team.KNICKS, OVER)),
				UserPicksDto.of("Cal", UserPickDto.of(Team.KNICKS, UNDER)));

		List<UserStandingDto> standings = service.list();

		// Ann: 4 × 0.4512 = 1.805 → 1.8 (adding up the per-pick 0.5s would give 2.0; rounding each pick to a whole number gave 0)
		assertThat(standings).extracting(UserStandingDto::getUserNickname, UserStandingDto::getPoints)
				.containsExactly(tuple("Ann", new BigDecimal("1.8")), tuple("Bob", new BigDecimal("0.6")), tuple("Cal", new BigDecimal("-0.6")));
	}

	@Test
	void eachPickShowsItsOwnPointsToOneDecimal() {
		teams(team(Team.CELTICS, JUST_UNDER_HALF), team(Team.KNICKS, JUST_OVER_HALF));
		picks(UserPicksDto.of("Ann", UserPickDto.of(Team.CELTICS, OVER), UserPickDto.of(Team.KNICKS, UNDER)));

		UserStandingDto ann = service.list().getFirst();

		assertThat(ann.getTeamScores()).extracting(UserTeamScoreDto::getTeam, UserTeamScoreDto::getPoints)
				.containsExactly(tuple(Team.CELTICS, new BigDecimal("0.5")), tuple(Team.KNICKS, new BigDecimal("-0.6")));
	}

	@Test
	void equalShownTotalsAreOrderedByTheUnroundedTotal() {
		teams(team(Team.CELTICS, JUST_UNDER_HALF), team(Team.HEAT, BEHIND), team(Team.KNICKS, JUST_OVER_HALF));
		picks(UserPicksDto.of("Eve", UserPickDto.of(Team.KNICKS, OVER)),                                      // 0.5732 → 0.6
				UserPicksDto.of("Fay", UserPickDto.of(Team.CELTICS, OVER), UserPickDto.of(Team.HEAT, UNDER)));   // 0.4512 + 0.1585 = 0.6097 → 0.6

		List<UserStandingDto> standings = service.list();

		assertThat(standings).extracting(UserStandingDto::getUserNickname, UserStandingDto::getPoints)
				.containsExactly(tuple("Fay", new BigDecimal("0.6")), tuple("Eve", new BigDecimal("0.6")));
	}

	@Test
	void projectedFinalAddsUpEachPicksProjection() {
		teams(team(Team.CELTICS, JUST_UNDER_HALF), team(Team.KNICKS, JUST_OVER_HALF));
		picks(UserPicksDto.of("Ann", UserPickDto.of(Team.CELTICS, OVER), UserPickDto.of(Team.KNICKS, UNDER)),
				UserPicksDto.of("Bob", UserPickDto.of(Team.KNICKS, OVER)));

		List<UserStandingDto> standings = service.list();

		// 6–4 paces to 49.2 wins: Celtics Over 49.2 − 45.5 = +3.7, Knicks Under −(49.2 − 44.5) = −4.7; Ann −1.0, Bob +4.7
		assertThat(standings).extracting(UserStandingDto::getUserNickname, UserStandingDto::getProjectedPoints)
				.containsExactlyInAnyOrder(tuple("Ann", new BigDecimal("-1.0")), tuple("Bob", new BigDecimal("4.7")));
	}

	private void teams(OverUnderTeamPaceDto... teams) {
		when(teamPaceService.list()).thenReturn(List.of(teams));
	}

	private void picks(UserPicksDto... picks) {
		when(userPicksService.list()).thenReturn(List.of(picks));
	}

	private static OverUnderTeamPaceDto team(Team team, double line) {
		int wins = 6;
		int losses = 4;
		return new OverUnderTeamPaceDto()
				.setTeam(team)
				.setTeamNickname(team.getNickname())
				.setWinOverUnder(BigDecimal.valueOf(line))
				.setWins(wins)
				.setLoses(losses)
				.setWinsInLastTenGames(wins)
				.setPaceInLastTenGames(0)
				.setPace(PaceCalculator.builder().wins(wins).loses(losses).overUnder(line).build().calculate());
	}
}
