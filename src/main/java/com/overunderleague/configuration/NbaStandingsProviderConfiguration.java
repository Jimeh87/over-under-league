package com.overunderleague.configuration;

import com.overunderleague.core.schedule.NbaScheduleProvider;
import com.overunderleague.core.standing.NbaStandingsProvider;
import com.overunderleague.integration.bellmediaclient.BellMediaClient;
import com.overunderleague.integration.clientbridge.bellmediaclient.BellMediaClientNbaScheduleProvider;
import com.overunderleague.integration.clientbridge.bellmediaclient.BellMediaClientNbaStandingsProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class NbaStandingsProviderConfiguration {

	@Bean
	public NbaStandingsProvider nbaStandingsProvider(BellMediaClient bellMediaClient) {
		return new BellMediaClientNbaStandingsProvider(bellMediaClient);
	}

	@Bean
	public NbaScheduleProvider nbaScheduleProvider(BellMediaClient bellMediaClient) {
		return new BellMediaClientNbaScheduleProvider(bellMediaClient);
	}

}
