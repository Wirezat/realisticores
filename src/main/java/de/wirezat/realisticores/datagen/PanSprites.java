package de.wirezat.realisticores.datagen;

import de.wirezat.realisticores.RealisticOres;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.IntFunction;
import net.minecraft.client.renderer.texture.atlas.sources.Unstitcher;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.common.data.SpriteSourceProvider;

/** Cuts the sheets of the pan animation into sprites of the block atlas. */
final class PanSprites extends SpriteSourceProvider {
    private static final int HEAVES = 5;
    private static final int LEVELS = 5;
    private static final int STAGES = 5;
    private static final List<String> GRAINS = List.of("fine", "coarse", "clump");

    /**
     * Creates the provider.
     *
     * @param output target pack
     * @param lookup registry lookup
     * @param files helper that checks the textures
     */
    PanSprites(PackOutput output, CompletableFuture<HolderLookup.Provider> lookup, ExistingFileHelper files) {
        super(output, lookup, RealisticOres.MOD_ID, files);
    }

    @Override
    protected void gather() {
        sheet("water", 65, 25, row -> "water/" + (row / HEAVES + 1) + "_" + row % HEAVES);
        sheet("swirl", 8, 10, row -> (row < LEVELS ? "swirl/" : "swirl_calm/") + (row % LEVELS + 1));
        sheet("sediment", 8, 15, row -> "sediment/" + GRAINS.get(row / STAGES) + "_" + row % STAGES);
        sheet("specks", 8, 5, row -> "specks/" + row);
        sheet("drops", 7, 2, row -> "drops/" + (row + 1));
    }

    /**
     * Adds every tile of a sheet as a sprite.
     *
     * @param name sheet in {@code textures/pan/}
     * @param columns tiles per row
     * @param rows number of rows
     * @param prefix sprite path of a row below {@code pan/}, without the column
     */
    private void sheet(String name, int columns, int rows, IntFunction<String> prefix) {
        List<Unstitcher.Region> regions = new ArrayList<>();
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                regions.add(new Unstitcher.Region(id(prefix.apply(row) + "_" + column), column, row, 1, 1));
            }
        }
        atlas(BLOCKS_ATLAS).addSource(new Unstitcher(id(name), regions, columns, rows));
    }

    /**
     * Gives the id of a pan sprite or sheet.
     *
     * @param path path below {@code pan/}
     * @return the id
     */
    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(RealisticOres.MOD_ID, "pan/" + path);
    }
}
