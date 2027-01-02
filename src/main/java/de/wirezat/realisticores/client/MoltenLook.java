package de.wirezat.realisticores.client;

import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.systems.RenderSystem;
import de.wirezat.realisticores.RealisticOres;
import de.wirezat.realisticores.casting.MoltenMetal;
import de.wirezat.realisticores.machine.MeltColor;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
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

    @Override
    public int getTintColor() {
        return 0xFF000000 | MeltColor.of(metal.ownItems().get().ingot()).melt();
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
