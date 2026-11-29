package io.github.huydangtruong.immortalcultivation.illusion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.huydangtruong.immortalcultivation.technique.illusion.FarmRules;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class FarmRulesTest {
	@Test
	void tillsAGapWithThreeOrFourFarmlandSides() {
		assertFalse(FarmRules.tills(2));
		assertTrue(FarmRules.tills(3));
		assertTrue(FarmRules.tills(4));
	}

	@Test
	void plantsTheMostCommonNeighbourCropItHas() {
		List<String> around = Arrays.asList("wheat", "carrot", "carrot", null, "potato", "carrot", "potato", "potato", "potato");
		assertEquals("potato", FarmRules.preferred(around, Set.of("wheat", "carrot", "potato")::contains));
		assertEquals("carrot", FarmRules.preferred(around, Set.of("wheat", "carrot")::contains), "no potato seeds: the next most common");
		assertNull(FarmRules.preferred(around, Set.of("beetroot")::contains), "none of them: any seed");
		assertNull(FarmRules.preferred(List.<String>of(), s -> true));
	}
}
