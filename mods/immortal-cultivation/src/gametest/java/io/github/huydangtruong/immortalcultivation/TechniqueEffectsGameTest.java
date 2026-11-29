package io.github.huydangtruong.immortalcultivation;

import com.mojang.authlib.GameProfile;
import io.github.huydangtruong.immortalcultivation.technique.Frostbite;
import io.github.huydangtruong.immortalcultivation.godslayer.GodSlayer;
import io.github.huydangtruong.immortalcultivation.technique.PhaseState;
import io.github.huydangtruong.immortalcultivation.technique.Stun;
import io.github.huydangtruong.immortalcultivation.technique.Technique;
import io.github.huydangtruong.immortalcultivation.technique.TechniqueCasts;
import io.github.huydangtruong.immortalcultivation.technique.TechniqueFields;
import io.github.huydangtruong.immortalcultivation.technique.TechniqueRules;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.Vec3;

/**
 * P-011 part C: server side of the six techniques, cast through TechniqueCasts.cast. Mock players from the game-test
 * helper are always Creative (invulnerable), so they only serve as casters; {@link GameTestKit#survivor} builds a real survival
 * player for damage checks. Targets are Husks (sun-proof) so daylight never confuses the fire checks.
 */
public class TechniqueEffectsGameTest {
	private static void enable(GameTestHelper c, boolean on) {
		MinecraftServer s = c.getLevel().getServer();
		s.getGameRules().set(ImmortalCultivation.ENABLED, on, s);
	}

	private static Husk husk(GameTestHelper c, double x, double z, boolean noAi) {
		Husk h = c.spawn(EntityTypes.HUSK, new Vec3(x, 1, z));
		h.setNoAi(noAi);
		return h;
	}

	private static boolean fireBlocksIn(GameTestHelper c) {
		for (int x = 0; x < 12; x++) {
			for (int y = 0; y < 6; y++) {
				for (int z = 0; z < 12; z++) {
					var b = c.getBlockState(new BlockPos(x, y, z));
					if (b.is(Blocks.FIRE) || b.is(Blocks.SOUL_FIRE)) {
						return true;
					}
				}
			}
		}
		return false;
	}

	/** A long floor (x 0..59) so a full-charge orb can land far from the caster. */
	private static void longFloor(GameTestHelper c) {
		for (int x = 0; x < 60; x++) {
			for (int z = 0; z < 12; z++) {
				c.setBlock(x, 0, z, Blocks.STONE);
			}
		}
	}

	private static void fullChargeOrbLeavesItsField(GameTestHelper c, Technique t, int level, double pitch) {
		enable(c, true);
		longFloor(c);
		ServerPlayer p = c.makeMockServerPlayerInLevel();
		GameTestKit.place(c, p, 1.5, 1, 4.5, -90f, (float) pitch);
		int before = TechniqueFields.count();
		TechniqueCasts.cast(p, t, level, 1f);
		c.runAfterDelay(80, () -> {
			c.assertTrue(TechniqueFields.count() > before, t + " orb at full charge (level " + level + ") must leave its field when it lands");
			c.succeed();
		});
	}

	@GameTest(maxTicks = 120, padding = 64)
	public void fullChargeFireOrbLandsAndBurns(GameTestHelper c) {
		fullChargeOrbLeavesItsField(c, Technique.FIRE, 1, 0);
	}

	@GameTest(maxTicks = 120, padding = 64)
	public void fullChargeFireOrbAtMaxLevelLandsAndBurns(GameTestHelper c) {
		fullChargeOrbLeavesItsField(c, Technique.FIRE, TechniqueRules.MAX_LEVEL, 0);
	}

	@GameTest(maxTicks = 120, padding = 64)
	public void fullChargeIceOrbLandsAndFreezes(GameTestHelper c) {
		fullChargeOrbLeavesItsField(c, Technique.ICE, 1, 0);
	}

	@GameTest(maxTicks = 120, padding = 64)
	public void fullChargeOrbSplashingIntoDeepWaterStillLands(GameTestHelper c) {
		enable(c, true);
		longFloor(c);
		for (int x = 6; x < 60; x++) {
			for (int z = 0; z < 12; z++) {
				for (int y = 1; y <= 3; y++) {
					c.setBlock(x, y, z, Blocks.WATER);
				}
			}
		}
		ServerPlayer p = c.makeMockServerPlayerInLevel();
		GameTestKit.place(c, p, 1.5, 1, 4.5, -90f, 0f);
		int before = TechniqueFields.count();
		TechniqueCasts.cast(p, Technique.FIRE, 1, 1f);
		c.runAfterDelay(80, () -> {
			c.assertTrue(TechniqueFields.count() > before, "an orb ending in water must still leave its field");
			c.succeed();
		});
	}

	@GameTest(maxTicks = 120, padding = 64)
	public void fullChargeOrbThrownUpStillLands(GameTestHelper c) {
		fullChargeOrbLeavesItsField(c, Technique.FIRE, 5, -30);
	}

