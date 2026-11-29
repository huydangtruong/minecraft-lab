package io.github.huydangtruong.immortalcultivation;

import io.github.huydangtruong.immortalcultivation.technique.Technique;
import io.github.huydangtruong.immortalcultivation.technique.TechniqueAttachment;
import io.github.huydangtruong.immortalcultivation.technique.TechniqueData;
import io.github.huydangtruong.immortalcultivation.technique.TechniqueNet;
import io.github.huydangtruong.immortalcultivation.technique.TechniqueRules;
import io.github.huydangtruong.immortalcultivation.technique.warp.PortalRecord;
import io.github.huydangtruong.immortalcultivation.technique.warp.Warp;
import io.github.huydangtruong.immortalcultivation.technique.warp.WarpPortal;
import io.github.huydangtruong.immortalcultivation.technique.warp.WarpSavedData;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** P-026: Cosmic Warping on the server: placing, the limit, unbreakable portals, removal, warping, the cooldown, names. */
public class WarpGameTest {
	private static ServerPlayer warper(GameTestHelper c, double x, double z) {
		GameTestKit.enable(c);
		GameTestKit.floor(c);
		ServerPlayer p = GameTestKit.survivor(c);
		GameTestKit.place(c, p, x, 1, z, 0f, 0f);
		TechniqueAttachment.set(p, TechniqueData.DEFAULT.withLevel(Technique.WARP, 1, 10)
			.withEmeralds(TechniqueRules.MAX_EMERALDS).withSlot(0, Technique.WARP));
		return p;
	}

	private static int count(GameTestHelper c, ServerPlayer p) {
		return WarpSavedData.of(c.getLevel().getServer()).get().of(p.getUUID()).size();
	}

	private static PortalRecord portalAt(GameTestHelper c, ServerPlayer owner, double x, double z) {
		Vec3 v = c.absoluteVec(new Vec3(x, 1, z));
		return Warp.spawn(c.getLevel(), owner, v.x, v.y, v.z, 0f);
	}

	private static void cleanUp(GameTestHelper c, ServerPlayer p) {
		for (PortalRecord r : WarpSavedData.of(c.getLevel().getServer()).get().of(p.getUUID())) {
			Warp.remove(p, r.id());
		}
		GameTestKit.drop(c, p);
	}

	@GameTest(maxTicks = 40)
	public void levelOnePlacesTwoPortalsAndRefusesTheThird(GameTestHelper c) {
		ServerPlayer p = warper(c, 5.5, 5.5);
		p.setXRot(60f);
		c.assertTrue(TechniqueNet.WARP_HOLD_HINT.equals(TechniqueNet.cast(p, 0, 0.5f)), "D79: a half charge is refused with the hint");
		c.assertTrue(count(c, p) == 0, "no portal from a half charge, was " + count(c, p));
		c.assertTrue(TechniqueNet.cast(p, 0, 1f) == null, "the cast is accepted");
		c.assertTrue(count(c, p) == 1, "one portal after the first right click, was " + count(c, p));
		p.setXRot(40f);
		TechniqueNet.cast(p, 0, 1f);
		c.assertTrue(count(c, p) == 2, "two portals after the second, was " + count(c, p));
		p.setXRot(50f);
		TechniqueNet.cast(p, 0, 1f);
		c.assertTrue(count(c, p) == 2, "the third is refused at level 1, was " + count(c, p));
		long now = c.getLevel().getServer().overworld().getGameTime();
		c.assertTrue(!TechniqueAttachment.get(p).onCooldown(Technique.WARP, now), "placing starts no cooldown");
		cleanUp(c, p);
		c.succeed();
	}

	@GameTest(maxTicks = 40)
	public void portalsCannotBeHurtOrBlownUp(GameTestHelper c) {
		ServerPlayer p = warper(c, 8.5, 8.5);
		PortalRecord rec = portalAt(c, p, 4.5, 4.5);
		ServerLevel sl = c.getLevel();
		WarpPortal portal = (WarpPortal) sl.getEntity(rec.id());
		c.assertTrue(portal != null, "the portal entity exists");
		sl.explode(null, rec.x(), rec.y() + 0.5, rec.z(), 6f, Level.ExplosionInteraction.TNT);
		portal.hurtServer(sl, sl.damageSources().playerAttack(p), 1000f);
		portal.hurtServer(sl, sl.damageSources().genericKill(), 1000f);
		p.attack(portal);
		portal.kill(sl);
		c.runAfterDelay(5, () -> {
			c.assertTrue(!portal.isRemoved() && portal.isAlive(), "the portal survived explosion, hits and kill");
			c.assertTrue(WarpSavedData.of(sl.getServer()).get().find(rec.id()) != null, "its list entry is still there");
			cleanUp(c, p);
			c.succeed();
		});
	}

