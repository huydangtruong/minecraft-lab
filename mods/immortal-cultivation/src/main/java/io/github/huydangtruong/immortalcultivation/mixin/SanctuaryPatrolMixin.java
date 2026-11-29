package io.github.huydangtruong.immortalcultivation.mixin;

import io.github.huydangtruong.immortalcultivation.sanctuary.SanctuaryStar;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.levelgen.PatrolSpawner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** D301: pillager patrols do not ask SpawnPlacements: no patrol member near a Sanctuary Star. */
@Mixin(PatrolSpawner.class)
abstract class SanctuaryPatrolMixin {
	@Inject(method = "spawnPatrolMember", at = @At("HEAD"), cancellable = true)
	private void permahearts$sanctuary(ServerLevel level, BlockPos pos, RandomSource random, boolean leader, CallbackInfoReturnable<Boolean> cir) {
		if (SanctuaryStar.blocks(level, net.minecraft.world.entity.EntityTypes.PILLAGER, EntitySpawnReason.PATROL, pos)) {
			cir.setReturnValue(false);
		}
	}
}
