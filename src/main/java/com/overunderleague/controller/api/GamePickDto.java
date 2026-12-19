package com.overunderleague.controller.api;

import java.math.BigDecimal;

public record GamePickDto(String teamNickname, WagerType wager, BigDecimal winOverUnder) {
}
