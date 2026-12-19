package com.overunderleague.integration.bellmediaclient.api;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * @param seasonTypeId 1 for regular season
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ScheduleEvent(Integer seasonTypeId, ScheduleEventDetail event) {
}
