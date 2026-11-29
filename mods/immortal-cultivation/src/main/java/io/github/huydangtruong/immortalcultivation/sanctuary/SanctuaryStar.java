package io.github.huydangtruong.immortalcultivation.sanctuary;

import io.github.huydangtruong.immortalcultivation.ImmortalCultivation;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;

/**
 * D301 Sanctuary Star: no hostile mob spawns naturally or from a spawner in a square around it (32 x 32, +1 per diamond fed
 * to it, up to 128 x 128), from the bottom to the top of the world. Spawn eggs, commands and events still spawn. Breaking
 * it loses the diamonds.
 */
public final class SanctuaryStar extends Block {
	public static final Identifier ID = Identifier.fromNamespaceAndPath(ImmortalCultivation.NAMESPACE, "sanctuary_star");
	public static final Block BLOCK = Registry.register(BuiltInRegistries.BLOCK, ID, new SanctuaryStar(Properties.of()
		.setId(ResourceKey.create(Registries.BLOCK, ID))
		.mapColor(MapColor.DIAMOND)
		.strength(5f, 1200f)
		.requiresCorrectToolForDrops()
		.lightLevel(s -> 12)
		.pushReaction(PushReaction.IMMOVEABLE)
		.sound(SoundType.METAL)));
	public static final ResourceKey<Item> ITEM_KEY = ResourceKey.create(Registries.ITEM, ID);
	public static final Item ITEM = Registry.register(BuiltInRegistries.ITEM, ITEM_KEY,
		new BlockItem(BLOCK, new Item.Properties().setId(ITEM_KEY).useBlockDescriptionPrefix().rarity(Rarity.EPIC)));

	private SanctuaryStar(Properties p) {
		super(p);
	}

	public static void init() {
		SanctuaryMenu.init();
		ResourceKey<CreativeModeTab> tab = ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.withDefaultNamespace("functional_blocks"));
		CreativeModeTabEvents.modifyOutputEvent(tab).register(out -> out.accept(ITEM));
	}

	static String dimension(Level level) {
		return level.dimension().identifier().toString();
	}

	/** Diamonds in the star at pos (0 when it has none or is unknown). */
	public static int diamonds(ServerLevel level, BlockPos pos) {
		SanctuarySavedData.Star s = SanctuarySavedData.of(level.getServer()).find(dimension(level), pos.asLong());
		return s == null ? 0 : s.diamonds();
	}

	static void setDiamonds(ServerLevel level, BlockPos pos, int diamonds) {
		SanctuarySavedData.of(level.getServer()).put(dimension(level), pos.asLong(), diamonds);
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
		super.onPlace(state, level, pos, old, moved);
		if (level instanceof ServerLevel sl && !old.is(this)) {
			setDiamonds(sl, pos, 0); // a new star starts at 32 x 32
		}
	}

	@Override
	protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
		super.affectNeighborsAfterRemoval(state, level, pos, moved);
		if (!level.getBlockState(pos).is(this)) {
			SanctuarySavedData.of(level.getServer()).remove(dimension(level), pos.asLong()); // D301: the diamonds are lost
		}
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (player instanceof ServerPlayer sp && level instanceof ServerLevel sl) {
			sp.openMenu(new ExtendedMenuProvider<BlockPos>() {
				@Override
				public BlockPos getScreenOpeningData(ServerPlayer p) {
					return pos;
				}

				@Override
				public Component getDisplayName() {
					return Component.translatable("block.permahearts.sanctuary_star");
				}

				@Override
				public AbstractContainerMenu createMenu(int id, Inventory inv, Player p) {
					return new SanctuaryMenu(id, inv, sl, pos);
				}
			});
		}
		return InteractionResult.SUCCESS;
	}

	/** The reasons a star blocks: natural spawning (patrols, phantoms included) and spawners. */
	static boolean blockedReason(EntitySpawnReason reason) {
		return reason == EntitySpawnReason.NATURAL || reason == EntitySpawnReason.CHUNK_GENERATION || reason == EntitySpawnReason.SPAWNER
			|| reason == EntitySpawnReason.TRIAL_SPAWNER || reason == EntitySpawnReason.PATROL;
	}

	/** D301: whether a hostile mob of this type may not spawn at pos for this reason. */
	public static boolean blocks(ServerLevel level, EntityType<?> type, EntitySpawnReason reason, BlockPos pos) {
		return type.getCategory() == MobCategory.MONSTER && blockedReason(reason) && guarded(level, pos);
	}

	/** Whether pos lies in the square of a Sanctuary Star of this dimension. */
	public static boolean guarded(ServerLevel level, BlockPos pos) {
		SanctuarySavedData data = SanctuarySavedData.of(level.getServer());
		if (data.stars.isEmpty()) {
			return false;
		}
		String dim = dimension(level);
		for (SanctuarySavedData.Star s : data.stars) {
			if (s.dimension().equals(dim)) {
				BlockPos sp = BlockPos.of(s.pos());
				if (SanctuaryRules.covers(sp.getX(), sp.getZ(), s.diamonds(), pos.getX(), pos.getZ())) {
					return true;
				}
			}
		}
		return false;
	}
}
