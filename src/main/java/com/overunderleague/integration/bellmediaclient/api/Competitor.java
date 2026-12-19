package com.overunderleague.integration.bellmediaclient.api;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * @param seoIdentifier team slug, e.g. "oklahoma-city-thunder" (same slugs TSN uses)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record Competitor(String name, String seoIdentifier) {
}
