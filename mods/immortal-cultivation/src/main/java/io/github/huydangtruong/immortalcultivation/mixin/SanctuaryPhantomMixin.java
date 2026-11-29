package io.github.huydangtruong.immortalcultivation.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.huydangtruong.immortalcultivation.sanctuary.SanctuaryStar;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.levelgen.PhantomSpawner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** D301: phantoms spawn above a sleepless player without asking SpawnPlacements: none over a Sanctuary Star's square. */
@Mixin(PhantomSpawner.class)
abstract class SanctuaryPhantomMixin {
	@WrapOperation(method = "tick", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/server/level/ServerLevel;addFreshEntityWithPassengers(Lnet/minecraft/world/entity/Entity;)V"))
	private void permahearts$sanctuary(ServerLevel level, Entity phantom, Operation<Void> original) {
		if (!SanctuaryStar.blocks(level, phantom.getType(), EntitySpawnReason.NATURAL, phantom.blockPosition())) {
			original.call(level, phantom);
		}
	}
}
