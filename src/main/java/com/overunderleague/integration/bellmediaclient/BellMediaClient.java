package com.overunderleague.integration.bellmediaclient;

import com.overunderleague.integration.bellmediaclient.api.BellMediaStandings;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

/**
 * Reads NBA standings from the Bell Media sports feed that powers the TSN standings page
 * (https://www.tsn.ca/nba/standings/). Plain JSON, no browser required.
 */
@Slf4j
@Component
public class BellMediaClient {

	private final RestTemplate restTemplate;
	private final String standingsUrl;

	public BellMediaClient(RestTemplate restTemplate,
						   @Value("${app.bellmediaclient.standingsUrl}") String standingsUrl) {
		this.restTemplate = restTemplate;
		this.standingsUrl = standingsUrl;
	}

	@Cacheable("bellMediaStandings")
	public BellMediaStandings findCurrentStandings() {
		log.info("Fetching NBA standings from Bell Media");
		return restTemplate.getForObject(standingsUrl, BellMediaStandings.class);
	}
}
