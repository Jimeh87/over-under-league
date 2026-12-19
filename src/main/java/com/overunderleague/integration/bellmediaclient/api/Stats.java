package com.overunderleague.integration.bellmediaclient.api;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * @param lastTenGamesRecord e.g. "8-2"
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record Stats(Stat wins, Stat losses, Stat lastTenGamesRecord) {
}
