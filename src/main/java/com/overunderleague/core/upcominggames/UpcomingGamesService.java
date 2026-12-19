package com.overunderleague.core.upcominggames;

import com.overunderleague.controller.api.BackerDto;
import com.overunderleague.controller.api.GamePickDto;
import com.overunderleague.controller.api.GameSideDto;
import com.overunderleague.controller.api.UpcomingGameDto;
import com.overunderleague.controller.api.UpcomingGamesDto;
import com.overunderleague.controller.api.UserPickDto;
import com.overunderleague.controller.api.UserPicksDto;
import com.overunderleague.controller.api.WagerType;
import com.overunderleague.core.overunder.OverUnderService;
import com.overunderleague.core.overunder.Team;
import com.overunderleague.core.overunderpace.PaceCalculator;
import com.overunderleague.core.overunderpace.ResultValueCalculator;
import com.overunderleague.core.schedule.NbaGame;
import com.overunderleague.core.schedule.NbaScheduleProvider;
import com.overunderleague.core.standing.NbaStandingsService;
import com.overunderleague.core.standing.NbaTeamStanding;
import com.overunderleague.core.userscore.UserPicksService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

import static java.util.stream.Collectors.toMap;

/**
 * Joins the day's schedule with the league's picks: for each game, who is cheering for which side and
 * what that side winning is worth to them.
 */
@Service
@RequiredArgsConstructor
public class UpcomingGamesService {

	private static final Comparator<BackerDto> BY_VALUE_THEN_NAME = Comparator
			.comparingDouble(BackerDto::value).reversed()
			.thenComparing(BackerDto::userNickname);

	private static final Comparator<UpcomingGameDto> LIVE_THEN_SCHEDULED_THEN_FINAL = Comparator
			.comparingInt((UpcomingGameDto game) -> switch (game.state()) {
				case LIVE -> 0;
				case SCHEDULED -> 1;
				case FINAL -> 2;
			})
			.thenComparing(UpcomingGameDto::startTime);

	private final NbaScheduleProvider nbaScheduleProvider;
	private final UserPicksService userPicksService;
	private final OverUnderService overUnderService;
	private final NbaStandingsService nbaStandingsService;

	public UpcomingGamesDto list(LocalDate date) {
		List<UserPicksDto> members = userPicksService.list();
		List<NbaGame> scheduled = nbaScheduleProvider.getGames(date);
		Map<Team, NbaTeamStanding> standings = nbaStandingsService.getStandings().stream()
				.collect(toMap(NbaTeamStanding::getTeam, Function.identity(), (first, second) -> first));
		List<UpcomingGameDto> games = scheduled.stream()
				.map(game -> toGame(game, members, standings))
				.filter(game -> !game.away().backers().isEmpty() || !game.home().backers().isEmpty())
				.sorted(LIVE_THEN_SCHEDULED_THEN_FINAL)
				.toList();
		return new UpcomingGamesDto(date, games);
	}

	private UpcomingGameDto toGame(NbaGame game, List<UserPicksDto> members, Map<Team, NbaTeamStanding> standings) {
		return new UpcomingGameDto(game.startTime(), game.state(), game.statusText(), game.broadcast(),
				side(game, game.away(), game.awayWon(), members, standings.get(game.away())),
				side(game, game.home(), game.homeWon(), members, standings.get(game.home())));
	}

	private GameSideDto side(NbaGame game, Team side, boolean won, List<UserPicksDto> members, NbaTeamStanding standing) {
		List<BackerDto> backers = members.stream()
				.map(member -> backer(game, side, member))
				.flatMap(Optional::stream)
				.sorted(BY_VALUE_THEN_NAME)
				.toList();
		if (standing == null) {
			return new GameSideDto(side.getNickname(), won, null, null, line(side), null, backers);
		}
		return new GameSideDto(side.getNickname(), won, standing.getWins(), standing.getLosses(), line(side),
				projectedWins(standing), backers);
	}

	/** The team's record carried over a full season, or null before it has played. */
	private static Integer projectedWins(NbaTeamStanding standing) {
		int played = standing.getWins() + standing.getLosses();
		if (played == 0) {
			return null;
		}
		return BigDecimal.valueOf((long) standing.getWins() * PaceCalculator.TOTAL_GAMES)
				.divide(BigDecimal.valueOf(played), 0, RoundingMode.HALF_UP)
				.intValueExact();
	}

	private Optional<BackerDto> backer(NbaGame game, Team side, UserPicksDto member) {
		List<UserPickDto> picksInGame = member.getUserPicks().stream()
				.filter(pick -> pick.getTeam() == game.away() || pick.getTeam() == game.home())
				.toList();
		if (picksInGame.stream().noneMatch(pick -> cheersFor(pick, side))) {
			return Optional.empty();
		}
		double value = picksInGame.stream()
				.mapToDouble(pick -> ResultValueCalculator.move(line(pick.getTeam()), pick.getWagerType(), pick.getTeam() == side))
				.sum();
		List<GamePickDto> picks = picksInGame.stream()
				.map(pick -> new GamePickDto(pick.getTeam().getNickname(), pick.getWagerType(), line(pick.getTeam())))
				.toList();
		return Optional.of(new BackerDto(member.getUserNickname(), round(value), picks));
	}

	/** An Over pick cheers for its own team; an Under pick for the opponent. */
	private static boolean cheersFor(UserPickDto pick, Team side) {
		return (pick.getTeam() == side) == (pick.getWagerType() == WagerType.OVER);
	}

	private BigDecimal line(Team team) {
		return overUnderService.get(team).getWinOverUnder();
	}

	private static double round(double value) {
		return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).doubleValue();
	}
}
