package com.overunderleague.integration.bellmediaclient.api;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * @param callLetters e.g. "TSNP" (TSN+)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record BroadcastStation(String callLetters) {
}
