package com.overunderleague.integration.clientbridge.bellmediaclient;

import com.overunderleague.core.overunder.Team;
import com.overunderleague.core.schedule.GameState;
import com.overunderleague.core.schedule.NbaGame;
import com.overunderleague.core.schedule.NbaScheduleProvider;
import com.overunderleague.integration.bellmediaclient.BellMediaClient;
import com.overunderleague.integration.bellmediaclient.api.BroadcastStation;
import com.overunderleague.integration.bellmediaclient.api.ScheduleCompetitor;
import com.overunderleague.integration.bellmediaclient.api.ScheduleEvent;
import com.overunderleague.integration.bellmediaclient.api.ScheduleEventDetail;
import lombok.extern.slf4j.Slf4j;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Slf4j
public class BellMediaClientNbaScheduleProvider implements NbaScheduleProvider {

	private static final int REGULAR_SEASON = 1;
	private static final int PRE_GAME = 1;
	private static final int FINAL = 4;
	private static final Pattern QUARTER = Pattern.compile("(\\d)(?:st|nd|rd|th)?\\s*(?:qtr|quarter)");
	private static final Pattern OVERTIME = Pattern.compile("\\b(?:(\\d)(?:st|nd|rd|th)?\\s*)?ot\\b");

	private final BellMediaClient bellMediaClient;
	private final Clock clock;

	public BellMediaClientNbaScheduleProvider(BellMediaClient bellMediaClient) {
		this(bellMediaClient, Clock.systemUTC());
	}

	BellMediaClientNbaScheduleProvider(BellMediaClient bellMediaClient, Clock clock) {
		this.bellMediaClient = bellMediaClient;
		this.clock = clock;
	}

	@Override
	public List<NbaGame> getGames(LocalDate date) {
		List<ScheduleEvent> events = bellMediaClient.findSchedule(date).get(date.toString());
		if (events == null) {
			return List.of();
		}
		Instant now = clock.instant();
		return events.stream()
				.filter(Objects::nonNull)
				.filter(event -> Objects.equals(event.seasonTypeId(), REGULAR_SEASON) && event.event() != null)
				.map(ScheduleEvent::event)
				.map(event -> toGame(event, now))
				.flatMap(Optional::stream)
				.sorted(Comparator.comparing(NbaGame::startTime))
				.toList();
	}

	private static Optional<NbaGame> toGame(ScheduleEventDetail event, Instant now) {
		Optional<Team> away = team(event.top());
		Optional<Team> home = team(event.bottom());
		Optional<Instant> startTime = startTime(event.dateGMT());
		if (away.isEmpty() || home.isEmpty() || startTime.isEmpty()) {
			return Optional.empty();
		}
		GameState state = toState(event.statusId(), event.status());
		if (state == GameState.LIVE && startTime.get().isAfter(now)) {
			// An unfamiliar status before tip-off ("Delayed", "TBD", ...) is not a live game
			state = GameState.SCHEDULED;
		}
		return Optional.of(new NbaGame(
				startTime.get(),
				state,
				statusText(state, event.status()),
				broadcast(event.broadcastStations()),
				away.get(),
				home.get(),
				won(event.top()),
				won(event.bottom())));
	}

	/** {@code dateGMT} is UTC without a zone; an unreadable one drops just that game, not the whole day. */
	private static Optional<Instant> startTime(String dateGMT) {
		if (dateGMT == null) {
			return Optional.empty();
		}
		try {
			return Optional.of(LocalDateTime.parse(dateGMT).toInstant(ZoneOffset.UTC));
		} catch (DateTimeParseException e) {
			log.warn("Skipping a game with an unreadable start time [{}]", dateGMT);
			return Optional.empty();
		}
	}

	static GameState toState(Integer statusId, String status) {
		String lower = status == null ? "" : status.toLowerCase(Locale.ROOT);
		if (Objects.equals(statusId, PRE_GAME)) {
			return GameState.SCHEDULED;
		}
		if (Objects.equals(statusId, FINAL) || lower.startsWith("final")) {
			return GameState.FINAL;
		}
		if (isOffSchedule(lower)) {
			return GameState.SCHEDULED;
		}
		return GameState.LIVE;
	}

	/**
	 * The live period only, without the clock, so a page left open never shows a stale time:
	 * "3rd Qtr 4:12" → "Q3", "Halftime" → "Half", "End of 3rd Quarter" → "End Q3", "2nd OT" → "2OT".
	 */
	static String shortPeriod(String status) {
		String lower = status == null ? "" : status.toLowerCase(Locale.ROOT).trim();
		if (lower.contains("half")) {
			return "Half";
		}
		String prefix = lower.startsWith("end") ? "End " : "";
		Matcher quarter = QUARTER.matcher(lower);
		if (quarter.find()) {
			return prefix + "Q" + quarter.group(1);
		}
		Matcher overtime = OVERTIME.matcher(lower);
		if (overtime.find()) {
			String number = overtime.group(1);
			return prefix + (number == null || number.equals("1") ? "OT" : number + "OT");
		}
		return "Live";
	}

	private static String statusText(GameState state, String status) {
		return switch (state) {
			case LIVE -> shortPeriod(status);
			case FINAL -> status;
			case SCHEDULED -> status != null && isOffSchedule(status.toLowerCase(Locale.ROOT)) ? status : null;
		};
	}

	private static boolean isOffSchedule(String lowerStatus) {
		return lowerStatus.contains("postpon") || lowerStatus.contains("cancel") || lowerStatus.contains("suspend");
	}

	private static String broadcast(List<BroadcastStation> stations) {
		if (stations == null || stations.isEmpty()) {
			return null;
		}
		String names = stations.stream()
				.map(BroadcastStation::callLetters)
				.filter(Objects::nonNull)
				.map(callLetters -> callLetters.equals("TSNP") ? "TSN+" : callLetters)
				.distinct()
				.collect(Collectors.joining(", "));
		return names.isEmpty() ? null : names;
	}

	private static Optional<Team> team(ScheduleCompetitor competitor) {
		return competitor == null || competitor.seoIdentifier() == null
				? Optional.empty()
				: Team.findByTsnSlug(competitor.seoIdentifier());
	}

	private static boolean won(ScheduleCompetitor competitor) {
		return Boolean.TRUE.equals(competitor.hasWon());
	}
}
