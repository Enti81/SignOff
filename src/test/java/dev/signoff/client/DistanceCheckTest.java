package dev.signoff.client;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class DistanceCheckTest {
	@Test
	void zeroDistanceDisablesTheCheck() {
		assertFalse(DistanceCheck.isBeyond(100.0, 64.0, 100.0, 0.0, 64.0, 0.0, 0.0));
	}

	@Test
	void pointInsideDistanceIsKept() {
		assertFalse(DistanceCheck.isBeyond(63.0, 64.0, 0.0, 0.0, 64.0, 0.0, 64.0));
	}

	@Test
	void pointAtDistanceBoundaryIsKept() {
		assertFalse(DistanceCheck.isBeyond(64.0, 64.0, 0.0, 0.0, 64.0, 0.0, 64.0));
	}

	@Test
	void pointBeyondDistanceIsSkipped() {
		assertTrue(DistanceCheck.isBeyond(65.0, 64.0, 0.0, 0.0, 64.0, 0.0, 64.0));
	}

	@Test
	void diagonalDistanceUsesSquaredRange() {
		assertTrue(DistanceCheck.isBeyond(50.0, 64.0, 50.0, 0.0, 64.0, 0.0, 64.0));
		assertFalse(DistanceCheck.isBeyond(30.0, 64.0, 30.0, 0.0, 64.0, 0.0, 64.0));
	}

	@Test
	void shortCircuitsInputs() {
		assertFalse(DistanceCheck.isBeyond(Double.NaN, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0));
	}
}
