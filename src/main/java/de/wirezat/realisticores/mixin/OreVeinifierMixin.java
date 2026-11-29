package de.wirezat.realisticores.mixin;

import de.wirezat.realisticores.OreConfig;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.NoiseChunk;
import net.minecraft.world.level.levelgen.OreVeinifier;
import net.minecraft.world.level.levelgen.PositionalRandomFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(OreVeinifier.class)
public abstract class OreVeinifierMixin {
    /**
     * Leaves out the ore and raw ore blocks of vanilla ore veins whose ore is suppressed; the filler rock stays.
     *
     * @param veinToggle noise choosing copper or iron veins
     * @param veinRidged noise shaping the veins
     * @param veinGap noise leaving gaps in the ore
     * @param random random source of the veins
     * @param cir callback holding the vein filler, replaced by one that skips suppressed ore blocks
     */
    @Inject(method = "create", at = @At("RETURN"), cancellable = true)
    private static void realisticores$skipSuppressedVeinOres(DensityFunction veinToggle, DensityFunction veinRidged,
            DensityFunction veinGap, PositionalRandomFactory random,
            CallbackInfoReturnable<NoiseChunk.BlockStateFiller> cir) {
        NoiseChunk.BlockStateFiller vein = cir.getReturnValue();
        cir.setReturnValue(context -> {
            BlockState state = vein.calculate(context);
            return state != null && OreConfig.matcher().suppressesVein(state) ? null : state;
        });
    }
}
