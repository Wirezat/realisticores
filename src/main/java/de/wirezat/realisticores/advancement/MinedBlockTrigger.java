package de.wirezat.realisticores.advancement;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Collection;
import java.util.Optional;
import net.minecraft.advancements.Criterion;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.EntityPredicate;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Fires when a player mines one of the listed blocks with a tool that harvests it. */
public class MinedBlockTrigger extends SimpleCriterionTrigger<MinedBlockTrigger.TriggerInstance> {
    /**
     * Condition of one advancement criterion.
     *
     * @param player condition on the player, empty for any
     * @param blocks blocks that count
     */
    public record TriggerInstance(Optional<ContextAwarePredicate> player, HolderSet<Block> blocks)
            implements SimpleCriterionTrigger.SimpleInstance {
        public static final Codec<TriggerInstance> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                EntityPredicate.ADVANCEMENT_CODEC.optionalFieldOf("player").forGetter(TriggerInstance::player),
                RegistryCodecs.homogeneousList(Registries.BLOCK).fieldOf("blocks").forGetter(TriggerInstance::blocks)
        ).apply(instance, TriggerInstance::new));
    }

    /**
     * Creates a criterion met by mining any of some blocks.
     *
     * @param blocks blocks that count
     * @return the criterion
     */
    public static Criterion<TriggerInstance> mined(Collection<Block> blocks) {
        return ModTriggers.BLOCK_MINED.get().createCriterion(new TriggerInstance(Optional.empty(),
                HolderSet.direct(blocks.stream().map(BuiltInRegistries.BLOCK::wrapAsHolder).toList())));
    }

    @Override
    public Codec<TriggerInstance> codec() {
        return TriggerInstance.CODEC;
    }

    /**
     * Reports a mined block.
     *
     * @param player the mining player
     * @param state the mined block
     */
    public void trigger(ServerPlayer player, BlockState state) {
        trigger(player, instance -> state.is(instance.blocks()));
    }
}
