package com.overunderleague.core.overunderpace;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static com.overunderleague.controller.api.WagerType.OVER;
import static com.overunderleague.controller.api.WagerType.UNDER;
import static com.overunderleague.core.overunderpace.ResultValueCalculator.move;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class ResultValueCalculatorTest {

	@Test
	void overGainsOneMinusLinePaceOnWin() {
		assertThat(move(new BigDecimal("41"), OVER, true)).isCloseTo(0.5, within(1e-9));
	}

	@Test
	void overLosesLinePaceOnLoss() {
		assertThat(move(new BigDecimal("41"), OVER, false)).isCloseTo(-0.5, within(1e-9));
	}

	@Test
	void underGainsLinePaceOnLoss() {
		assertThat(move(new BigDecimal("62.5"), UNDER, false)).isCloseTo(62.5 / 82, within(1e-9));
	}

	@Test
	void underLosesOnWin() {
		assertThat(move(new BigDecimal("62.5"), UNDER, true)).isCloseTo(-(1 - 62.5 / 82), within(1e-9));
	}
}
