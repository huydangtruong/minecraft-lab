package io.github.huydangtruong.immortalcultivation;

import io.github.huydangtruong.immortalcultivation.rune.Runes;
import io.github.huydangtruong.immortalcultivation.sort.SortNet;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;

/** D294: the Sort button merges stacks and orders groups; runes by group, type, higher level; hotbar untouched. */
public class SortGameTest {
	private static ItemStack rune(GameTestHelper c, ResourceKey<Enchantment> k, int level) {
		return Runes.rune(c.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(k), level);
	}

	@GameTest(maxTicks = 20)
	public void chestIsMergedAndOrdered(GameTestHelper c) {
		ServerPlayer p = c.makeMockServerPlayerInLevel();
		SimpleContainer box = new SimpleContainer(27);
		box.setItem(0, new ItemStack(Items.BREAD, 5));
		box.setItem(3, rune(c, Enchantments.EFFICIENCY, 2));
		box.setItem(4, new ItemStack(Items.COBBLESTONE, 40));
		box.setItem(5, rune(c, Enchantments.SHARPNESS, 1));
		box.setItem(8, new ItemStack(Items.COBBLESTONE, 40));
		box.setItem(9, rune(c, Enchantments.PROTECTION, 4));
		box.setItem(10, rune(c, Enchantments.SHARPNESS, 3));
		box.setItem(20, new ItemStack(Items.DIAMOND_SWORD));
		p.containerMenu = ChestMenu.threeRows(5, p.getInventory(), box);
		c.assertTrue(SortNet.apply(p, false), "sorted");
		List<String> got = new java.util.ArrayList<>();
		for (int i = 0; i < 9; i++) {
			ItemStack s = box.getItem(i);
			var r = Runes.entryOf(s);
			got.add(s.isEmpty() ? "-" : r != null ? r.enchantment().unwrapKey().orElseThrow().identifier().getPath() + r.level()
				: s.getItem().toString() + "x" + s.getCount());
		}
		List<String> want = List.of("minecraft:diamond_swordx1", "minecraft:cobblestonex64", "minecraft:cobblestonex16",
			"minecraft:breadx5", "sharpness3", "sharpness1", "protection4", "efficiency2", "-");
		c.assertTrue(got.equals(want), "order " + got);
		c.succeed();
	}

	@GameTest(maxTicks = 20)
	public void inventorySortLeavesTheHotbar(GameTestHelper c) {
		ServerPlayer p = c.makeMockServerPlayerInLevel();
		var inv = p.getInventory();
		inv.clearContent();
		inv.setItem(0, new ItemStack(Items.DIRT, 1));
		inv.setItem(30, new ItemStack(Items.IRON_SWORD));
		inv.setItem(12, new ItemStack(Items.APPLE, 2));
		c.assertTrue(SortNet.apply(p, true), "sorted");
		c.assertTrue(inv.getItem(0).is(Items.DIRT), "hotbar kept");
		c.assertTrue(inv.getItem(9).is(Items.IRON_SWORD) && inv.getItem(10).is(Items.APPLE) && inv.getItem(30).isEmpty(),
			"main rows sorted: " + inv.getItem(9) + ", " + inv.getItem(10));
		c.assertTrue(!SortNet.apply(p, false), "the inventory screen has no container to sort");
		c.succeed();
	}
}
