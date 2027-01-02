package de.wirezat.realisticores.datagen;

import de.wirezat.realisticores.RealisticOres;
import de.wirezat.realisticores.casting.ModCasting;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.FluidTagsProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.material.FlowingFluid;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

/** Common tags of the molten metals. */
final class ModFluidTags extends FluidTagsProvider {
    /**
     * Creates the provider.
     *
     * @param output target pack
     * @param registries registries of the generated pack
     * @param files helper that checks referenced files
     */
    ModFluidTags(PackOutput output, CompletableFuture<HolderLookup.Provider> registries, ExistingFileHelper files) {
        super(output, registries, RealisticOres.MOD_ID, files);
    }

    @Override
    protected void addTags(HolderLookup.Provider registries) {
        ModCasting.METALS.forEach(metal -> tag(FluidTags.create(
                ResourceLocation.fromNamespaceAndPath("c", "molten_" + metal.tag())))
                .add(metal.source().get(), ((FlowingFluid) metal.source().get()).getFlowing()));
    }
}
