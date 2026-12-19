package com.overunderleague.core.overunderpace;

import lombok.Builder;

@Builder
public class PaceCalculator {

	public static final int TOTAL_GAMES = 82;

	private final double wins;
	private final double loses;
	private final double overUnder;

	public int calculate() {
		return calculate(TOTAL_GAMES);
	}

	public int calculate(int totalGames) {
		return (int) Math.round(calculateExact(totalGames));
	}

	/** Wins ahead of (or behind, if negative) the line's pace so far, unrounded. */
	public double calculateExact() {
		return calculateExact(TOTAL_GAMES);
	}

	public double calculateExact(int totalGames) {
		double overUnderWinPercentage = overUnder / totalGames;
		double currentTotalGames = wins + loses;
		double currentWinPercentage = currentTotalGames != 0 ? wins / currentTotalGames : overUnderWinPercentage;

		return (currentWinPercentage - overUnderWinPercentage) * currentTotalGames;
	}
}
