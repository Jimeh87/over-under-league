package com.overunderleague.integration.clientbridge.bellmediaclient;

import com.overunderleague.core.overunder.Team;
import com.overunderleague.core.standing.NbaTeamStanding;
import com.overunderleague.integration.bellmediaclient.api.CompetitorStanding;
import com.overunderleague.integration.bellmediaclient.api.Stat;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class BellMediaClientNbaStandingAdapter implements NbaTeamStanding {

	private final CompetitorStanding standing;

	@Override
	public Team getTeam() {
		String slug = standing.competitor().seoIdentifier();
		return Team.findByTsnSlug(slug)
				.orElseThrow(() -> new IllegalArgumentException(
						"Cannot resolve Bell Media team to NBA Team enum: name='" + standing.competitor().name()
						+ "', seoIdentifier='" + slug + "'"));
	}

	@Override
	public int getWins() {
		return Integer.parseInt(standing.stats().wins().value().trim());
	}

	@Override
	public int getLosses() {
		return Integer.parseInt(standing.stats().losses().value().trim());
	}

	@Override
	public int getLastTenGameWins() {
		Stat lastTen = standing.stats().lastTenGamesRecord();
		if (lastTen == null || lastTen.value() == null || !lastTen.value().contains("-")) {
			return 0;
		}
		return Integer.parseInt(lastTen.value().split("-")[0].trim());
	}
}
