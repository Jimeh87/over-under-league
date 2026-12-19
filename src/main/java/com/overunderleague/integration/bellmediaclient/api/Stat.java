package com.overunderleague.integration.bellmediaclient.api;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record Stat(String value) {
}
