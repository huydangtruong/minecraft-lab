package io.github.huydangtruong.immortalcultivation;

import io.github.huydangtruong.immortalcultivation.food.FoodRules;
import io.github.huydangtruong.immortalcultivation.food.GoldenFood;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.trading.MerchantOffer;

/** D299-D300: golden meats feed 12 / 10 with saturation 30 / 26, capped at 50; a master farmer sells one of them. */
public class GoldenFoodGameTest {
	@GameTest(maxTicks = 20)
	public void goldenSteakFeedsAndSaturationCapsAt50(GameTestHelper c) {
		ServerPlayer p = c.makeMockServerPlayerInLevel();
		FoodData f = p.getFoodData();
		f.setFoodLevel(0);
		f.setSaturation(0f);
		f.eat(GoldenFood.STEAK.components().get(DataComponents.FOOD));
		c.assertTrue(f.getFoodLevel() == FoodRules.STEAK_NUTRITION, "food 12, was " + f.getFoodLevel());
		c.assertTrue(f.getSaturationLevel() == 30f, "saturation 30 (above the food level), was " + f.getSaturationLevel());
		f.eat(GoldenFood.MUTTON.components().get(DataComponents.FOOD));
		c.assertTrue(f.getFoodLevel() == 20, "food capped at 20, was " + f.getFoodLevel());
		c.assertTrue(f.getSaturationLevel() == FoodRules.SATURATION_CAP, "saturation capped at 50, was " + f.getSaturationLevel());
		var mutton = GoldenFood.MUTTON.components().get(DataComponents.FOOD);
		c.assertTrue(mutton.nutrition() == 10 && mutton.saturation() == 26f, "golden mutton is 10 / 26");
		for (String r : new String[] {"golden_steak", "golden_mutton", "sanctuary_star"}) {
			c.assertTrue(c.getLevel().getServer().getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE,
				Identifier.fromNamespaceAndPath("permahearts", r))).isPresent(), "recipe " + r + " loaded");
		}
		c.succeed();
	}

	@GameTest(maxTicks = 20)
	public void aMasterFarmerSellsGoldenSteakOrMutton(GameTestHelper c) {
		Villager v = EntityTypes.VILLAGER.create(c.getLevel(), EntitySpawnReason.COMMAND);
		v.setVillagerData(v.getVillagerData()
			.withProfession(c.getLevel().registryAccess(), VillagerProfession.FARMER).withLevel(FoodRules.FARMER_LEVEL));
		var offers = v.getOffers(); // first call fills the trades of the current level
		MerchantOffer golden = null;
		for (MerchantOffer o : offers) {
			if (o.getResult().is(GoldenFood.STEAK) || o.getResult().is(GoldenFood.MUTTON)) {
				c.assertTrue(golden == null, "only one golden trade");
				golden = o;
			}
		}
		c.assertTrue(golden != null && offers.size() == 3, "2 vanilla master trades + 1 golden, had " + offers.size());
		int price = golden.getResult().is(GoldenFood.STEAK) ? FoodRules.STEAK_PRICE : FoodRules.MUTTON_PRICE;
		c.assertTrue(golden.getBaseCostA().getCount() == price, "steak 10 / mutton 8 emeralds, was " + golden.getBaseCostA());
		c.succeed();
	}
}
