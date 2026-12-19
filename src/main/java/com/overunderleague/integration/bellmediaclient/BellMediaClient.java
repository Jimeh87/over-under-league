package com.overunderleague.integration.bellmediaclient;

import com.overunderleague.integration.bellmediaclient.api.BellMediaStandings;
import com.overunderleague.integration.bellmediaclient.api.ScheduleEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Reads NBA standings and the schedule from the Bell Media sports feed that powers TSN's NBA pages
 * (https://www.tsn.ca/nba/standings/). Plain JSON, no browser required.
 */
@Slf4j
@Component
public class BellMediaClient {

	private static final ParameterizedTypeReference<Map<String, List<ScheduleEvent>>> SCHEDULE_TYPE =
			new ParameterizedTypeReference<>() {
			};

	private final RestTemplate restTemplate;
	private final String standingsUrl;
	private final String scheduleUrl;

	public BellMediaClient(RestTemplate restTemplate,
						   @Value("${app.bellmediaclient.standingsUrl}") String standingsUrl,
						   @Value("${app.bellmediaclient.scheduleUrl}") String scheduleUrl) {
		this.restTemplate = restTemplate;
		this.standingsUrl = standingsUrl;
		this.scheduleUrl = scheduleUrl;
	}

	@Cacheable("bellMediaStandings")
	public BellMediaStandings findCurrentStandings() {
		log.info("Fetching NBA standings from Bell Media");
		return restTemplate.getForObject(standingsUrl, BellMediaStandings.class);
	}

	/**
	 * The games on one date, keyed by date ("2026-12-19"); the key is absent on a day without games.
	 */
	@Cacheable("bellMediaSchedule")
	public Map<String, List<ScheduleEvent>> findSchedule(LocalDate date) {
		log.info("Fetching NBA schedule for {} from Bell Media", date);
		Map<String, List<ScheduleEvent>> schedule = restTemplate
				.exchange(scheduleUrl, HttpMethod.GET, null, SCHEDULE_TYPE, date.toString())
				.getBody();
		return schedule != null ? schedule : Map.of();
	}
}
