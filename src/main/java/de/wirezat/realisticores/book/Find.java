package de.wirezat.realisticores.book;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;

/**
 * One mined block that proved a deposit.
 *
 * @param pos the mined block
 * @param flagX world X of the part of the deposit it belongs to, see {@link Site#flagX}
 * @param flagZ world Z of that part
 */
public record Find(BlockPos pos, int flagX, int flagZ) {
    public static final Codec<Find> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BlockPos.CODEC.fieldOf("pos").forGetter(Find::pos),
            Codec.INT.fieldOf("flag_x").forGetter(Find::flagX),
            Codec.INT.fieldOf("flag_z").forGetter(Find::flagZ)).apply(instance, Find::new));
}
