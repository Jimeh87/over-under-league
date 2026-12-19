package com.overunderleague.core.schedule;

import com.overunderleague.core.overunder.Team;

import java.time.Instant;

/**
 * One NBA game on the schedule.
 *
 * @param statusText the feed's status for finished games ("Final"), the short period for live ones ("Q3"),
 *                   and the status of a postponed, cancelled or suspended game; null for an ordinary upcoming game
 * @param broadcast  TV channel when the feed lists one ("TSN+"), else null
 */
public record NbaGame(Instant startTime, GameState state, String statusText, String broadcast,
					  Team away, Team home, boolean awayWon, boolean homeWon) {
}