	/** D55: a fire orb thrown at a wooden wall sets it on fire, like a fire charge. */
	@GameTest(maxTicks = 100)
	public void fireOrbSetsWoodOnFire(GameTestHelper c) {
		enable(c, true);
		GameTestKit.floor(c);
		for (int y = 1; y <= 3; y++) {
			for (int z = 3; z <= 5; z++) {
				c.setBlock(new BlockPos(6, y, z), Blocks.OAK_LOG);
			}
		}
		ServerPlayer p = c.makeMockServerPlayerInLevel();
		GameTestKit.place(c, p, 1.5, 1, 4.5, -90f, 0f); // looking along +X at the logs
		TechniqueCasts.cast(p, Technique.FIRE, 1, 1f);
		c.runAfterDelay(30, () -> {
			c.assertTrue(fireBlocksIn(c), "the wooden wall should be on fire");
			c.succeed();
		});
	}

	/** Hitting a mob on stone: the mob burns, stone does not (no flammable block near). */
	@GameTest(maxTicks = 100)
	public void fireOrbBurnsAHuskAndPlacesNoFire(GameTestHelper c) {
		enable(c, true);
		GameTestKit.floor(c);
		ServerPlayer p = c.makeMockServerPlayerInLevel();
		GameTestKit.place(c, p, 1.5, 1, 4.5, -90f, 0f); // looking along +X
		Husk h = husk(c, 6.5, 4.5, true);
		TechniqueCasts.cast(p, Technique.FIRE, 1, 1f);
		c.runAfterDelay(30, () -> {
			c.assertTrue(h.isOnFire() || h.getHealth() < h.getMaxHealth() - 3, "husk should burn, health " + h.getHealth());
			c.assertTrue(h.getHealth() < h.getMaxHealth() - 3, "impact (4 damage) should have hurt it, health " + h.getHealth());
			c.assertTrue(h.isOnFire(), "the field should have set the husk on fire");
			c.assertTrue(!fireBlocksIn(c), "no fire on plain stone when the orb hits a mob");
			c.assertTrue(TechniqueFields.count() > 0, "the fire field should exist");
			c.succeed();
		});
	}

	/*
	 * D94 note: keep both fire-afterburn tests inside x/z 0..7. The game-test arena only loads and ticks the chunks of its own
	 * 8x8 structure; a mob teleported beyond it (depending on where the arena falls on the chunk grid) stops ticking, so
	 * its fire counter and health freeze and the test saw "lost 0".
	 */
	/** D94: a Husk walking out of a level 1 field keeps burning about 3 s, taking about 2 damage per second. */
	@GameTest(maxTicks = 200)
	public void fireAfterburnKeepsBurningOutsideTheField(GameTestHelper c) {
		enable(c, true);
		GameTestKit.floor(c);
		Husk h = husk(c, 1.5, 3.5, true);
		h.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
		h.setHealth(100);
		TechniqueFields.add(TechniqueFields.Kind.FIRE, c.getLevel(), c.absoluteVec(new Vec3(1.5, 1, 3.5)), 3, 4, 1, UUID.randomUUID());
		float[] hp = new float[3];
		c.runAfterDelay(20, () -> {
			c.assertTrue(h.isOnFire(), "the husk should burn inside the field");
			Vec3 out = c.absoluteVec(new Vec3(6.5, 1, 3.5)); // 5 blocks from the centre, field radius is 3
			h.teleportTo(out.x, out.y, out.z);
		});
		c.runAfterDelay(25, () -> hp[0] = h.getHealth());
		c.runAfterDelay(55, () -> {
			hp[1] = h.getHealth();
			float lost = hp[0] - hp[1];
			c.assertTrue(h.isOnFire(), "the husk should still burn outside the field");
			c.assertTrue(lost >= 1.5f && lost <= 4.5f, "about 2 damage per second for 1.5 s expected, lost " + lost);
		});
		c.runAfterDelay(120, () -> hp[2] = h.getHealth());
		c.runAfterDelay(160, () -> {
			c.assertTrue(!h.isOnFire(), "the afterburn (3 s) should be over");
			c.assertTrue(h.getHealth() == hp[2], "no burn damage once the fire is out");
			c.assertTrue(TechniqueFields.burningCount() == 0, "the burn record should be cleaned up");
			c.succeed();
		});
	}

