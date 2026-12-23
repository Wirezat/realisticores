package de.wirezat.realisticores.datagen;

import de.wirezat.realisticores.ModItems;
import de.wirezat.realisticores.RealisticOres;
import de.wirezat.realisticores.metal.Metal;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.client.model.generators.ItemModelProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

/** Flat item models of the gems, raw materials, ingots and nuggets. */
final class ItemModels extends ItemModelProvider {
    /**
     * Creates the provider.
     *
     * @param output target pack
     * @param files helper that checks the textures
     */
    ItemModels(PackOutput output, ExistingFileHelper files) {
        super(output, RealisticOres.MOD_ID, files);
    }

    @Override
    protected void registerModels() {
        Resources.RESOURCES.forEach(resource -> basicItem(resource.item().asItem()));
        Resources.RAWS.forEach(raw -> basicItem(raw.item().asItem()));
        for (Metal metal : Metal.values()) {
            basicItem(metal.ingot().get());
            basicItem(metal.nugget().get());
        }
        basicItem(ModItems.COPPER_NUGGET.get());
    }
}
