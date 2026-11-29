package io.github.huydangtruong.immortalcultivation;

import io.github.huydangtruong.immortalcultivation.client.SortButtons;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** D294: Sort buttons right of the inventory screen and of a chest; a click sorts on the server. Also shows the health bar text (D293). */
public class SortClientTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			server.runCommand("gamerule permahearts:immortal_cultivation true");
			context.waitTicks(30);
			server.runOnServer(s -> {
				var inv = s.getPlayerList().getPlayers().get(0).getInventory();
				inv.setItem(20, new ItemStack(Items.BREAD, 3));
				inv.setItem(33, new ItemStack(Items.DIAMOND_SWORD));
				inv.setItem(27, new ItemStack(Items.STONE, 10));
				inv.setItem(28, new ItemStack(Items.STONE, 10));
			});
			context.waitTicks(5);
			context.setScreen(() -> new net.minecraft.client.gui.screens.inventory.InventoryScreen(
				net.minecraft.client.Minecraft.getInstance().player));
			context.waitTicks(5);
			context.takeScreenshot("sort-inventory-before");
			double scale = context.computeOnClient(mc -> mc.getWindow().getGuiScale());
			int[] b = context.computeOnClient(mc -> SortButtons.inventoryCenter());
			context.getInput().setCursorPos(b[0] * scale, b[1] * scale);
			context.waitTicks(5);
			context.getInput().pressMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT);
			context.waitTicks(10);
			boolean ok = server.computeOnServer(s -> {
				var inv = s.getPlayerList().getPlayers().get(0).getInventory();
				return inv.getItem(9).is(Items.DIAMOND_SWORD) && inv.getItem(10).is(Items.STONE) && inv.getItem(10).getCount() == 20
					&& inv.getItem(11).is(Items.BREAD);
			});
			context.takeScreenshot("sort-inventory-after");
			if (!ok) {
				throw new AssertionError("the inventory was not sorted by the button");
			}
			context.runOnClient(mc -> mc.player.closeContainer());
			context.waitTicks(5);
			server.runCommand("setblock ~2 ~ ~ minecraft:chest");
			server.runOnServer(s -> {
				var p = s.getPlayerList().getPlayers().get(0);
				var pos = p.blockPosition().east(2);
				if (p.level().getBlockEntity(pos) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity chest) {
					chest.setItem(5, new ItemStack(Items.APPLE, 4));
					chest.setItem(0, new ItemStack(Items.OAK_LOG, 8));
					p.openMenu(chest);
				}
			});
			context.waitTicks(10);
			int[] cb = context.computeOnClient(mc -> SortButtons.containerCenter());
			context.getInput().setCursorPos(cb[0] * scale, cb[1] * scale);
			context.waitTicks(5);
			context.takeScreenshot("sort-chest-hover");
			context.getInput().pressMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT);
			context.waitTicks(10);
			context.takeScreenshot("sort-chest-after");
			boolean chestOk = server.computeOnServer(s -> {
				var p = s.getPlayerList().getPlayers().get(0);
				return p.level().getBlockEntity(p.blockPosition().east(2)) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity chest
					&& chest.getItem(0).is(Items.OAK_LOG) && chest.getItem(1).is(Items.APPLE);
			});
			if (!chestOk) {
				throw new AssertionError("the chest was not sorted by the button");
			}
			context.runOnClient(mc -> mc.player.closeContainer());
		}
	}
}
