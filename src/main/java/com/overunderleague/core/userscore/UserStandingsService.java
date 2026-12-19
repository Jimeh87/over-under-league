package com.overunderleague.core.userscore;

import com.overunderleague.controller.api.*;
import com.overunderleague.core.overunder.Team;
import com.overunderleague.core.overunderpace.OverUnderTeamPaceService;
import com.overunderleague.core.overunderpace.PaceCalculator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import static java.util.stream.Collectors.toList;
import static java.util.stream.Collectors.toMap;

/**
 * The league table. Points are wins ahead of (Over) or behind (Under) each line's pace, kept unrounded until
 * shown: each pick and each total is rounded to one decimal on its own, and the table is ordered by the
 * unrounded totals, so rounding never reorders it.
 */
@Service
@RequiredArgsConstructor
public class UserStandingsService {

	private final OverUnderTeamPaceService overUnderTeamPaceService;
	private final UserPicksService userPicksService;
	private final TeamTemperatureService teamTemperatureService;

	public List<UserStandingDto> list() {
		Map<Team, OverUnderTeamPaceDto> teamPaceByTeam = getTeamPaceByTeam();

		return userPicksService.list()
				.stream()
				.map(userPick -> toUserScore(userPick, toUserTeamScores(userPick, teamPaceByTeam)))
				.sorted(Comparator.comparingDouble(Scored<UserStandingDto>::exactPoints).reversed())
				.map(Scored::dto)
				.collect(toList());
	}

	private Map<Team, OverUnderTeamPaceDto> getTeamPaceByTeam() {
		return overUnderTeamPaceService.list()
				.stream()
				.collect(toMap(OverUnderTeamPaceDto::getTeam, Function.identity()));
	}

	private List<Scored<UserTeamScoreDto>> toUserTeamScores(UserPicksDto userPick, Map<Team, OverUnderTeamPaceDto> teamPaceByTeam) {
		return userPick.getUserPicks()
				.stream()
				.map(pick -> toUserTeamScore(pick, teamPaceByTeam.get(pick.getTeam())))
				.sorted(Comparator.comparingDouble(Scored<UserTeamScoreDto>::exactPoints).reversed())
				.collect(toList());
	}

	private Scored<UserTeamScoreDto> toUserTeamScore(UserPickDto pick, OverUnderTeamPaceDto teamPace) {
		double points = pick.getWagerType().toPoints(exactPace(teamPace));
		return new Scored<>(new UserTeamScoreDto()
				.setTeam(pick.getTeam())
				.setTeamNickname(teamPace.getTeamNickname())
				.setWager(pick.getWagerType())
				.setWinOverUnder(teamPace.getWinOverUnder())
				.setWins(teamPace.getWins())
				.setLoses(teamPace.getLoses())
				.setTemperature(teamTemperatureService.get(pick, teamPace))
				.setPoints(oneDecimal(points)), points);
	}

	private Scored<UserStandingDto> toUserScore(UserPicksDto userPick, List<Scored<UserTeamScoreDto>> userTeamScores) {
		double points = userTeamScores.stream().mapToDouble(Scored::exactPoints).sum();
		List<UserTeamScoreDto> teamScores = userTeamScores.stream().map(Scored::dto).collect(toList());
		double projectedPoints = teamScores.stream().mapToDouble(UserStandingsService::projectedPoints).sum();
		return new Scored<>(new UserStandingDto()
				.setUserNickname(userPick.getUserNickname())
				.setPoints(oneDecimal(points))
				.setProjectedPoints(oneDecimal(projectedPoints))
				.setTemperature(calculateUserTemperature(teamScores))
				.setTeamScores(teamScores), points);
	}

	private TeamTemperatureDto calculateUserTemperature(List<UserTeamScoreDto> userTeamScores) {
		return teamTemperatureService.get(userTeamScores.stream()
				.map(UserTeamScoreDto::getTemperature)
				.collect(toList()));
	}

	private static double exactPace(OverUnderTeamPaceDto teamPace) {
		return PaceCalculator.builder()
				.wins(teamPace.getWins())
				.loses(teamPace.getLoses())
				.overUnder(teamPace.getWinOverUnder().doubleValue())
				.build()
				.calculateExact();
	}

	private static double projectedPoints(UserTeamScoreDto teamScore) {
		double projected = PaceCalculator.builder()
				.wins(teamScore.getWins())
				.loses(teamScore.getLoses())
				.overUnder(teamScore.getWinOverUnder().doubleValue())
				.build()
				.calculateProjectedFinal();
		return teamScore.getWager().toPoints(projected);
	}

	private static BigDecimal oneDecimal(double points) {
		return BigDecimal.valueOf(points).setScale(1, RoundingMode.HALF_UP);
	}

	/** A row as shown, with the unrounded points it is ordered by. */
	private record Scored<T>(T dto, double exactPoints) {
	}
}
