package io.github.huydangtruong.immortalcultivation.sort;

import io.github.huydangtruong.immortalcultivation.HeartElixirItem;
import io.github.huydangtruong.immortalcultivation.ElixirItem;
import io.github.huydangtruong.immortalcultivation.ImmortalCultivation;
import io.github.huydangtruong.immortalcultivation.rune.RuneEntry;
import io.github.huydangtruong.immortalcultivation.rune.Runes;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.HopperMenu;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;

/** D294: the Sort button. The client only says which part to sort; the server merges and orders the stacks (SortRules). */
public final class SortNet {
	private SortNet() {}

	/** Client to server: inventory = true sorts the player's 27 main slots, false the open chest / barrel / shulker / hopper. */
	public record Sort(boolean inventory) implements CustomPacketPayload {
		public static final Type<Sort> TYPE = new Type<>(Identifier.fromNamespaceAndPath(ImmortalCultivation.NAMESPACE, "sort"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Sort> CODEC = ByteBufCodecs.BOOL.map(Sort::new, Sort::inventory).cast();

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	public static void register() {
		PayloadTypeRegistry.serverboundPlay().register(Sort.TYPE, Sort.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Sort.TYPE, (payload, ctx) -> apply(ctx.player(), payload.inventory()));
	}

	/** True for the screens that get a container Sort button. */
	public static boolean sortable(AbstractContainerMenu menu) {
		return menu instanceof ChestMenu || menu instanceof ShulkerBoxMenu || menu instanceof HopperMenu;
	}

	/** Sorts one part of the open menu. Returns true when something could be sorted. Also called by game tests. */
	public static boolean apply(ServerPlayer p, boolean inventory) {
		if (p.isSpectator()) {
			return false;
		}
		AbstractContainerMenu menu = p.containerMenu;
		Inventory inv = p.getInventory();
		List<Slot> slots = new ArrayList<>();
		for (Slot s : menu.slots) {
			boolean mine = s.container == inv;
			if (inventory ? mine && s.getContainerSlot() >= Inventory.SELECTION_SIZE && s.getContainerSlot() < Inventory.INVENTORY_SIZE
				: !mine && sortable(menu)) {
				slots.add(s);
			}
		}
		if (slots.isEmpty()) {
			return false;
		}
		List<ItemStack> items = new ArrayList<>();
		for (Slot s : slots) {
			if (!s.getItem().isEmpty()) {
				items.add(s.getItem().copy());
			}
		}
		List<ItemStack> sorted = sort(items);
		for (int i = 0; i < slots.size(); i++) {
			slots.get(i).set(i < sorted.size() ? sorted.get(i) : ItemStack.EMPTY);
		}
		menu.broadcastChanges();
		return true;
	}

	/** Merges equal stacks into full ones, then orders them. Never more stacks than it was given. */
	public static List<ItemStack> sort(List<ItemStack> items) {
		List<ItemStack> merged = new ArrayList<>();
		for (ItemStack in : items) {
			ItemStack left = in.copy();
			for (ItemStack m : merged) {
				if (left.isEmpty()) {
					break;
				}
				if (ItemStack.isSameItemSameComponents(m, left) && m.getCount() < m.getMaxStackSize()) {
					int move = Math.min(left.getCount(), m.getMaxStackSize() - m.getCount());
					m.grow(move);
					left.shrink(move);
				}
			}
			if (!left.isEmpty()) {
				merged.add(left);
			}
		}
		merged.sort((a, b) -> SortRules.ORDER.compare(key(a), key(b)));
		return merged;
	}

	static SortRules.Key key(ItemStack s) {
		RuneEntry rune = Runes.entryOf(s);
		if (rune != null) {
			String type = rune.enchantment().unwrapKey().map(k -> k.identifier().getPath()).orElse("");
			return SortRules.Key.rune(type, rune.level(), s.getCount());
		}
		Identifier id = BuiltInRegistries.ITEM.getKey(s.getItem());
		String path = id.getPath();
		boolean enchanted = s.isEnchanted() || !Runes.inscribed(s).isEmpty();
		var eq = s.get(DataComponents.EQUIPPABLE);
		SortRules.Group g;
		if (SortRules.isWeaponPath(path)) {
			g = SortRules.Group.WEAPON;
		} else if (s.has(DataComponents.TOOL) || SortRules.isToolPath(path)) {
			g = SortRules.Group.TOOL;
		} else if (s.getItem() instanceof BlockItem) {
			g = SortRules.Group.BLOCK;
		} else if (eq != null && eq.slot().getType() == EquipmentSlot.Type.HUMANOID_ARMOR) {
			g = SortRules.Group.ARMOR;
		} else if (s.has(DataComponents.FOOD)) {
			g = SortRules.Group.FOOD;
		} else if (s.has(DataComponents.POTION_CONTENTS) || s.getItem() instanceof ElixirItem || s.getItem() instanceof HeartElixirItem) {
			g = SortRules.Group.POTION;
		} else if (s.has(DataComponents.STORED_ENCHANTMENTS)) {
			g = SortRules.Group.BOOK;
		} else if (id.getNamespace().equals(ImmortalCultivation.NAMESPACE)) {
			g = SortRules.Group.MOD;
		} else {
			g = SortRules.Group.MATERIAL;
		}
		return SortRules.Key.item(g, BuiltInRegistries.ITEM.getId(s.getItem()), enchanted, s.getCount(), s.getComponentsPatch().toString());
	}
}
