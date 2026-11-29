package io.github.huydangtruong.immortalcultivation.client;

import io.github.huydangtruong.immortalcultivation.sanctuary.SanctuaryMenu;
import io.github.huydangtruong.immortalcultivation.sanctuary.SanctuaryRules;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** D301: the Sanctuary Star screen: the guarded area, the diamonds fed so far, and the diamond slot in the middle. */
public class SanctuaryScreen extends AbstractContainerScreen<SanctuaryMenu> {
	private static final int TEXT = 0xFF404040;
	private static final int DIM = 0xFF707070;
	private static final int CYAN = 0xFF1C8C8C;
	private static final int SLOT_FILL = 0xFF8B8B8B;

	public SanctuaryScreen(SanctuaryMenu menu, Inventory inv, Component title) {
		super(menu, inv, title, SanctuaryMenu.W, SanctuaryMenu.H);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
		super.extractBackground(g, mouseX, mouseY, partialTick);
		WandererScreen.panel(g, leftPos, topPos, imageWidth, imageHeight);
		WandererScreen.inset(g, leftPos + SanctuaryMenu.SLOT_X - 1, topPos + SanctuaryMenu.SLOT_Y - 1, 18, 18, SLOT_FILL);
		// progress of the diamonds: a thin bar under the slot
		int bx = leftPos + 38, bw = imageWidth - 76, by = topPos + SanctuaryMenu.SLOT_Y + 20;
		g.fill(bx, by, bx + bw, by + 3, 0xFF3A3A3A);
		g.fill(bx, by, bx + bw * menu.diamonds() / SanctuaryRules.MAX_DIAMONDS, by + 3, 0xFF4FE0D0);
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
		g.text(font, title, 8, 6, TEXT, false);
		g.text(font, playerInventoryTitle, 8, 73, TEXT, false);
		int side = SanctuaryRules.side(menu.diamonds());
		String area = "No hostile spawns: " + side + " x " + side;
		g.text(font, area, (imageWidth - font.width(area)) / 2, 18, CYAN, false);
		String hint = menu.diamonds() >= SanctuaryRules.MAX_DIAMONDS ? "Full: " + SanctuaryRules.MAX_DIAMONDS + " / " + SanctuaryRules.MAX_DIAMONDS + " diamonds"
			: "Diamonds " + menu.diamonds() + " / " + SanctuaryRules.MAX_DIAMONDS + " (+1 block each)";
		g.text(font, hint, (imageWidth - font.width(hint)) / 2, 30, DIM, false);
	}
}