	/** D94: an entity that jumps into water stops taking the burn damage. */
	@GameTest(maxTicks = 120)
	public void fireBurnStopsInWater(GameTestHelper c) {
		enable(c, true);
		GameTestKit.floor(c);
		Husk h = husk(c, 1.5, 3.5, true);
		h.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
		h.setHealth(100);
		TechniqueFields.add(TechniqueFields.Kind.FIRE, c.getLevel(), c.absoluteVec(new Vec3(1.5, 1, 3.5)), 3, 4, 1, UUID.randomUUID());
		float[] hp = new float[1];
		c.runAfterDelay(20, () -> {
			c.assertTrue(h.isOnFire(), "the husk should burn inside the field");
			for (int x = 5; x <= 7; x++) {
				for (int z = 2; z <= 4; z++) {
					c.setBlock(x, 1, z, Blocks.WATER);
					c.setBlock(x, 2, z, Blocks.WATER);
				}
			}
			Vec3 out = c.absoluteVec(new Vec3(6.5, 1, 3.5));
			h.teleportTo(out.x, out.y, out.z);
		});
		c.runAfterDelay(40, () -> {
			c.assertTrue(!h.isOnFire(), "water should put the husk out");
			hp[0] = h.getHealth();
		});
		c.runAfterDelay(100, () -> {
			c.assertTrue(h.getHealth() == hp[0], "no burn damage after water, health " + hp[0] + " -> " + h.getHealth());
			c.assertTrue(TechniqueFields.burningCount() == 0, "the burn record should be cleaned up");
			c.succeed();
		});
	}

	@GameTest(maxTicks = 100)
	public void iceOrbGivesFrostbiteWithTheRightValues(GameTestHelper c) {
		enable(c, true);
		GameTestKit.floor(c);
		ServerPlayer caster = c.makeMockServerPlayerInLevel();
		GameTestKit.place(c, caster, 1.5, 1, 4.5, -90f, 0f);
		Husk h = husk(c, 6.5, 4.5, true);
		TechniqueCasts.cast(caster, Technique.ICE, 10, 1f);
		c.runAfterDelay(30, () -> {
			var effect = h.getEffect(Frostbite.EFFECT);
			c.assertTrue(effect != null, "husk should have Frostbite");
			int level10 = (int) Math.round(TechniqueRules.iceSlow(10) * 100) - 1;
			c.assertTrue(effect.getAmplifier() == level10, "amplifier should be " + level10 + ", was " + effect.getAmplifier());
			var move = h.getAttribute(Attributes.MOVEMENT_SPEED).getModifier(Identifier.fromNamespaceAndPath(ImmortalCultivation.NAMESPACE, "frostbite_move"));
			c.assertTrue(move != null && Math.abs(move.amount() + Frostbite.moveSlow(Frostbite.amplifierFor(TechniqueRules.iceSlow(10)))) < 1e-9,
				"move modifier should be -" + Frostbite.moveSlow(Frostbite.amplifierFor(TechniqueRules.iceSlow(10))) + ", was " + (move == null ? "missing" : move.amount()));
			c.assertTrue(h.getHealth() < h.getMaxHealth() - 1, "impact (2 damage) should have hurt it");
			c.succeed();
		});
	}

	@GameTest(maxTicks = 100)
	public void frostbiteSlowsAttackSpeedOfAPlayerToo(GameTestHelper c) {
		enable(c, true);
		GameTestKit.floor(c);
		ServerPlayer caster = c.makeMockServerPlayerInLevel();
		GameTestKit.place(c, caster, 1.5, 1, 4.5, -90f, 0f);
		ServerPlayer target = GameTestKit.survivor(c);
		GameTestKit.place(c, target, 6.5, 1, 4.5, 0f, 0f);
		TechniqueCasts.cast(caster, Technique.ICE, 1, 1f);
		c.runAfterDelay(30, () -> {
			try {
				var atk = target.getAttribute(Attributes.ATTACK_SPEED).getModifier(Identifier.fromNamespaceAndPath(ImmortalCultivation.NAMESPACE, "frostbite_attack"));
				c.assertTrue(atk != null && Math.abs(atk.amount() + Frostbite.attackSlow(Frostbite.amplifierFor(TechniqueRules.iceSlow(1)))) < 1e-9,
					"attack modifier should be -0.15, was " + (atk == null ? "missing" : atk.amount()));
				var mv = target.getAttribute(Attributes.MOVEMENT_SPEED).getModifier(Identifier.fromNamespaceAndPath(ImmortalCultivation.NAMESPACE, "frostbite_move"));
				c.assertTrue(mv != null && Math.abs(mv.amount() + TechniqueRules.iceSlow(1)) < 1e-9, "move modifier should be -" + TechniqueRules.iceSlow(1));
				c.succeed();
			} finally {
				GameTestKit.drop(c, target);
			}
		});
	}

