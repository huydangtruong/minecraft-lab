package io.github.huydangtruong.immortalcultivation.technique;

import io.github.huydangtruong.immortalcultivation.ImmortalCultivation;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/**
 * Phase Walk state of a player: blocks whose Y is at or above floorY have no collision for the player until endTick
 * (level game time); level is the cast level (sight range). Synced to the owner so the client predicts the same movement as the server. Not saved.
 */
public record PhaseState(int floorY, long endTick, int level) {
	public static final PhaseState NONE = new PhaseState(0, -1, 1);

	public static final StreamCodec<io.netty.buffer.ByteBuf, PhaseState> STREAM_CODEC = StreamCodec.composite(
		ByteBufCodecs.VAR_INT, PhaseState::floorY,
		ByteBufCodecs.VAR_LONG, PhaseState::endTick,
		ByteBufCodecs.VAR_INT, PhaseState::level,
		PhaseState::new);

	public static final AttachmentType<PhaseState> ATTACHMENT = AttachmentRegistry.create(
		Identifier.fromNamespaceAndPath(ImmortalCultivation.NAMESPACE, "phase"),
		b -> b.initializer(() -> NONE).syncWith(STREAM_CODEC, AttachmentSyncPredicate.targetOnly()));

	public boolean active(long now) {
		return now < endTick;
	}

	/** True while the entity is a player in Phase Walk. Called from collision code: keep it cheap. */
	public static boolean phasing(Entity e) {
		if (!(e instanceof Player)) {
			return false;
		}
		PhaseState s = e.getAttached(ATTACHMENT);
		return s != null && s.active(e.level().getGameTime());
	}

	/** Cast level of the entity's active Phase Walk, or 0 when it is not phasing. */
	public static int phaseLevel(Entity e) {
		if (!(e instanceof Player)) {
			return 0;
		}
		PhaseState s = e.getAttached(ATTACHMENT);
		return s != null && s.active(e.level().getGameTime()) ? s.level() : 0;
	}

	/** True when the block at pos has no collision for this entity right now. */
	public static boolean passesThrough(Entity e, BlockPos pos) {
		if (!(e instanceof Player)) {
			return false;
		}
		PhaseState s = e.getAttached(ATTACHMENT);
		return s != null && s.active(e.level().getGameTime()) && pos.getY() >= s.floorY();
	}

	/** D295: ticks sneak has been held (0 = the press) and the held tick of the next block down. */
	public record SinkClock(int held, int next) {}

	/** D295: the sink clock while sneak is held during Spirit Walk. Server only, not saved or synced. */
	public static final AttachmentType<SinkClock> SNEAK_HELD = AttachmentRegistry.create(
		Identifier.fromNamespaceAndPath(ImmortalCultivation.NAMESPACE, "phase_sneak"));

	/**
	 * D295: while phasing, sneak lowers the floor by one block on the press, then one more every 300 ms while held, faster
	 * and faster down to every 100 ms after 5 s (TechniqueRules.phaseSinkInterval). Server
	 * only (the floor syncs to the client, so it never rises back on the client). Never sinks through unbreakable blocks
	 * (bedrock: the world bottom, the Purgatory box).
	 */
	public static void sink(Player p) {
		PhaseState s = p.getAttached(ATTACHMENT);
		if (s == null || !s.active(p.level().getGameTime()) || !p.isShiftKeyDown()) {
			p.removeAttached(SNEAK_HELD);
			return;
		}
		SinkClock clock = p.getAttached(SNEAK_HELD);
		int held = clock == null ? 0 : clock.held() + 1;
		if (clock != null && held < clock.next()) {
			p.setAttached(SNEAK_HELD, new SinkClock(held, clock.next()));
			return;
		}
		p.setAttached(SNEAK_HELD, new SinkClock(held, held + TechniqueRules.phaseSinkInterval(held)));
		int next = s.floorY() - 1;
		BlockPos below = new BlockPos(p.getBlockX(), next, p.getBlockZ());
		if (next <= p.level().getMinY() || p.level().getBlockState(below).getDestroySpeed(p.level(), below) < 0) {
			return;
		}
		p.setAttached(ATTACHMENT, new PhaseState(next, s.endTick(), s.level()));
	}

	/** New floor when the feet are at feetY: only ever lowers, never rises. */
	public static int lowerFloor(int floorY, double feetY) {
		return Math.min(floorY, Mth.floor(feetY));
	}

	/** While phasing, lowers the locked floor when the feet drop below it (a fall into a hole). Both sides run it. */
	public static void followFall(Player p) {
		PhaseState s = p.getAttached(ATTACHMENT);
		if (s == null || !s.active(p.level().getGameTime())) {
			return;
		}
		int floor = lowerFloor(s.floorY(), p.getY());
		if (floor != s.floorY()) {
			p.setAttached(ATTACHMENT, new PhaseState(floor, s.endTick(), s.level()));
		}
	}
}
