package io.github.huydangtruong.immortalcultivation.sanctuary;

import io.github.huydangtruong.immortalcultivation.ImmortalCultivation;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * D301: the Sanctuary Star screen, like a beacon's: one slot that takes diamonds. Diamonds put in are absorbed at once (+1
 * side each, up to 96); what the star cannot take stays in the slot and goes back to the player on close.
 *
 * Slots: 0 the diamond slot, 1..36 player inventory.
 */
public class SanctuaryMenu extends AbstractContainerMenu {
	public static final int W = 176;
	public static final int H = 166;
	public static final int SLOT_X = 80;
	public static final int SLOT_Y = 46;

	public static final ExtendedMenuType<SanctuaryMenu, BlockPos> TYPE = Registry.register(BuiltInRegistries.MENU,
		Identifier.fromNamespaceAndPath(ImmortalCultivation.NAMESPACE, "sanctuary_star"),
		new ExtendedMenuType<>((id, inv, pos) -> new SanctuaryMenu(id, inv, null, pos), BlockPos.STREAM_CODEC));

	private final ServerLevel level;
	private final BlockPos pos;
	private final ContainerLevelAccess access;
	private final DataSlot diamonds = DataSlot.standalone();
	private final SimpleContainer input = new SimpleContainer(1) {
		@Override
		public void setChanged() {
			super.setChanged();
			slotsChanged(this);
		}
	};

	public SanctuaryMenu(int id, Inventory inv, ServerLevel level, BlockPos pos) {
		super(TYPE, id);
		this.level = level;
		this.pos = pos;
		this.access = level == null ? ContainerLevelAccess.NULL : ContainerLevelAccess.create(level, pos);
		if (level != null) {
			diamonds.set(SanctuaryStar.diamonds(level, pos));
		}
		addSlot(new Slot(input, 0, SLOT_X, SLOT_Y) {
			@Override
			public boolean mayPlace(ItemStack s) {
				return s.is(Items.DIAMOND);
			}
		});
		addStandardInventorySlots(inv, 8, 84);
		addDataSlot(diamonds);
	}

	public static void init() {
		TYPE.getStreamCodec(); // touch the class so the menu type is registered
	}

	public int diamonds() {
		return diamonds.get();
	}

	@Override
	public void slotsChanged(Container c) {
		super.slotsChanged(c);
		if (level == null || c != input) {
			return;
		}
		ItemStack s = input.getItem(0);
		if (!s.is(Items.DIAMOND)) {
			return;
		}
		int have = SanctuaryStar.diamonds(level, pos);
		int take = SanctuaryRules.absorb(have, s.getCount());
		if (take > 0) {
			SanctuaryStar.setDiamonds(level, pos, have + take);
			diamonds.set(have + take);
			s.shrink(take);
			input.setItem(0, s.isEmpty() ? ItemStack.EMPTY : s);
			level.playSound(null, pos, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 1f, 1f);
		}
	}

	@Override
	public boolean stillValid(Player p) {
		return stillValid(access, p, SanctuaryStar.BLOCK);
	}

	@Override
	public void removed(Player p) {
		super.removed(p);
		access.execute((l, bp) -> clearContainer(p, input));
	}

	@Override
	public ItemStack quickMoveStack(Player p, int index) {
		Slot slot = slots.get(index);
		if (!slot.hasItem()) {
			return ItemStack.EMPTY;
		}
		ItemStack stack = slot.getItem();
		ItemStack copy = stack.copy();
		if (index == 0) {
			if (!moveItemStackTo(stack, 1, 37, true)) {
				return ItemStack.EMPTY;
			}
		} else if (!stack.is(Items.DIAMOND) || !moveItemStackTo(stack, 0, 1, false)) {
			return ItemStack.EMPTY;
		}
		if (stack.isEmpty()) {
			slot.setByPlayer(ItemStack.EMPTY);
		} else {
			slot.setChanged();
		}
		return copy;
	}
}
