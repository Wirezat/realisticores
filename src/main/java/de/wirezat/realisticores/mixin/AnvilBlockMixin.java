package de.wirezat.realisticores.mixin;

import de.wirezat.realisticores.ModBlocks;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Wears the bronze anvil down in the same stages as the vanilla anvil. */
@Mixin(AnvilBlock.class)
public abstract class AnvilBlockMixin {
    /**
     * Gives the next wear stage of a bronze anvil.
     *
     * @param state the anvil that takes damage
     * @param result the next stage facing the same way, untouched for the last stage and other anvils
     */
    @Inject(method = "damage", at = @At("HEAD"), cancellable = true)
    private static void realisticores$damageBronzeAnvil(BlockState state, CallbackInfoReturnable<BlockState> result) {
        if (state.is(ModBlocks.BRONZE_ANVIL)) {
            result.setReturnValue(ModBlocks.CHIPPED_BRONZE_ANVIL.get().withPropertiesOf(state));
        } else if (state.is(ModBlocks.CHIPPED_BRONZE_ANVIL)) {
            result.setReturnValue(ModBlocks.DAMAGED_BRONZE_ANVIL.get().withPropertiesOf(state));
        }
    }
}
