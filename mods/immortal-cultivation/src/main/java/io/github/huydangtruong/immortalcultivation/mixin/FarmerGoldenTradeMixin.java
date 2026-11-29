package io.github.huydangtruong.immortalcultivation.mixin;

import io.github.huydangtruong.immortalcultivation.food.FoodRules;
import io.github.huydangtruong.immortalcultivation.food.GoldenFood;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerData;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** D300: a farmer reaching Master (level 5) gets one extra trade on top of the vanilla ones: golden steak or golden mutton. */
@Mixin(Villager.class)
abstract class FarmerGoldenTradeMixin {
	@Inject(method = "updateTrades", at = @At("TAIL"))
	private void permahearts$goldenMeat(ServerLevel level, CallbackInfo ci) {
		Villager v = (Villager) (Object) this;
		VillagerData d = v.getVillagerData();
		if (d.level() == FoodRules.FARMER_LEVEL && d.profession().is(VillagerProfession.FARMER)) {
			v.getOffers().add(GoldenFood.farmerOffer(v.getRandom()));
		}
	}
}
