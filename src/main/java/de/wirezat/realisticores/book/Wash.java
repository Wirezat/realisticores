package de.wirezat.realisticores.book;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import de.wirezat.realisticores.indicator.Grains;
import de.wirezat.realisticores.indicator.IndicatorLook;
import java.util.Optional;
import net.minecraft.core.BlockPos;

/**
 * One wash that held grains.
 *
 * @param pos the washed block
 * @param grains grains of the wash
 * @param look sprite of the mineral with a look in the wash, empty if none has one
 */
public record Wash(BlockPos pos, Grains grains, Optional<IndicatorLook> look) {
    public static final Codec<Wash> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BlockPos.CODEC.fieldOf("pos").forGetter(Wash::pos),
            Grains.CODEC.fieldOf("grains").forGetter(Wash::grains),
            IndicatorLook.CODEC.optionalFieldOf("look").forGetter(Wash::look)).apply(instance, Wash::new));
}
