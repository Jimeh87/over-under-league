package com.overunderleague.configuration;

import com.overunderleague.core.standing.NbaStandingsProvider;
import com.overunderleague.integration.bellmediaclient.BellMediaClient;
import com.overunderleague.integration.clientbridge.bellmediaclient.BellMediaClientNbaStandingsProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class NbaStandingsProviderConfiguration {

	@Bean
	public NbaStandingsProvider nbaStandingsProvider(BellMediaClient bellMediaClient) {
		return new BellMediaClientNbaStandingsProvider(bellMediaClient);
	}

}
