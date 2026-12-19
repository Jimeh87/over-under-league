package com.overunderleague.controller;

import com.overunderleague.controller.api.UpcomingGamesDto;
import com.overunderleague.core.upcominggames.UpcomingGamesService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.ZoneId;

/**
 * Today's games with each league member's stake. The page sends its own local date, so the day rolls
 * over at the viewer's midnight; without one, the league's home time zone decides.
 */
@Slf4j
@RequestMapping("/api/upcoming-games")
@RestController
@RequiredArgsConstructor
public class UpcomingGamesController {

	private static final ZoneId DEFAULT_ZONE = ZoneId.of("America/Toronto");

	private final UpcomingGamesService upcomingGamesService;

	@GetMapping
	public UpcomingGamesDto list(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
		LocalDate day = date != null ? date : LocalDate.now(DEFAULT_ZONE);
		try {
			return upcomingGamesService.list(day);
		} catch (RestClientException e) {
			log.warn("Couldn't fetch the NBA schedule for {}: {}", day, e.getMessage());
			throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "NBA schedule unavailable", e);
		}
	}
}
