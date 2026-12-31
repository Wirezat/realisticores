package de.wirezat.realisticores.smelter;

import com.mojang.serialization.Codec;
import java.util.Locale;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;

/** Furnace a smelter recipe runs in. */
public enum Station implements StringRepresentable {
    CRUCIBLE, SHAFT_FURNACE, PHLEGETHON_FORGE;

    public static final Codec<Station> CODEC = StringRepresentable.fromEnum(Station::values);
    public static final StreamCodec<RegistryFriendlyByteBuf, Station> STREAM_CODEC =
            NeoForgeStreamCodecs.enumCodec(Station.class);

    /**
     * Tells whether the furnace has a place for a nether star.
     *
     * @return true for the phlegethon forge
     */
    public boolean holdsStar() {
        return this == PHLEGETHON_FORGE;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
