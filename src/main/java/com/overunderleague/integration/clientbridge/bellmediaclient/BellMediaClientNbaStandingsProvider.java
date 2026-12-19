package com.overunderleague.integration.clientbridge.bellmediaclient;

import com.overunderleague.core.standing.NbaStandingsProvider;
import com.overunderleague.core.standing.NbaTeamStanding;
import com.overunderleague.integration.bellmediaclient.BellMediaClient;
import com.overunderleague.integration.bellmediaclient.api.ConferenceStandings;
import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.stream.Collectors;

@RequiredArgsConstructor
public class BellMediaClientNbaStandingsProvider implements NbaStandingsProvider {

	private final BellMediaClient bellMediaClient;

	@Override
	public List<NbaTeamStanding> getStandings() {
		return bellMediaClient.findCurrentStandings()
				.conferenceStandings()
				.stream()
				.map(ConferenceStandings::competitorStandings)
				.flatMap(List::stream)
				.map(BellMediaClientNbaStandingAdapter::new)
				.collect(Collectors.toList());
	}

}
