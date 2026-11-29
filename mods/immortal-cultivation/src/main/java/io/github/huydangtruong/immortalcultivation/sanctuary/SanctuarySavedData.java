package io.github.huydangtruong.immortalcultivation.sanctuary;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.huydangtruong.immortalcultivation.ImmortalCultivation;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * D301: every Sanctuary Star in the world and its diamonds. Kept here (not in a block entity) so the spawn check knows the
 * stars even when their chunk is not loaded. Positions are packed BlockPos longs.
 */
public class SanctuarySavedData extends SavedData {
	public record Star(String dimension, long pos, int diamonds) {
		public static final Codec<Star> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.STRING.fieldOf("dimension").forGetter(Star::dimension),
			Codec.LONG.fieldOf("pos").forGetter(Star::pos),
			Codec.INT.fieldOf("diamonds").forGetter(Star::diamonds)
		).apply(i, Star::new));
	}

	private static final Codec<SanctuarySavedData> CODEC = RecordCodecBuilder.create(i -> i.group(
		Star.CODEC.listOf().optionalFieldOf("stars", List.of()).forGetter(d -> d.stars)
	).apply(i, SanctuarySavedData::new));

	public static final SavedDataType<SanctuarySavedData> TYPE = new SavedDataType<>(
		Identifier.fromNamespaceAndPath(ImmortalCultivation.NAMESPACE, "sanctuary_stars"), SanctuarySavedData::new, CODEC, null);

	final List<Star> stars = new ArrayList<>();

	public SanctuarySavedData() {}

	private SanctuarySavedData(List<Star> stars) {
		this.stars.addAll(stars);
	}

	public static SanctuarySavedData of(MinecraftServer server) {
		return server.getDataStorage().computeIfAbsent(TYPE);
	}

	public Star find(String dimension, long pos) {
		for (Star s : stars) {
			if (s.pos() == pos && s.dimension().equals(dimension)) {
				return s;
			}
		}
		return null;
	}

	public void put(String dimension, long pos, int diamonds) {
		stars.removeIf(s -> s.pos() == pos && s.dimension().equals(dimension));
		stars.add(new Star(dimension, pos, diamonds));
		setDirty();
	}

	public void remove(String dimension, long pos) {
		if (stars.removeIf(s -> s.pos() == pos && s.dimension().equals(dimension))) {
			setDirty();
		}
	}
}
