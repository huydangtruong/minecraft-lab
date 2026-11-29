package io.github.huydangtruong.immortalcultivation.food;

/** Numbers of the golden meats (D299, D300) and the saturation cap (D299). Pure Java. */
public final class FoodRules {
	/** Hunger points (2 per drumstick on the bar). */
	public static final int STEAK_NUTRITION = 12;
	public static final float STEAK_SATURATION = 30f;
	public static final int MUTTON_NUTRITION = 10;
	public static final float MUTTON_SATURATION = 26f;
	/** Vanilla caps saturation at the food level (at most 20); here it can reach 50. */
	public static final float SATURATION_CAP = 50f;

	public static final int STEAK_PRICE = 10;
	public static final int MUTTON_PRICE = 8;
	/** As the vanilla golden carrot trade. */
	public static final int TRADE_MAX_USES = 12;
	public static final int TRADE_XP = 30;
	public static final float TRADE_PRICE_MULTIPLIER = 0.05f;
	public static final int FARMER_LEVEL = 5;

	private FoodRules() {}

	/** Saturation after eating: vanilla adds and clamps at the food level; here the cap is {@link #SATURATION_CAP}. */
	public static float saturationAfter(float now, float added) {
		return Math.max(0f, Math.min(SATURATION_CAP, now + added));
	}
}
