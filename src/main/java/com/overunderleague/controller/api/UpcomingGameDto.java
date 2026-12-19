package com.overunderleague.controller.api;

import com.overunderleague.core.schedule.GameState;

import java.time.Instant;

public record UpcomingGameDto(Instant startTime, GameState state, String statusText, String broadcast,
							  GameSideDto away, GameSideDto home) {
}