	@GameTest(maxTicks = 300)
	public void healingCircleHealsEveryoneInItExceptHostileMobs(GameTestHelper c) {
		enable(c, true);
		GameTestKit.floor(c);
		ServerPlayer p = c.makeMockServerPlayerInLevel();
		GameTestKit.place(c, p, 2.5, 1, 2.5, 0f, 0f);
		var cow = c.spawn(EntityTypes.COW, new Vec3(4.5, 1, 2.5));
		cow.setNoAi(true);
		Husk h = husk(c, 1.5, 4.0, true);
		Husk far = husk(c, 7.0, 7.0, true); // outside the radius 4 circle
		for (LivingEntity e : new LivingEntity[] {cow, h, far}) {
			e.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
			e.setHealth(30);
		}
		TechniqueCasts.cast(p, Technique.HEALING, 1, 1f);
		c.runAfterDelay(215, () -> {
			float expected = 30 + (float) TechniqueRules.healingTotal(1) + 10 * 0.03f * 100; // D279: + 3% of max health (100) a second
			c.assertTrue(Math.abs(cow.getHealth() - expected) < 0.01f, "cow should be at " + expected + ", was " + cow.getHealth());
			c.assertTrue(h.getHealth() == 30f, "P-077 B11: a hostile husk in the circle must not heal, was " + h.getHealth());
			c.assertTrue(far.getHealth() == 30f, "the husk outside the circle must not heal, was " + far.getHealth());
			c.succeed();
		});
	}

	@GameTest(maxTicks = 100)
	public void repulsePushesAndHurtsButNotTheCaster(GameTestHelper c) {
		enable(c, true);
		GameTestKit.floor(c);
		ServerPlayer p = c.makeMockServerPlayerInLevel();
		GameTestKit.place(c, p, 1.5, 1, 1.5, 0f, 0f);
		Husk h = husk(c, 3.5, 1.5, false);
		float before = h.getHealth();
		double d0 = h.position().distanceTo(c.absoluteVec(new Vec3(1.5, 1, 1.5)));
		float pHealth = p.getHealth();
		TechniqueCasts.cast(p, Technique.REPULSE, 5, 1f);
		c.runAfterDelay(15, () -> {
			double d1 = h.position().distanceTo(p.position());
			c.assertTrue(d1 > d0 + 2, "husk should be pushed away (level 5), distance " + d0 + " -> " + d1);
			c.assertTrue(d1 > TechniqueRules.repulseRadius(5), "husk should be out of the radius, distance " + d1);
			c.assertTrue(before - h.getHealth() >= TechniqueRules.repulseDamage(5) - 0.01, "husk should take " + TechniqueRules.repulseDamage(5) + ", health " + before + " -> " + h.getHealth());
			c.assertTrue(p.getHealth() == pHealth, "the caster must not be hurt");
			c.succeed();
		});
	}

	/** D162: Heaven Blast stuns a mob for 2 s at Lv 1: it neither walks towards its target nor hits it, then it moves again. */
	@GameTest(maxTicks = 160)
	public void repulseStunsAMobThenItWalksAgain(GameTestHelper c) {
		enable(c, true);
		GameTestKit.floor(c);
		ServerPlayer p = GameTestKit.survivor(c);
		try {
			GameTestKit.place(c, p, 8.5, 1, 5.5, 0f, 0f);
			p.setHealth(20f);
			Husk h = husk(c, 6.5, 5.5, false);
			h.setTarget(p);
			TechniqueCasts.cast(p, Technique.REPULSE, 1, 1f);
			c.assertTrue(h.hasEffect(Stun.EFFECT), "the husk should be stunned");
			int ticks = h.getEffect(Stun.EFFECT).getDuration();
			c.assertTrue(ticks >= 39 && ticks <= 40, "Lv 1 stun is 2 s = 40 ticks, was " + ticks);
			float health = p.getHealth();
			c.assertTrue(!h.doHurtTarget(c.getLevel(), p) && p.getHealth() == health, "a stunned husk cannot hit");
			double[] at12 = new double[1];
			c.runAfterDelay(12, () -> at12[0] = h.position().distanceTo(p.position()));
			c.runAfterDelay(38, () -> {
				double d = h.position().distanceTo(p.position());
				c.assertTrue(d >= at12[0] - 0.05, "a stunned husk must not walk towards its target: " + at12[0] + " -> " + d);
			});
			double[] at24 = new double[1];
			c.runAfterDelay(44, () -> {
				at24[0] = h.position().distanceTo(p.position());
				c.assertTrue(!h.hasEffect(Stun.EFFECT), "the stun should be over after 2 s");
			});
			c.runAfterDelay(100, () -> {
				double d = h.position().distanceTo(p.position());
				c.assertTrue(d < at24[0] - 1.0, "after the stun the husk walks to its target again: " + at24[0] + " -> " + d);
				GameTestKit.drop(c, p);
				c.succeed();
			});
		} catch (RuntimeException e) {
			GameTestKit.drop(c, p);
			throw e;
		}
	}

	@GameTest(maxTicks = 40)
	public void repulseStunLastsLongerWithLevelAndPlayersAreNeverStunned(GameTestHelper c) {
		enable(c, true);
		GameTestKit.floor(c);
		ServerPlayer caster = c.makeMockServerPlayerInLevel();
		ServerPlayer other = GameTestKit.survivor(c);
		try {
			GameTestKit.place(c, caster, 5.5, 1, 5.5, 0f, 0f);
			GameTestKit.place(c, other, 7.5, 1, 5.5, 0f, 0f);
			Husk h = husk(c, 5.5, 7.5, true);
			TechniqueCasts.cast(caster, Technique.REPULSE, 20, 1f);
			int ticks = h.getEffect(Stun.EFFECT).getDuration();
			c.assertTrue(ticks >= 134 && ticks <= 135, "Lv 20 stun is 6.75 s = 135 ticks, was " + ticks);
			c.assertTrue(!other.hasEffect(Stun.EFFECT), "a player is never stunned");
			c.succeed();
		} finally {
			GameTestKit.drop(c, other);
		}
	}

