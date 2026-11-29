package io.github.huydangtruong.immortalcultivation.mixin;

import io.github.huydangtruong.immortalcultivation.sanctuary.SanctuaryStar;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.ServerLevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** D301: natural spawning, mob spawners and trial spawners all ask SpawnPlacements first: no hostile mob near a Sanctuary Star. */
@Mixin(SpawnPlacements.class)
abstract class SanctuarySpawnMixin {
	@Inject(method = "checkSpawnRules", at = @At("HEAD"), cancellable = true)
	private static <T extends net.minecraft.world.entity.Entity> void permahearts$sanctuary(EntityType<T> type, ServerLevelAccessor level,
			EntitySpawnReason reason, BlockPos pos, RandomSource random, CallbackInfoReturnable<Boolean> cir) {
		if (SanctuaryStar.blocks(level.getLevel(), type, reason, pos)) {
			cir.setReturnValue(false);
		}
	}
}
