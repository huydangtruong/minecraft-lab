package io.github.huydangtruong.immortalcultivation.sort;

import io.github.huydangtruong.immortalcultivation.rune.RuneRules;
import java.util.Comparator;
import java.util.List;

/**
 * D294: the order of the Sort button. Pure Java: the Minecraft side turns each stack into a {@link Key}, merges equal stacks
 * first, then sorts with {@link #ORDER}. Empty slots go to the end.
 */
public final class SortRules {
	private SortRules() {}

	/** Groups in the order they appear. */
	public enum Group { WEAPON, TOOL, ARMOR, BLOCK, MATERIAL, FOOD, POTION, RUNE, BOOK, MOD }

	/** Rune groups in order (RuneRules.kind). */
	public static final List<String> RUNE_KINDS = List.of("attack", "armor", "ranged", "tool", "other");

	/** Rune types inside each group, in this order; types not listed come after, A to Z. */
	public static final List<String> RUNE_TYPES = List.of(
		"sharpness", "smite", "bane_of_arthropods", "fire_aspect", "knockback", "looting", "sweeping_edge", "density", "breach",
		"wind_burst",
		"protection", "fire_protection", "blast_protection", "projectile_protection", "thorns", "feather_falling", "respiration",
		"depth_strider", "frost_walker", "soul_speed", "swift_sneak",
		"power", "punch", "quick_charge", "piercing", "loyalty", "riptide", "impaling", "lunge", "throw_power",
		"efficiency", "fortune", "unbreaking", "lure", "luck_of_the_sea");

	/**
	 * One stack's place. itemOrder = the item's registry number (keeps similar items together, like the creative tabs);
	 * rune fields are only used in the RUNE group (runeType = enchantment id path, runeLevel = rune level).
	 */
	public record Key(Group group, int itemOrder, String runeType, int runeLevel, boolean enchanted, int count, String tie) {
		public static Key item(Group group, int itemOrder, boolean enchanted, int count, String tie) {
			return new Key(group, itemOrder, "", 0, enchanted, count, tie);
		}

		public static Key rune(String enchantmentPath, int level, int count) {
			return new Key(Group.RUNE, 0, enchantmentPath, level, false, count, "");
		}
	}

	public static int runeKindIndex(String enchantmentPath) {
		return RUNE_KINDS.indexOf(RuneRules.kind(enchantmentPath));
	}

	public static int runeTypeIndex(String enchantmentPath) {
		int i = RUNE_TYPES.indexOf(enchantmentPath);
		return i < 0 ? RUNE_TYPES.size() : i;
	}

	/**
	 * Group; runes: rune group, rune type, higher level first; other items: item, enchanted first, bigger stack first,
	 * then a stable tie-break.
	 */
	public static final Comparator<Key> ORDER = Comparator.<Key>comparingInt(k -> k.group().ordinal())
		.thenComparingInt(k -> k.group() == Group.RUNE ? runeKindIndex(k.runeType()) : 0)
		.thenComparingInt(k -> k.group() == Group.RUNE ? runeTypeIndex(k.runeType()) : 0)
		.thenComparing(Key::runeType)
		.thenComparing(Comparator.comparingInt(Key::runeLevel).reversed())
		.thenComparingInt(Key::itemOrder)
		.thenComparing(k -> !k.enchanted())
		.thenComparing(Comparator.comparingInt(Key::count).reversed())
		.thenComparing(Key::tie);

	/** Weapon by item id path (swords, spears, bows, crossbows, trident, mace, shield, arrows). */
	public static boolean isWeaponPath(String path) {
		return path.endsWith("_sword") || path.endsWith("_spear") || path.endsWith("arrow")
			|| switch (path) {
				case "bow", "crossbow", "trident", "mace", "shield" -> true;
				default -> false;
			};
	}

	/** Tools without the tool component. */
	public static boolean isToolPath(String path) {
		return switch (path) {
			case "fishing_rod", "flint_and_steel", "brush", "spyglass", "carrot_on_a_stick", "warped_fungus_on_a_stick" -> true;
			default -> false;
		};
	}
}