	@GameTest(maxTicks = 40)
	public void godSlayerIsStunnedForATenthOfTheTime(GameTestHelper c) {
		enable(c, true);
		GameTestKit.floor(c);
		ServerPlayer caster = c.makeMockServerPlayerInLevel();
		GameTestKit.place(c, caster, 5.5, 1, 5.5, 0f, 0f);
		GodSlayer b = GodSlayer.TYPE.create(c.getLevel(), EntitySpawnReason.MOB_SUMMONED);
		Vec3 v = c.absoluteVec(new Vec3(5.5, 1, 8.5));
		b.snapTo(v.x, v.y, v.z, 0f, 0f);
		b.setNoAi(true);
		c.getLevel().addFreshEntity(b);
		TechniqueCasts.cast(caster, Technique.REPULSE, 1, 1f);
		c.assertTrue(b.hasEffect(Stun.EFFECT), "the boss is stunned too");
		int ticks = b.getEffect(Stun.EFFECT).getDuration();
		c.assertTrue(ticks == 4, "the boss is stunned for 10% of 40 ticks = 4, was " + ticks);
		b.discard();
		c.succeed();
	}

	@GameTest(maxTicks = 100)
	public void phaseWalkPassesWallsButStandsOnTheFloor(GameTestHelper c) {
		enable(c, true);
		GameTestKit.floor(c);
		for (int y = 1; y <= 3; y++) {
			for (int z = 2; z <= 7; z++) {
				c.setBlock(6, y, z, Blocks.STONE);
			}
		}
		ServerPlayer p = c.makeMockServerPlayerInLevel();
		GameTestKit.place(c, p, 3.5, 1, 4.5, -90f, 0f);
		double wallX = c.absoluteVec(new Vec3(6, 0, 0)).x;
		// Without Phase Walk the wall stops the player.
		p.move(MoverType.SELF, new Vec3(4, 0, 0));
		c.assertTrue(p.getX() < wallX, "the wall should stop the player, x " + p.getX() + " wall " + wallX);
		GameTestKit.place(c, p, 3.5, 1, 4.5, -90f, 0f);
		TechniqueCasts.cast(p, Technique.PHASE, 1, 1f);
		c.assertTrue(PhaseState.phasing(p), "player should be phasing");
		p.move(MoverType.SELF, new Vec3(4, 0, 0));
		c.assertTrue(p.getX() > wallX + 1, "phasing player should pass the wall, x " + p.getX() + " wall " + wallX);
		c.assertTrue(!p.isInWall(), "no suffocation while phasing");
		// The floor below the cast height still holds.
		double y0 = p.getY();
		p.move(MoverType.SELF, new Vec3(0, -3, 0));
		c.assertTrue(p.getY() > y0 - 0.5, "the floor should hold, y " + y0 + " -> " + p.getY());
		// Ending inside the wall lifts the player to free space.
		GameTestKit.place(c, p, 6.5, 1, 4.5, 0f, 0f);
		TechniqueCasts.endPhase(p);
		c.assertTrue(!PhaseState.phasing(p), "phase should be over");
		c.assertTrue(c.getLevel().noCollision(p, p.getBoundingBox()), "player must not be left inside blocks");
		c.assertTrue(p.getY() >= c.absoluteVec(new Vec3(0, 4, 0)).y - 1e-6, "player should be lifted above the wall, y " + p.getY());
		c.succeed();
	}

