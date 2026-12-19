package com.overunderleague.controller;

import com.overunderleague.core.overunder.Team;
import com.overunderleague.core.standing.NbaTeamStanding;

import java.util.Arrays;
import java.util.List;

/**
 * Deterministic standings for all 30 teams, so API output can be pinned in fixtures.
 * Derived from the enum ordinal: every team differs and some are ahead of, some behind, their line.
 * Two teams have early-season records so null and zero-game output is pinned too.
 */
final class StubStandings {

	private StubStandings() {
	}

	static List<NbaTeamStanding> thirtyTeams() {
		return Arrays.stream(Team.values())
				.<NbaTeamStanding>map(StubStandings::standing)
				.toList();
	}

	private static NbaTeamStanding standing(Team team) {
		return switch (team) {
			// Early-season records: no games yet, and fewer than 10 games (temperature percentages are null)
			case BUCKS -> new Standing(team, 0, 0, 0);
			case BULLS -> new Standing(team, 3, 4, 3);
			default -> new Standing(team,
					5 + team.ordinal() % 20,
					25 - team.ordinal() % 20 - team.ordinal() % 3,
					team.ordinal() % 11);
		};
	}

	private record Standing(Team team, int wins, int losses, int lastTenGameWins) implements NbaTeamStanding {
		@Override
		public Team getTeam() {
			return team;
		}

		@Override
		public int getWins() {
			return wins;
		}

		@Override
		public int getLosses() {
			return losses;
		}

		@Override
		public int getLastTenGameWins() {
			return lastTenGameWins;
		}
	}
}
