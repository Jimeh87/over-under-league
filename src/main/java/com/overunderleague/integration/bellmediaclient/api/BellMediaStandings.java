package com.overunderleague.integration.bellmediaclient.api;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record BellMediaStandings(List<ConferenceStandings> conferenceStandings) {
}