	@GameTest(maxTicks = 100)
	public void phaseWalkFloorFollowsFalls(GameTestHelper c) {
		enable(c, true);
		// A platform at y 2 with a hole (x 4..7) over lower ground at y 0, and a wall on that lower level.
		for (int x = 0; x < 8; x++) {
			for (int z = 0; z < 8; z++) {
				c.setBlock(x, x < 4 ? 2 : 0, z, Blocks.STONE);
			}
		}
		for (int y = 1; y <= 2; y++) {
			c.setBlock(6, y, 4, Blocks.STONE);
		}
		ServerPlayer p = c.makeMockServerPlayerInLevel();
		GameTestKit.place(c, p, 3.5, 3, 4.5, -90f, 0f);
		TechniqueCasts.cast(p, Technique.PHASE, 1, 1f);
		int cast = p.getAttached(PhaseState.ATTACHMENT).floorY();
		c.assertTrue(cast == c.absolutePos(new BlockPos(0, 3, 0)).getY(), "cast floor should be the feet level, was " + cast);
		// Walk over the hole and fall (the mock does not run Player.tick, so do what it does).
		p.move(MoverType.SELF, new Vec3(1.5, 0, 0));
		for (int i = 0; i < 10; i++) {
			p.move(MoverType.SELF, new Vec3(0, -0.8, 0));
			PhaseState.followFall(p);
		}
		int lowFloor = c.absolutePos(new BlockPos(0, 1, 0)).getY();
		c.assertTrue(p.onGround() && Math.abs(p.getY() - lowFloor) < 1e-6, "player should stand on the lower ground, y " + p.getY() + " expected " + lowFloor);
		int floor = p.getAttached(PhaseState.ATTACHMENT).floorY();
		c.assertTrue(floor == lowFloor, "floor should follow the fall to " + lowFloor + ", was " + floor);
		// The wall on the lower level is passed, the ground below still holds.
		double wallX = c.absoluteVec(new Vec3(6, 0, 0)).x;
		p.move(MoverType.SELF, new Vec3(2, 0, 0));
		c.assertTrue(p.getX() > wallX + 0.9, "player should pass the wall on the lower level, x " + p.getX() + " wall " + wallX);
		double y0 = p.getY();
		p.move(MoverType.SELF, new Vec3(0, -3, 0));
		c.assertTrue(p.getY() > y0 - 0.5, "the lower ground should hold, y " + y0 + " -> " + p.getY());
		// The floor never rises.
		GameTestKit.place(c, p, 3.5, 4, 4.5, 0f, 0f);
		PhaseState.followFall(p);
		c.assertTrue(p.getAttached(PhaseState.ATTACHMENT).floorY() == floor, "the floor must not rise");
		TechniqueCasts.endPhase(p);
		c.succeed();
	}

	@GameTest(maxTicks = 100)
	public void phaseWalkSneakSinksTheFloor(GameTestHelper c) {
		enable(c, true);
		for (int y = 0; y <= 4; y++) {
			c.setBlock(3, y, 4, y == 0 ? Blocks.BEDROCK : Blocks.STONE);
		}
		ServerPlayer p = c.makeMockServerPlayerInLevel();
		GameTestKit.place(c, p, 3.5, 5, 4.5, 0f, 0f);
		TechniqueCasts.cast(p, Technique.PHASE, 1, 1f);
		int start = p.getAttached(PhaseState.ATTACHMENT).floorY();
		// D295: one press = one block down (the mock does not run Player.tick, so call what it does)
		p.setShiftKeyDown(true);
		PhaseState.sink(p);
		c.assertTrue(p.getAttached(PhaseState.ATTACHMENT).floorY() == start - 1, "press sinks one block");
		// held: one more every 6 ticks (300 ms)
		for (int i = 1; i < TechniqueRules.PHASE_SINK_TICKS; i++) {
			PhaseState.sink(p);
		}
		c.assertTrue(p.getAttached(PhaseState.ATTACHMENT).floorY() == start - 1, "no extra block before 300 ms");
		PhaseState.sink(p);
		c.assertTrue(p.getAttached(PhaseState.ATTACHMENT).floorY() == start - 2, "300 ms held sinks another block");
		// let go and press again: one block at once
		p.setShiftKeyDown(false);
		PhaseState.sink(p);
		p.setShiftKeyDown(true);
		PhaseState.sink(p);
		c.assertTrue(p.getAttached(PhaseState.ATTACHMENT).floorY() == start - 3, "a new press sinks at once");
		// never through bedrock (relative y 0)
		for (int i = 0; i < 60; i++) {
			PhaseState.sink(p);
		}
		int bedrockTop = c.absolutePos(new BlockPos(0, 1, 0)).getY();
		c.assertTrue(p.getAttached(PhaseState.ATTACHMENT).floorY() == bedrockTop,
			"stops on the bedrock, floor " + p.getAttached(PhaseState.ATTACHMENT).floorY() + " expected " + bedrockTop);
		// held 5 s: one block every 2 ticks (100 ms); the clock keeps running while the bedrock blocks the floor
		for (int i = 0; i < TechniqueRules.PHASE_SINK_RAMP_TICKS + 10; i++) {
			PhaseState.sink(p);
		}
		PhaseState.SinkClock clock = p.getAttached(PhaseState.SNEAK_HELD);
		c.assertTrue(clock != null && clock.next() - clock.held() <= TechniqueRules.PHASE_SINK_FASTEST_TICKS,
			"after 5 s the next block is at most 2 ticks away, clock " + clock);
		p.setShiftKeyDown(false);
		TechniqueCasts.endPhase(p);
		c.succeed();
	}

