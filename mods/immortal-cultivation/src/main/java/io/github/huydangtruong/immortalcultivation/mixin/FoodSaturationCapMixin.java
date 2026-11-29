package io.github.huydangtruong.immortalcultivation.mixin;

import io.github.huydangtruong.immortalcultivation.food.FoodRules;
import net.minecraft.util.Mth;
import net.minecraft.world.food.FoodData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** D299: saturation from food is capped at 50 instead of the food level (vanilla: at most 20). */
@Mixin(FoodData.class)
abstract class FoodSaturationCapMixin {
	@ModifyArg(method = "add", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;clamp(FFF)F"), index = 2)
	private float permahearts$saturationCap(float max) {
		return FoodRules.SATURATION_CAP;
	}
}
