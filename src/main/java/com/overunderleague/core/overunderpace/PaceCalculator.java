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

	/**
	 * Wins above (or below, if negative) the line at the end of the season if the team keeps its current record:
	 * the record carried over all 82 games, minus the line. Zero before the team's first game.
	 */
	public double calculateProjectedFinal() {
		double played = wins + loses;
		if (played == 0) {
			return 0;
		}
		return wins / played * TOTAL_GAMES - overUnder;
	}
}