	@GameTest(maxTicks = 100)
	public void phaseWalkDurationFollowsTheLevel(GameTestHelper c) {
		enable(c, true);
		ServerPlayer p = c.makeMockServerPlayerInLevel();
		GameTestKit.place(c, p, 3.5, 1, 4.5, 0f, 0f);
		long now = c.getLevel().getGameTime();
		TechniqueCasts.cast(p, Technique.PHASE, 10, 1f);
		PhaseState s = p.getAttached(PhaseState.ATTACHMENT);
		long ticks = s.endTick() - now;
		c.assertTrue(Math.abs(ticks - Math.round(TechniqueRules.phaseSeconds(10) * 20)) <= 1, "level 10 should last 19 s, was " + ticks + " ticks");
		TechniqueCasts.endPhase(p);
		c.succeed();
	}

	@GameTest(maxTicks = 100)
	public void bloodOathCostsHealthAndBlocksDamageThenStops(GameTestHelper c) {
		enable(c, true);
		GameTestKit.floor(c);
		ServerPlayer p = GameTestKit.survivor(c);
		try {
			GameTestKit.place(c, p, 5.5, 1, 5.5, 0f, 0f);
			c.assertTrue(!p.isCreative(), "test player must be a survival player");
			p.setHealth(20f);
			TechniqueCasts.cast(p, Technique.SACRIFICE, 1, 1f);
			c.assertTrue(Math.abs(p.getHealth() - 4f) < 0.01f, "20 health at level 1 should leave 4, was " + p.getHealth());
			c.assertTrue(TechniqueCasts.oathActive(p), "oath should be active");
			ServerLevel level = c.getLevel();
			boolean hit = p.hurtServer(level, level.damageSources().generic(), 3f);
			c.assertTrue(!hit && Math.abs(p.getHealth() - 4f) < 0.01f, "damage must be cancelled during the oath, health " + p.getHealth());
			c.assertTrue(TechniqueCasts.blocksDamage(p, level.damageSources().magic()), "magic damage is blocked");
			c.assertTrue(!TechniqueCasts.blocksDamage(p, level.damageSources().fellOutOfWorld()), "void damage still goes through");
			c.assertTrue(!TechniqueCasts.blocksDamage(p, level.damageSources().genericKill()), "/kill still goes through");
			// The oath ends: expire it and damage works again.
			p.setAttached(TechniqueCasts.OATH_UNTIL, level.getGameTime() - 1);
			p.hurtServer(level, level.damageSources().generic(), 3f);
			c.assertTrue(p.getHealth() < 4f, "damage should work after the oath, health " + p.getHealth());
			// Never kills the caster: 1.5 health at level 1 leaves 1.
			p.setHealth(1.5f);
			TechniqueCasts.cast(p, Technique.SACRIFICE, 1, 1f);
			c.assertTrue(p.getHealth() >= 1f, "the oath must never take the last health, was " + p.getHealth());
			p.setAttached(TechniqueCasts.OATH_UNTIL, level.getGameTime() - 1);
			c.succeed();
		} finally {
			GameTestKit.drop(c, p);
		}
	}

