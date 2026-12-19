package com.overunderleague.integration.bellmediaclient.api;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * @param seoIdentifier team slug, e.g. "chicago-bulls" (same slugs TSN uses)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ScheduleCompetitor(String seoIdentifier, Boolean hasWon) {
}
