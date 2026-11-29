package io.github.huydangtruong.immortalcultivation.mixin;

import io.github.huydangtruong.immortalcultivation.technique.PhaseState;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Phase Walk: the locked floor follows falls, on both sides (client prediction and server); sneak sinks it (server, D295). */
@Mixin(Player.class)
abstract class PlayerPhaseMixin {
	@Inject(method = "tick", at = @At("TAIL"))
	private void permahearts$phaseFloor(CallbackInfo ci) {
		Player p = (Player) (Object) this;
		if (!p.level().isClientSide()) {
			PhaseState.sink(p); // D295: sneak lowers the floor
		}
		PhaseState.followFall(p);
	}
}