	/** D246: under Undying Jutsu the player's own hits (hand or weapon) do nothing; once it ends they work again. */
	@GameTest(maxTicks = 100)
	public void bloodOathForbidsWeaponAndHandHits(GameTestHelper c) {
		enable(c, true);
		GameTestKit.floor(c);
		ServerPlayer p = GameTestKit.survivor(c);
		try {
			GameTestKit.place(c, p, 5.5, 1, 5.5, 0f, 0f);
			p.setHealth(20f);
			p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_SWORD));
			Husk husk = c.spawn(EntityTypes.HUSK, new Vec3(6.5, 1, 5.5));
			husk.setNoAi(true);
			float full = husk.getHealth();
			TechniqueCasts.cast(p, Technique.SACRIFICE, 1, 1f);
			p.resetAttackStrengthTicker();
			p.attack(husk);
			c.assertTrue(husk.getHealth() == full, "a sword hit does nothing under the oath, husk health " + husk.getHealth());
			p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
			p.attack(husk);
			c.assertTrue(husk.getHealth() == full, "a bare-hand hit does nothing under the oath, husk health " + husk.getHealth());
			p.setAttached(TechniqueCasts.OATH_UNTIL, c.getLevel().getGameTime() - 1);
			p.attack(husk);
			c.assertTrue(husk.getHealth() < full, "hits work again after the oath, husk health " + husk.getHealth());
			c.succeed();
		} finally {
			GameTestKit.drop(c, p);
		}
	}

	@GameTest(maxTicks = 100)
	public void bloodOathCostFollowsTheLevel(GameTestHelper c) {
		enable(c, true);
		ServerPlayer p = c.makeMockServerPlayerInLevel();
		p.setHealth(20f);
		TechniqueCasts.cast(p, Technique.SACRIFICE, 10, 1f);
		c.assertTrue(Math.abs(p.getHealth() - 10f) < 0.01f, "level 10 takes 50% of 20, was " + p.getHealth());
		p.setAttached(TechniqueCasts.OATH_UNTIL, c.getLevel().getGameTime() - 1);
		c.succeed();
	}

	@GameTest(maxTicks = 100)
	public void repulseSparesOtherPlayersWithPvpOffAndHurtsThemWithPvpOn(GameTestHelper c) {
		enable(c, true);
		GameTestKit.floor(c);
		MinecraftServer server = c.getLevel().getServer();
		ServerPlayer caster = c.makeMockServerPlayerInLevel();
		ServerPlayer target = GameTestKit.survivor(c);
		boolean pvp = server.getGameRules().get(GameRules.PVP);
		server.getGameRules().set(GameRules.PVP, false, server);
		try {
			GameTestKit.place(c, caster, 5.5, 1, 5.5, 0f, 0f);
			GameTestKit.place(c, target, 7.5, 1, 5.5, 0f, 0f);
			target.setHealth(20f);
			ServerLevel level = c.getLevel();
			// Control: ordinary player-vs-player damage is refused when PvP is off.
			boolean plain = target.hurtServer(level, level.damageSources().playerAttack(caster), 2f);
			c.assertTrue(!plain && target.getHealth() == 20f, "control: PvP off should refuse player attacks");
			// P-077 B11 (D182 for every area technique): with PvP off the pulse leaves the other player alone ...
			TechniqueCasts.cast(caster, Technique.REPULSE, 1, 1f);
			c.assertTrue(target.getHealth() == 20f, "repulse spares the other player with PvP off, health " + target.getHealth());
			// ... and with PvP on it hurts them by 5 (D72)
			server.getGameRules().set(GameRules.PVP, true, server);
			TechniqueCasts.cast(caster, Technique.REPULSE, 1, 1f);
			c.assertTrue(Math.abs(target.getHealth() - (20f - (float) TechniqueRules.repulseDamage(1))) < 0.01f, "repulse should hurt the other player by 5 (D72), health " + target.getHealth());
			c.succeed();
		} finally {
			server.getGameRules().set(GameRules.PVP, pvp, server);
			GameTestKit.drop(c, target);
		}
	}

	@GameTest(maxTicks = 100)
	public void nothingWorksWithTheSwitchOff(GameTestHelper c) {
		GameTestKit.floor(c);
		ServerPlayer p = c.makeMockServerPlayerInLevel();
		GameTestKit.place(c, p, 5.5, 1, 5.5, 0f, 0f);
		p.setHealth(20f);
		int fields = TechniqueFields.count();
		enable(c, false);
		try {
			for (Technique t : Technique.values()) {
				c.assertTrue(!TechniqueCasts.cast(p, t, 5, 1f), t.displayName() + " must do nothing with the switch off");
			}
			c.assertTrue(p.getHealth() == 20f, "Blood Oath must not cost health");
			c.assertTrue(!PhaseState.phasing(p) && !TechniqueCasts.oathActive(p), "no phase or oath with the switch off");
			c.assertTrue(TechniqueFields.count() == fields, "no field with the switch off");
		} finally {
			enable(c, true);
		}
		c.succeed();
	}

	@GameTest(maxTicks = 100) // P-077 B11
	public void aHealCircleHealsPlayersAndFriendsButNotAHostileMob(GameTestHelper c) {
		enable(c, true);
		GameTestKit.floor(c);
		ServerPlayer owner = GameTestKit.survivor(c);
		GameTestKit.place(c, owner, 1.5, 1, 3.5, 0f, 0f);
		ServerPlayer other = GameTestKit.survivor(c);
		GameTestKit.place(c, other, 3.5, 1, 3.5, 0f, 0f);
		var guardians = io.github.huydangtruong.immortalcultivation.technique.VioletGuardian.summon(owner, 1);
		Vec3 gp = c.absoluteVec(new Vec3(2.5, 1, 4.5));
		guardians.forEach(g -> g.teleportTo(gp.x, gp.y, gp.z));
		Husk h = husk(c, 2.5, 2.5, true);
		h.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
		h.setHealth(50f);
		owner.setHealth(10f);
		other.setHealth(10f);
		guardians.forEach(g -> g.setHealth(g.getMaxHealth() / 2));
		float guardianBefore = guardians.get(0).getHealth();
		TechniqueFields.add(TechniqueFields.Kind.HEAL, c.getLevel(), c.absoluteVec(new Vec3(2.5, 1, 3.5)), 4, 5, 20, owner.getUUID());
		c.runAfterDelay(60, () -> {
			c.assertTrue(owner.getHealth() > 10f, "the caster is healed, health " + owner.getHealth());
			c.assertTrue(other.getHealth() > 10f, "another player is healed, health " + other.getHealth());
			c.assertTrue(guardians.get(0).getHealth() > guardianBefore, "the caster's guardian is healed, health " + guardians.get(0).getHealth());
			c.assertTrue(h.getHealth() == 50f, "a hostile mob in the circle is not healed, health " + h.getHealth());
			guardians.forEach(g -> g.discard());
			GameTestKit.drop(c, other);
			GameTestKit.drop(c, owner);
			c.succeed();
		});
	}
}