	@GameTest(maxTicks = 40)
	public void onlyTheOwnerRemovesAPortalAndThatRemovesTheEntity(GameTestHelper c) {
		ServerPlayer p = warper(c, 8.5, 8.5);
		ServerPlayer other = GameTestKit.survivor(c);
		PortalRecord rec = portalAt(c, p, 4.5, 4.5);
		c.assertTrue(!Warp.remove(other, rec.id()), "a stranger cannot remove it");
		c.assertTrue(sl(c).getEntity(rec.id()) != null, "still there after the refusal");
		c.assertTrue(Warp.remove(p, rec.id()), "the owner removes it");
		c.assertTrue(WarpSavedData.of(sl(c).getServer()).get().find(rec.id()) == null, "list entry gone");
		c.assertTrue(sl(c).getEntity(rec.id()) == null, "entity gone");
		GameTestKit.drop(c, other);
		cleanUp(c, p);
		c.succeed();
	}

	private static ServerLevel sl(GameTestHelper c) {
		return c.getLevel();
	}

	@GameTest(maxTicks = 40)
	public void warpingToAPortalMovesYouNearItAndStartsTheCooldown(GameTestHelper c) {
		ServerPlayer p = warper(c, 9.5, 9.5);
		PortalRecord rec = portalAt(c, p, 2.5, 2.5);
		Vec3 portalPos = new Vec3(rec.x(), rec.y(), rec.z());
		Vec3 before = p.position();
		String error = Warp.warpToPortal(p, rec.id());
		c.assertTrue(error == null, "the warp works, got: " + error);
		c.assertTrue(p.position().distanceTo(portalPos) < 3.5, "landed near the portal, distance " + p.position().distanceTo(portalPos));
		long now = c.getLevel().getServer().overworld().getGameTime();
		c.assertTrue(TechniqueAttachment.get(p).onCooldown(Technique.WARP, now), "the cooldown started");
		long left = TechniqueAttachment.get(p).cooldownLeft(Technique.WARP, now);
		c.assertTrue(left == TechniqueRules.cooldownTicks(Technique.WARP, 1), "90 s at level 1, was " + left + " ticks");
		GameTestKit.place(c, p, 9.5, 1, 9.5, 0f, 0f);
		before = p.position();
		c.assertTrue(Warp.warpToPortal(p, rec.id()) != null, "a second warp during the cooldown is refused");
		c.assertTrue(p.position().distanceTo(before) < 0.01, "and the player did not move");
		cleanUp(c, p);
		c.succeed();
	}

