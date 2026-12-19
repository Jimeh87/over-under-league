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
import com.overunderleague.core.overunderpace.ResultValueCalculator;
import com.overunderleague.core.schedule.NbaGame;
import com.overunderleague.core.schedule.NbaScheduleProvider;
import com.overunderleague.core.userscore.UserPicksService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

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

	public UpcomingGamesDto list(LocalDate date) {
		List<UserPicksDto> members = userPicksService.list();
		List<UpcomingGameDto> games = nbaScheduleProvider.getGames(date).stream()
				.map(game -> toGame(game, members))
				.filter(game -> !game.away().backers().isEmpty() || !game.home().backers().isEmpty())
				.sorted(LIVE_THEN_SCHEDULED_THEN_FINAL)
				.toList();
		return new UpcomingGamesDto(date, games);
	}

	private UpcomingGameDto toGame(NbaGame game, List<UserPicksDto> members) {
		return new UpcomingGameDto(game.startTime(), game.state(), game.statusText(), game.broadcast(),
				side(game, game.away(), game.awayWon(), members),
				side(game, game.home(), game.homeWon(), members));
	}

	private GameSideDto side(NbaGame game, Team side, boolean won, List<UserPicksDto> members) {
		List<BackerDto> backers = members.stream()
				.map(member -> backer(game, side, member))
				.flatMap(Optional::stream)
				.sorted(BY_VALUE_THEN_NAME)
				.toList();
		return new GameSideDto(side.getNickname(), won, backers);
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
