package io.github.huydangtruong.immortalcultivation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.huydangtruong.immortalcultivation.food.FoodRules;
import io.github.huydangtruong.immortalcultivation.sanctuary.SanctuaryRules;
import org.junit.jupiter.api.Test;

class SanctuaryRulesTest {
	@Test
	void sideGrowsOnePerDiamondUpTo128() {
		assertEquals(32, SanctuaryRules.side(0));
		assertEquals(33, SanctuaryRules.side(1));
		assertEquals(128, SanctuaryRules.side(96));
		assertEquals(128, SanctuaryRules.side(500));
	}

	@Test
	void squareIsCentredOnTheStar() {
		int count = 0;
		for (int x = -100; x <= 100; x++) {
			if (SanctuaryRules.covers(0, 0, 0, x, 0)) {
				count++;
			}
		}
		assertEquals(32, count);
		assertTrue(SanctuaryRules.covers(0, 0, 0, -16, 15));
		assertFalse(SanctuaryRules.covers(0, 0, 0, 16, 0));
		assertFalse(SanctuaryRules.covers(0, 0, 0, 0, -17));
		assertTrue(SanctuaryRules.covers(0, 0, 1, 16, -16), "33: 16 on both sides");
	}

	@Test
	void absorbsUpTo96() {
		assertEquals(64, SanctuaryRules.absorb(0, 64));
		assertEquals(32, SanctuaryRules.absorb(64, 40));
		assertEquals(0, SanctuaryRules.absorb(96, 5));
	}

	@Test
	void saturationCapIs50() {
		assertEquals(30f, FoodRules.saturationAfter(0f, FoodRules.STEAK_SATURATION));
		assertEquals(50f, FoodRules.saturationAfter(30f, FoodRules.MUTTON_SATURATION));
	}
}