	/** P-077 B12: the warp faces the way the portal faces and never lands in lava. */
	@GameTest(maxTicks = 40)
	public void warpFacesThePortalAndAvoidsLava(GameTestHelper c) {
		ServerPlayer p = warper(c, 9.5, 9.5);
		Vec3 v = c.absoluteVec(new Vec3(2.5, 1, 2.5));
		PortalRecord rec = Warp.spawn(c.getLevel(), p, v.x, v.y, v.z, 90f);
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				for (int y = 1; y <= 3; y++) {
					c.setBlock(new BlockPos(2 + dx, y, 2 + dz), net.minecraft.world.level.block.Blocks.LAVA);
				}
			}
		}
		String error = Warp.warpToPortal(p, rec.id());
		c.assertTrue(error == null, "the warp works, got: " + error);
		c.assertTrue(Math.abs(p.getYRot() - 90f) < 0.01f, "faces the portal's yaw, was " + p.getYRot());
		c.assertTrue(!c.getLevel().getBlockStatesIfLoaded(p.getBoundingBox().expandTowards(0, -1, 0)).anyMatch(s -> s.is(net.minecraft.world.level.block.Blocks.LAVA)),
			"not in or on lava, at " + p.position());
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				for (int y = 1; y <= 3; y++) {
					c.setBlock(new BlockPos(2 + dx, y, 2 + dz), net.minecraft.world.level.block.Blocks.AIR);
				}
			}
		}
		cleanUp(c, p);
		c.succeed();
	}

	@GameTest(maxTicks = 40)
	public void warpingToAnotherPlayerWorks(GameTestHelper c) {
		ServerPlayer p = warper(c, 9.5, 9.5);
		ServerPlayer q = GameTestKit.survivor(c);
		GameTestKit.place(c, q, 2.5, 1, 3.5, 0f, 0f);
		String error = Warp.warpToPlayer(p, q.getUUID());
		c.assertTrue(error == null, "the warp works, got: " + error);
		c.assertTrue(p.position().distanceTo(q.position()) < 3.5, "landed next to the other player");
		c.assertTrue(Warp.warpToPlayer(p, p.getUUID()) != null, "never to yourself");
		GameTestKit.drop(c, q);
		cleanUp(c, p);
		c.succeed();
	}

	@GameTest(maxTicks = 40)
	public void noWarpToAPlayerInPurgatory(GameTestHelper c) { // D296
		ServerPlayer p = warper(c, 9.5, 9.5);
		ServerPlayer q = GameTestKit.survivor(c);
		GameTestKit.place(c, q, 2.5, 1, 3.5, 0f, 0f);
		// the test server has no extra dimensions: mark q as watching a floor, which counts as being in Purgatory
		var watching = io.github.huydangtruong.immortalcultivation.purgatory.Purgatory.data(c.getLevel().getServer()).watching;
		watching.put(q.getUUID().toString(), -1);
		c.assertTrue(io.github.huydangtruong.immortalcultivation.purgatory.Purgatory.involved(q), "q counts as in Purgatory");
		Vec3 before = p.position();
		String error = Warp.warpToPlayer(p, q.getUUID());
		c.assertTrue(error != null && p.level() == c.getLevel() && p.position().equals(before), "refused, got: " + error);
		c.assertTrue(Warp.menu(p).players().stream().noneMatch(r -> r.id().equals(q.getUUID().toString())), "not listed in the menu");
		watching.remove(q.getUUID().toString());
		c.assertTrue(Warp.warpToPlayer(p, q.getUUID()) == null, "back outside, the warp works");
		GameTestKit.drop(c, q);
		cleanUp(c, p);
		c.succeed();
	}

	@GameTest(maxTicks = 40)
	public void aPlayerWithoutTheTechniqueCannotWarp(GameTestHelper c) {
		ServerPlayer p = warper(c, 9.5, 9.5);
		PortalRecord rec = portalAt(c, p, 2.5, 2.5);
		TechniqueAttachment.set(p, TechniqueData.DEFAULT);
		c.assertTrue(Warp.warpToPortal(p, rec.id()) != null, "needs the technique");
		TechniqueAttachment.set(p, TechniqueData.DEFAULT.withLevel(Technique.WARP, 1, 10));
		cleanUp(c, p);
		c.succeed();
	}

	@GameTest(maxTicks = 40)
	public void aPortalGetsABiomeOrStructureName(GameTestHelper c) {
		ServerPlayer p = warper(c, 9.5, 9.5);
		BlockPos pos = c.absolutePos(new BlockPos(4, 1, 4));
		String name = Warp.autoName(c.getLevel(), pos);
		c.assertTrue(name != null && !name.isBlank(), "the name is not empty: '" + name + "'");
		PortalRecord one = portalAt(c, p, 3.5, 3.5);
		PortalRecord two = portalAt(c, p, 5.5, 5.5);
		c.assertTrue(!one.name().equals(two.name()), "the second portal of the same place gets a number: " + one.name() + " / " + two.name());
		cleanUp(c, p);
		c.succeed();
	}

	@GameTest(maxTicks = 40)
	public void d276OnlyTheOwnerRenamesAPortalAndNamesStayUnique(GameTestHelper c) {
		ServerPlayer p = warper(c, 8.5, 8.5);
		ServerPlayer other = GameTestKit.survivor(c);
		PortalRecord one = portalAt(c, p, 4.5, 4.5);
		PortalRecord two = portalAt(c, p, 2.5, 2.5);
		WarpSavedData data = WarpSavedData.of(sl(c).getServer());
		c.assertTrue(Warp.rename(other, one.id(), "Mine") != null, "a stranger cannot rename it");
		c.assertTrue(Warp.rename(p, one.id(), "   ") != null, "an empty name is refused");
		Warp.handle(p, Warp.RENAME, one.id() + "|  Home  ");
		PortalRecord after = data.get().find(one.id());
		c.assertTrue("Home".equals(after.name()), "renamed and trimmed through the request, was " + after.name());
		c.assertTrue(after.created() == one.created() && after.x() == one.x(), "place and age are kept");
		c.assertTrue(Warp.rename(p, two.id(), "Home") == null, "the second portal may take the same name");
		c.assertTrue("Home 2".equals(data.get().find(two.id()).name()), "and gets a number, was " + data.get().find(two.id()).name());
		c.assertTrue(Warp.rename(p, one.id(), "Home") == null && "Home".equals(data.get().find(one.id()).name()), "renaming to its own name keeps it");
		c.assertTrue(data.get().of(p.getUUID()).size() == 2, "still two portals");
		GameTestKit.drop(c, other);
		cleanUp(c, p);
		c.succeed();
	}
}
