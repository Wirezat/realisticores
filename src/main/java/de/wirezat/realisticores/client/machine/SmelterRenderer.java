package de.wirezat.realisticores.client.machine;

import com.mojang.blaze3d.vertex.PoseStack;
import de.wirezat.realisticores.smelter.SmelterBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.phys.AABB;

/** Hands a smelter to the renderer of its station. */
public class SmelterRenderer implements BlockEntityRenderer<SmelterBlockEntity> {
    private final CrucibleRenderer crucible = new CrucibleRenderer();
    private final ShaftFurnaceRenderer shaftFurnace = new ShaftFurnaceRenderer();
    private final PhlegethonForgeRenderer forge = new PhlegethonForgeRenderer();

    @Override
    public void render(SmelterBlockEntity smelter, float partialTick, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        switch (smelter.station()) {
            case CRUCIBLE -> crucible.render(smelter, partialTick, pose, buffers, light, overlay);
            case SHAFT_FURNACE -> shaftFurnace.render(smelter, partialTick, pose, buffers, light, overlay);
            case PHLEGETHON_FORGE -> forge.render(smelter, partialTick, pose, buffers, light, overlay);
        }
    }

    @Override
    public int getViewDistance() {
        return crucible.getViewDistance();
    }

    @Override
    public AABB getRenderBoundingBox(SmelterBlockEntity smelter) {
        return crucible.getRenderBoundingBox(smelter);
    }
}
