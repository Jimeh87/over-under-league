package com.overunderleague.controller.api;

import lombok.Data;
import lombok.experimental.Accessors;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Data
@Accessors(chain = true)
public class UserStandingDto {
	private String userNickname;
	/** One decimal place. */
	private BigDecimal points;
	/** The points at season's end if every team keeps its current record, one decimal place. */
	private BigDecimal projectedPoints;
	private TeamTemperatureDto temperature;
	private List<UserTeamScoreDto> teamScores = new ArrayList<>();
}
