package de.wirezat.realisticores.ophiolite;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import de.wirezat.realisticores.OreConfig;
import net.neoforged.neoforge.common.conditions.ICondition;

/**
 * Recipe condition that holds while the refining of osmiridium into one metal is switched on in the config.
 *
 * @param metal metal the recipe yields, {@code osmium} or {@code iridium}
 */
public record RefiningCondition(String metal) implements ICondition {
    public static final MapCodec<RefiningCondition> CODEC = Codec.STRING.fieldOf("metal")
            .xmap(RefiningCondition::new, RefiningCondition::metal);

    @Override
    public boolean test(IContext context) {
        return OreConfig.refines(metal);
    }

    @Override
    public MapCodec<? extends ICondition> codec() {
        return CODEC;
    }
}
