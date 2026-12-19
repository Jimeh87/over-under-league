package com.overunderleague.core.schedule;

import java.time.LocalDate;
import java.util.List;

@FunctionalInterface
public interface NbaScheduleProvider {
	/** Regular-season games on that date, ordered by start time. */
	List<NbaGame> getGames(LocalDate date);
}
