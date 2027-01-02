package de.wirezat.realisticores.client;

import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.systems.RenderSystem;
import de.wirezat.realisticores.RealisticOres;
import de.wirezat.realisticores.casting.MoltenMetal;
import de.wirezat.realisticores.casting.MoltenMetals;
import de.wirezat.realisticores.machine.MeltColor;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.FluidStack;
import org.joml.Vector3f;

/**
 * Look of a molten metal: a grey texture in the melt colour of its ingot.
 *
 * @param metal the metal
 */
public record MoltenLook(MoltenMetal metal) implements IClientFluidTypeExtensions {
    public static final ResourceLocation STILL =
            ResourceLocation.fromNamespaceAndPath(RealisticOres.MOD_ID, "block/molten_still");
    public static final ResourceLocation FLOWING =
            ResourceLocation.fromNamespaceAndPath(RealisticOres.MOD_ID, "block/molten_flow");

    /**
     * Gives the texture of a resting liquid.
     *
     * @param metal the liquid
     * @return its own texture, ours if it has none
     */
    public static ResourceLocation still(FluidStack metal) {
        ResourceLocation own = IClientFluidTypeExtensions.of(metal.getFluid()).getStillTexture(metal);
        return own == null ? STILL : own;
    }

    /**
     * Gives the texture of a running liquid.
     *
     * @param metal the liquid
     * @return its own texture, ours if it has none
     */
    public static ResourceLocation flowing(FluidStack metal) {
        ResourceLocation own = IClientFluidTypeExtensions.of(metal.getFluid()).getFlowingTexture(metal);
        return own == null ? FLOWING : own;
    }

    @Override
    public int getTintColor() {
        MoltenMetal found = MoltenMetals.of(metal.source().get()).orElse(metal);
        return 0xFF000000 | MeltColor.of(found.ownItems().get().ingot()).melt();
    }

    @Override
    public ResourceLocation getStillTexture() {
        return STILL;
    }

    @Override
    public ResourceLocation getFlowingTexture() {
        return FLOWING;
    }

    @Override
    public Vector3f modifyFogColor(Camera camera, float partialTick, ClientLevel level, int renderDistance,
            float darkenWorldAmount, Vector3f fluidFogColor) {
        return Vec3.fromRGB24(getTintColor()).toVector3f();
    }

    @Override
    public void modifyFogRender(Camera camera, FogRenderer.FogMode mode, float renderDistance, float partialTick,
            float nearDistance, float farDistance, FogShape shape) {
        if (!camera.getEntity().isSpectator()) {
            RenderSystem.setShaderFogStart(0.25F);
            RenderSystem.setShaderFogEnd(1);
        }
    }
}
