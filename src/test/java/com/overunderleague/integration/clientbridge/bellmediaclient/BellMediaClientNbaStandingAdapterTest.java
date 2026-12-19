package com.overunderleague.integration.clientbridge.bellmediaclient;

import com.overunderleague.core.overunder.Team;
import com.overunderleague.integration.bellmediaclient.api.Competitor;
import com.overunderleague.integration.bellmediaclient.api.CompetitorStanding;
import com.overunderleague.integration.bellmediaclient.api.Stat;
import com.overunderleague.integration.bellmediaclient.api.Stats;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BellMediaClientNbaStandingAdapterTest {

	@Test
	void parsesWinsLossesAndLastTen() {
		var adapter = adapter("boston-celtics", "19", "8", "8-2");

		assertThat(adapter.getWins()).isEqualTo(19);
		assertThat(adapter.getLosses()).isEqualTo(8);
		assertThat(adapter.getLastTenGameWins()).isEqualTo(8);
	}

	@Test
	void lastTenDefaultsToZeroWhenMissing() {
		assertThat(adapter("boston-celtics", "0", "0", null).getLastTenGameWins()).isZero();
		assertThat(adapter("boston-celtics", "0", "0", "").getLastTenGameWins()).isZero();
		assertThat(adapterWithoutLastTen("boston-celtics").getLastTenGameWins()).isZero();
	}

	@Test
	void resolvesTeamBySeoIdentifier() {
		assertThat(adapter("boston-celtics", "0", "0", "0-0").getTeam()).isEqualTo(Team.CELTICS);
		assertThat(adapter("philadelphia-76ers", "0", "0", "0-0").getTeam()).isEqualTo(Team.SEVENTY_SIXERS);
		assertThat(adapter("portland-trail-blazers", "0", "0", "0-0").getTeam()).isEqualTo(Team.TRAIL_BLAZERS);
		assertThat(adapter("oklahoma-city-thunder", "0", "0", "0-0").getTeam()).isEqualTo(Team.THUNDER);
	}

	@Test
	void throwsForUnknownTeam() {
		assertThatThrownBy(() -> adapter("unknown-fc", "0", "0", "0-0").getTeam())
				.isInstanceOf(IllegalArgumentException.class)
				.hasMessageContaining("unknown-fc");
	}

	private static BellMediaClientNbaStandingAdapter adapter(String seoIdentifier, String wins, String losses, String lastTen) {
		return new BellMediaClientNbaStandingAdapter(new CompetitorStanding(
				new Competitor("Some Team", seoIdentifier),
				new Stats(new Stat(wins), new Stat(losses), new Stat(lastTen))));
	}

	private static BellMediaClientNbaStandingAdapter adapterWithoutLastTen(String seoIdentifier) {
		return new BellMediaClientNbaStandingAdapter(new CompetitorStanding(
				new Competitor("Some Team", seoIdentifier),
				new Stats(new Stat("0"), new Stat("0"), null)));
	}
}
