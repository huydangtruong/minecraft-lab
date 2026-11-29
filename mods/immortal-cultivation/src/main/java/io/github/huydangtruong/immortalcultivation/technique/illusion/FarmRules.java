package io.github.huydangtruong.immortalcultivation.technique.illusion;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/** Pure rules of the farming clone (no Minecraft imports, JUnit-tested). */
public final class FarmRules {
	/** D298: dirt or grass with at least this many farmland sides (of 4) is a gap in the field: the clone tills it. */
	public static final int TILL_MIN_FARMLAND_SIDES = 3;

	private FarmRules() {}

	public static boolean tills(int farmlandSides) {
		return farmlandSides >= TILL_MIN_FARMLAND_SIDES;
	}

	/**
	 * D298: the crop to plant on an empty farmland: the most common crop around it that the clone has seeds for (ties: the
	 * one seen first). Null when none of the neighbours' crops can be planted: the clone plants any seed it has.
	 */
	public static <T> T preferred(List<T> neighbours, Predicate<T> have) {
		Map<T, Integer> counts = new HashMap<>();
		T best = null;
		int bestCount = 0;
		for (T t : neighbours) {
			if (t == null || !have.test(t)) {
				continue;
			}
			int n = counts.merge(t, 1, Integer::sum);
			if (n > bestCount) {
				best = t;
				bestCount = n;
			}
		}
		return best;
	}
}
