package com.overunderleague.controller;

import com.overunderleague.core.overunder.Team;
import com.overunderleague.core.schedule.GameState;
import com.overunderleague.core.schedule.NbaGame;

import java.time.Instant;
import java.util.List;

/**
 * A fixed day of games against the real 2026 picks, so /api/upcoming-games can be pinned in a fixture.
 * Covers upcoming (with and without a TV channel), live and finished games, a head-to-head game with
 * members on both sides, a member with two picks in one game, and a game nobody has a stake in.
 */
final class StubSchedule {

	private StubSchedule() {
	}

	static List<NbaGame> dec19() {
		return List.of(
				// Stu: Trail Blazers Under
				new NbaGame(Instant.parse("2026-12-19T23:00:00Z"), GameState.SCHEDULED, null, null,
						Team.TRAIL_BLAZERS, Team.HORNETS, false, false),
				// Jim has two picks in one game (Grizzlies Under + Rockets Over); Stu: Grizzlies Over
				new NbaGame(Instant.parse("2026-12-19T23:00:00Z"), GameState.FINAL, "Final", null,
						Team.GRIZZLIES, Team.ROCKETS, false, true),
				// Nobody has a stake: left out
				new NbaGame(Instant.parse("2026-12-20T00:00:00Z"), GameState.SCHEDULED, null, null,
						Team.KNICKS, Team.MAGIC, false, false),
				// Head to head: Stu Pacers Over, Justin Spurs Under vs Mark Spurs Over, Landon Pacers Under
				new NbaGame(Instant.parse("2026-12-20T00:30:00Z"), GameState.LIVE, "Q3", null,
						Team.PACERS, Team.SPURS, false, false),
				// Brennan Mavericks Under vs Mark Bulls Under
				new NbaGame(Instant.parse("2026-12-20T01:00:00Z"), GameState.SCHEDULED, null, "TSN+",
						Team.BULLS, Team.MAVERICKS, false, false));
	}
}
