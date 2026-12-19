package com.overunderleague.core.overunderpace;

import com.overunderleague.controller.api.WagerType;

import java.math.BigDecimal;

/**
 * How much one game's result moves a single pick, in the same units the standings score in
 * (wins above or below the pace the line implies).
 */
public final class ResultValueCalculator {

	private ResultValueCalculator() {
	}

	/**
	 * An Over pick gains {@code 1 − line/82} when its team wins and loses {@code line/82} when it loses;
	 * an Under pick moves by the negatives. Unrounded.
	 */
	public static double move(BigDecimal line, WagerType wager, boolean teamWins) {
		double expectedWinShare = line.doubleValue() / PaceCalculator.TOTAL_GAMES;
		double overMove = teamWins ? 1 - expectedWinShare : -expectedWinShare;
		return wager == WagerType.OVER ? overMove : -overMove;
	}
}
