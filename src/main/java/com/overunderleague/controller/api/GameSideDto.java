package com.overunderleague.controller.api;

import java.math.BigDecimal;
import java.util.List;

/**
 * One team in a game, where it stands against its line, and the league members cheering for it.
 * {@code wins}, {@code losses} and {@code projectedWins} are null when the standings have no row for the team;
 * {@code projectedWins} (the record carried over a full season) is also null before its first game.
 */
public record GameSideDto(String teamNickname, boolean won, Integer wins, Integer losses, BigDecimal winOverUnder,
						  Integer projectedWins, List<BackerDto> backers) {
}
