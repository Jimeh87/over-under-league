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
	/** Where the points are headed at season's end, one decimal place: see PaceCalculator#calculateProjectedFinal. */
	private BigDecimal projectedPoints;
	private TeamTemperatureDto temperature;
	private List<UserTeamScoreDto> teamScores = new ArrayList<>();
}
