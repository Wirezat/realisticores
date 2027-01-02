package de.wirezat.realisticores.datagen;

import de.wirezat.realisticores.ModItems;
import de.wirezat.realisticores.RealisticOres;
import de.wirezat.realisticores.casting.ModCasting;
import de.wirezat.realisticores.metal.Metal;
import java.util.List;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.client.model.generators.ItemModelProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

/** Flat item models of the gems, raw materials, smelting products, ingots, nuggets, buckets and pans. */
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
        List.of(ModItems.COPPER_NUGGET, ModItems.SLAG, ModItems.IRON_BLOOM, ModItems.ROASTED_CHALCOCITE,
                ModItems.ROASTED_CHALCOPYRITE, ModItems.ROASTED_LIMONITE, ModItems.ROASTED_SIDERITE,
                ModItems.ROASTED_GALENA, ModItems.ROASTED_SPHALERITE, ModItems.ROASTED_PENTLANDITE,
                ModItems.ROASTED_COBALTITE).forEach(item -> basicItem(item.get()));
        basicItem(ModItems.UNOBTAINIUM.get());
        basicItem(ModItems.FIELD_BOOK.get());
        ModCasting.METALS.forEach(metal -> basicItem(metal.bucket().get()));
        ModItems.PANS.forEach(pan -> basicItem(pan.get()));
    }
}
