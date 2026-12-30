package de.wirezat.realisticores.client;

import de.wirezat.realisticores.RealisticOres;
import net.minecraft.resources.ResourceLocation;

/**
 * One 16x16 picture that lies over the picture of a pan.
 *
 * @param sprite sprite in the block atlas
 * @param color ARGB colour the sprite is multiplied with
 */
record PanLayer(ResourceLocation sprite, int color) {
    /**
     * Gives an uncoloured layer.
     *
     * @param path sprite path in the namespace of the mod
     * @return the layer
     */
    static PanLayer of(String path) {
        return new PanLayer(ResourceLocation.fromNamespaceAndPath(RealisticOres.MOD_ID, path), 0xFFFFFFFF);
    }

    /**
     * Gives the layer in another colour.
     *
     * @param tint ARGB colour
     * @return the coloured layer
     */
    PanLayer tinted(int tint) {
        return new PanLayer(sprite, tint);
    }
}
