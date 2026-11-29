package io.github.huydangtruong.immortalcultivation;

import io.github.huydangtruong.immortalcultivation.sanctuary.SanctuaryMenu;
import io.github.huydangtruong.immortalcultivation.sanctuary.SanctuaryStar;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/** D301: the Sanctuary Star stops hostile natural / spawner spawns in its square; diamonds grow it; breaking it loses them. */
public class SanctuaryGameTest {
	@GameTest(maxTicks = 20)
	public void starBlocksHostileSpawnsInItsSquareAndGrowsWithDiamonds(GameTestHelper c) {
		ServerLevel l = c.getLevel();
		BlockPos star = c.absolutePos(new BlockPos(1, 1, 1));
		c.setBlock(1, 1, 1, SanctuaryStar.BLOCK);
		BlockPos inside = star.offset(15, -30, -16); // 32 x 32: 16 below and 15 above the star on each axis, any height
		BlockPos outside = star.offset(16, 0, 0);
		// A spawner skips the phantom's ground check: only the star (or peaceful) can say no.
		c.assertTrue(SpawnPlacements.checkSpawnRules(EntityTypes.PHANTOM, l, EntitySpawnReason.SPAWNER, outside, l.getRandom()),
			"spawner phantom outside, difficulty " + l.getDifficulty());
		c.assertFalse(SpawnPlacements.checkSpawnRules(EntityTypes.PHANTOM, l, EntitySpawnReason.SPAWNER, inside, l.getRandom()), "no spawner phantom inside");
		c.assertTrue(SanctuaryStar.blocks(l, EntityTypes.ZOMBIE, EntitySpawnReason.NATURAL, inside), "no natural zombie inside");
		c.assertTrue(SanctuaryStar.blocks(l, EntityTypes.PILLAGER, EntitySpawnReason.PATROL, inside), "no patrol inside");
		c.assertFalse(SanctuaryStar.blocks(l, EntityTypes.ZOMBIE, EntitySpawnReason.SPAWN_ITEM_USE, inside), "spawn eggs still work");
		c.assertFalse(SanctuaryStar.blocks(l, EntityTypes.ZOMBIE, EntitySpawnReason.EVENT, inside), "events still spawn");
		c.assertFalse(SanctuaryStar.blocks(l, EntityTypes.ZOMBIE, EntitySpawnReason.NATURAL, outside), "zombies outside");
		c.assertFalse(SanctuaryStar.blocks(l, EntityTypes.COW, EntitySpawnReason.NATURAL, inside), "animals still spawn");

		ServerPlayer p = c.makeMockServerPlayerInLevel();
		SanctuaryMenu menu = new SanctuaryMenu(1, p.getInventory(), l, star);
		menu.getSlot(0).set(new ItemStack(Items.DIAMOND, 64));
		c.assertTrue(menu.diamonds() == 64 && menu.getSlot(0).getItem().isEmpty(), "64 diamonds absorbed, star has " + menu.diamonds());
		menu.getSlot(0).set(new ItemStack(Items.DIAMOND, 40));
		c.assertTrue(menu.diamonds() == 96 && menu.getSlot(0).getItem().getCount() == 8, "capped at 96, 8 left in the slot, has "
			+ menu.diamonds() + " / " + menu.getSlot(0).getItem());
		c.assertTrue(SanctuaryStar.diamonds(l, star) == 96, "saved");
		c.assertTrue(SanctuaryStar.guarded(l, star.offset(-64, 50, 63)) && !SanctuaryStar.guarded(l, star.offset(64, 0, 0)), "128 x 128 now");

		c.setBlock(1, 1, 1, Blocks.AIR);
		c.assertFalse(SanctuaryStar.guarded(l, star), "broken: no guard");
		c.setBlock(1, 1, 1, SanctuaryStar.BLOCK);
		c.assertTrue(SanctuaryStar.diamonds(l, star) == 0, "placed again: the diamonds are gone");
		c.setBlock(1, 1, 1, Blocks.AIR);
		c.succeed();
	}
}
