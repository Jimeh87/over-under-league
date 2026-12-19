package com.overunderleague.controller.api;

import java.time.LocalDate;
import java.util.List;

/**
 * Today's games that at least one league member has a stake in: live first, then upcoming by start time, then finished.
 */
public record UpcomingGamesDto(LocalDate date, List<UpcomingGameDto> games) {
}
