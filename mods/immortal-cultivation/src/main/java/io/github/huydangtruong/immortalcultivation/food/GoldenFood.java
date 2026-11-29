package io.github.huydangtruong.immortalcultivation.food;

import io.github.huydangtruong.immortalcultivation.ImmortalCultivation;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;

/**
 * D299: Golden Steak and Golden Mutton, crafted like a golden carrot (8 gold nuggets around the cooked meat). D300: a master
 * farmer also sells one of them.
 */
public final class GoldenFood {
	public static final Item STEAK = register("golden_steak", FoodRules.STEAK_NUTRITION, FoodRules.STEAK_SATURATION);
	public static final Item MUTTON = register("golden_mutton", FoodRules.MUTTON_NUTRITION, FoodRules.MUTTON_SATURATION);

	private GoldenFood() {}

	private static Item register(String name, int nutrition, float saturation) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(ImmortalCultivation.NAMESPACE, name));
		return Registry.register(BuiltInRegistries.ITEM, key, new Item(new Item.Properties().setId(key).rarity(Rarity.RARE)
			.food(new FoodProperties(nutrition, saturation, false))));
	}

	public static void init() {
		ResourceKey<CreativeModeTab> tab = ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.withDefaultNamespace("food_and_drinks"));
		CreativeModeTabEvents.modifyOutputEvent(tab).register(out -> {
			out.accept(STEAK);
			out.accept(MUTTON);
		});
	}

	/** D300: the master farmer's extra trade, a steak or a mutton at even odds. Normal demand, reputation and Hero discounts. */
	public static MerchantOffer farmerOffer(RandomSource random) {
		boolean steak = random.nextBoolean();
		return new MerchantOffer(new ItemCost(Items.EMERALD, steak ? FoodRules.STEAK_PRICE : FoodRules.MUTTON_PRICE),
			new ItemStack(steak ? STEAK : MUTTON), FoodRules.TRADE_MAX_USES, FoodRules.TRADE_XP, FoodRules.TRADE_PRICE_MULTIPLIER);
	}
}
