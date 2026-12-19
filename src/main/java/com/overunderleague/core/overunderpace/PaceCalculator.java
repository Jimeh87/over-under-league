package com.overunderleague.core.overunderpace;

import lombok.Builder;

@Builder
public class PaceCalculator {

	public static final int TOTAL_GAMES = 82;
	/**
	 * How many games of results the preseason line is worth when projecting a team's final wins. Early on a record
	 * is a small sample, so the line counts as about this many games played at its own rate; by season's end the
	 * record has taken over. Chosen from how far preseason win totals typically miss (around 7 wins over 82 games).
	 */
	static final int LINE_WEIGHT_IN_GAMES = 30;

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
	 * Projected wins above (or below, if negative) the line at the end of the season: the wins so far plus the
	 * remaining games at a rate blending the record with the line ({@link #LINE_WEIGHT_IN_GAMES}).
	 */
	public double calculateProjectedFinal() {
		double played = wins + loses;
		double lineRate = overUnder / TOTAL_GAMES;
		double blendedRate = (wins + LINE_WEIGHT_IN_GAMES * lineRate) / (played + LINE_WEIGHT_IN_GAMES);
		return wins + (TOTAL_GAMES - played) * blendedRate - overUnder;
	}
}
