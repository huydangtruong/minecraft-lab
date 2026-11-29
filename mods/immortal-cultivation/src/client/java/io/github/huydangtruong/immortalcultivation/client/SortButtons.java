package io.github.huydangtruong.immortalcultivation.client;

import io.github.huydangtruong.immortalcultivation.client.mixin.ContainerScreenAccess;
import io.github.huydangtruong.immortalcultivation.sort.SortNet;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.HopperScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.ShulkerBoxScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * D294: small Sort buttons just outside the right edge of the panel. Chests, barrels, shulker boxes, hoppers: one next to
 * the container rows, one next to the player's inventory rows. Inventory screen (E): one next to the inventory rows.
 */
public final class SortButtons {
	public static final int SIZE = 12;
	private static SortButton containerButton;
	private static SortButton inventoryButton;

	private SortButtons() {}

	public static void register() {
		ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
			boolean container = screen instanceof ContainerScreen || screen instanceof ShulkerBoxScreen || screen instanceof HopperScreen;
			if (!container && !(screen instanceof InventoryScreen)) {
				containerButton = inventoryButton = null;
				return;
			}
			AbstractContainerScreen<?> s = (AbstractContainerScreen<?>) screen;
			SortButton top = container ? new SortButton(false) : null;
			SortButton bottom = new SortButton(true);
			containerButton = top;
			inventoryButton = bottom;
			if (top != null) {
				Screens.getWidgets(s).add(top);
			}
			Screens.getWidgets(s).add(bottom);
			place(s, top, bottom);
			// the recipe book and the Cultivation panel move the screen: follow it every frame
			ScreenEvents.afterBackground(s).register((scr, g, mx, my, delta) -> place(s, top, bottom));
		});
	}

	private static void place(AbstractContainerScreen<?> s, SortButton top, SortButton bottom) {
		ContainerScreenAccess a = (ContainerScreenAccess) s;
		int x = a.permahearts$leftPos() + a.permahearts$imageWidth() + 2;
		if (top != null) {
			top.setPosition(x, a.permahearts$topPos() + 17); // level with the first container row
		}
		bottom.setPosition(x, a.permahearts$topPos() + a.permahearts$imageHeight() - 83); // level with the first inventory row
	}

	/** GUI centres for tests; {0, 0} when there is no such button. */
	public static int[] containerCenter() {
		return center(containerButton);
	}

	public static int[] inventoryCenter() {
		return center(inventoryButton);
	}

	private static int[] center(SortButton b) {
		return b == null ? new int[] {0, 0} : new int[] {b.getX() + SIZE / 2, b.getY() + SIZE / 2};
	}

	private static final class SortButton extends AbstractWidget {
		private static final Identifier BG = Identifier.withDefaultNamespace("widget/button");
		private static final Identifier BG_HOVER = Identifier.withDefaultNamespace("widget/button_highlighted");
		private final boolean inventory;

		SortButton(boolean inventory) {
			super(0, 0, SIZE, SIZE, Component.literal("Sort"));
			this.inventory = inventory;
			setTooltip(Tooltip.create(inventory
				? Component.translatableWithFallback("permahearts.sort.inventory", "Sort your inventory")
				: Component.translatableWithFallback("permahearts.sort.container", "Sort this container")));
		}

		@Override
		protected void extractWidgetRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
			int x = getX(), y = getY();
			g.blitSprite(RenderPipelines.GUI_TEXTURED, isHoveredOrFocused() ? BG_HOVER : BG, x, y, SIZE, SIZE);
			// three bars, longest on top: a "sort" sign
			int c = 0xFFFFFFFF;
			g.fill(x + 3, y + 3, x + 9, y + 4, c);
			g.fill(x + 3, y + 6, x + 8, y + 7, c);
			g.fill(x + 3, y + 9, x + 6, y + 10, c);
		}

		@Override
		public void onClick(net.minecraft.client.input.MouseButtonEvent event, boolean doubleClick) {
			var player = Minecraft.getInstance().player;
			if (player != null && !player.isSpectator() && ClientPlayNetworking.canSend(SortNet.Sort.TYPE)) {
				ClientPlayNetworking.send(new SortNet.Sort(inventory));
			}
		}

		@Override
		protected void updateWidgetNarration(net.minecraft.client.gui.narration.NarrationElementOutput out) {
			defaultButtonNarrationText(out);
		}
	}
}
