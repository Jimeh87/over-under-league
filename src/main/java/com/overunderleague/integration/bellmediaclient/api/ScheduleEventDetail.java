package com.overunderleague.integration.bellmediaclient.api;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/**
 * @param dateGMT start time in UTC without a zone, e.g. "2026-12-19T23:00:00"
 * @param status  "Pre-Game", "Final", ...
 * @param statusId 1 pre-game, 4 final
 * @param top     away team
 * @param bottom  home team
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ScheduleEventDetail(String dateGMT, String status, Integer statusId,
								  List<BroadcastStation> broadcastStations,
								  ScheduleCompetitor top, ScheduleCompetitor bottom) {
}
