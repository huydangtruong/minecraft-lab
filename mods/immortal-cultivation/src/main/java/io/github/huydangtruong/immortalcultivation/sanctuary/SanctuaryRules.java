package io.github.huydangtruong.immortalcultivation.sanctuary;

/**
 * D301 Sanctuary Star: the square it guards and the diamonds it takes. Pure Java.
 *
 * The square is {@code side} blocks wide on X and Z, from the bottom to the top of the world, centred on the star: with an
 * even side the star sits just past the middle (32: 16 blocks on the low side, 15 on the high side).
 */
public final class SanctuaryRules {
	public static final int BASE_SIDE = 32;
	public static final int MAX_DIAMONDS = 96;

	private SanctuaryRules() {}

	/** Side of the square with this many diamonds in the star: 32 + 1 per diamond, up to 128. */
	public static int side(int diamonds) {
		return BASE_SIDE + Math.max(0, Math.min(MAX_DIAMONDS, diamonds));
	}

	/** Lowest X (or Z) the square covers. */
	public static int low(int center, int diamonds) {
		return center - side(diamonds) / 2;
	}

	/** Whether block column (x, z) is inside the square of a star at (sx, sz). */
	public static boolean covers(int sx, int sz, int diamonds, int x, int z) {
		int s = side(diamonds);
		int lx = low(sx, diamonds);
		int lz = low(sz, diamonds);
		return x >= lx && x < lx + s && z >= lz && z < lz + s;
	}

	/** How many of {@code offered} diamonds the star takes when it already has {@code have}. */
	public static int absorb(int have, int offered) {
		return Math.max(0, Math.min(offered, MAX_DIAMONDS - have));
	}
}
