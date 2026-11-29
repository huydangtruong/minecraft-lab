package io.github.huydangtruong.immortalcultivation.sort;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.huydangtruong.immortalcultivation.sort.SortRules.Group;
import io.github.huydangtruong.immortalcultivation.sort.SortRules.Key;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class SortRulesTest {
	private static List<Key> sorted(Key... keys) {
		List<Key> l = new ArrayList<>(List.of(keys));
		l.sort(SortRules.ORDER);
		return l;
	}

	@Test
	void groupsComeInOrder() {
		Key food = Key.item(Group.FOOD, 1, false, 1, "");
		Key sword = Key.item(Group.WEAPON, 900, false, 1, "");
		Key rune = Key.rune("sharpness", 1, 1);
		Key block = Key.item(Group.BLOCK, 5, false, 64, "");
		Key mod = Key.item(Group.MOD, 0, false, 1, "");
		assertEquals(List.of(sword, block, food, rune, mod), sorted(mod, rune, food, block, sword));
	}

	@Test
	void runesByGroupThenTypeThenHigherLevel() {
		Key prot2 = Key.rune("protection", 2, 1);
		Key sharp1 = Key.rune("sharpness", 1, 1);
		Key sharp5 = Key.rune("sharpness", 5, 1);
		Key smite3 = Key.rune("smite", 3, 1);
		Key eff1 = Key.rune("efficiency", 1, 1);
		Key power9 = Key.rune("power", 9, 1);
		// attack (sharpness 5, 1, smite), armor, ranged, tool
		assertEquals(List.of(sharp5, sharp1, smite3, prot2, power9, eff1), sorted(eff1, power9, sharp1, prot2, smite3, sharp5));
	}

	@Test
	void sameItemEnchantedFirstThenBiggerStack() {
		Key plain = Key.item(Group.MATERIAL, 7, false, 64, "a");
		Key small = Key.item(Group.MATERIAL, 7, false, 3, "a");
		Key shiny = Key.item(Group.MATERIAL, 7, true, 1, "b");
		Key other = Key.item(Group.MATERIAL, 6, false, 1, "");
		assertEquals(List.of(other, shiny, plain, small), sorted(small, plain, shiny, other));
	}

	@Test
	void everyRuneKindHasItsTypesListed() {
		for (String t : SortRules.RUNE_TYPES) {
			assertEquals(true, SortRules.runeKindIndex(t) >= 0, t);
		}
		assertEquals(SortRules.RUNE_TYPES.size(), SortRules.runeTypeIndex("unknown_mod_enchant"));
	}
}
