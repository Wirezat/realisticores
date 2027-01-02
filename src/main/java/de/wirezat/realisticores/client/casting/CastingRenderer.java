package de.wirezat.realisticores.client.casting;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import de.wirezat.realisticores.client.MoltenLook;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FaceInfo;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * Draws molten metal in a block. Coordinates are pixels as seen from the front: x runs to the right, y up and z into
 * the block.
 *
 * @param <T> block entity with the metal
 */
abstract class CastingRenderer<T extends BlockEntity> implements BlockEntityRenderer<T> {
    private static final Direction[] UPRIGHT = Direction.Plane.HORIZONTAL.stream().toArray(Direction[]::new);

    private PoseStack.Pose pose;
    private MultiBufferSource buffers;
    private int light;

    /**
     * Draws the metal.
     *
     * @param block block entity with the metal
     * @param partialTick part of the tick that has passed
     */
    protected abstract void draw(T block, float partialTick);

    @Override
    public void render(T block, float partialTick, PoseStack stack, MultiBufferSource source, int packedLight,
            int overlay) {
        stack.pushPose();
        stack.translate(0.5F, 0, 0.5F);
        stack.mulPose(Axis.YP.rotationDegrees(
                180 - block.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING).toYRot()));
        stack.translate(-0.5F, 0, -0.5F);
        stack.scale(1 / 16F, 1 / 16F, 1 / 16F);
        pose = stack.last();
        buffers = source;
        light = packedLight;
        draw(block, partialTick);
        stack.popPose();
    }

    /**
     * How the surface of a metal looks.
     *
     * @param texture place of the texture in the block atlas
     * @param argb colour the texture is multiplied with
     * @param glowing whether it shines by itself
     */
    protected record Look(ResourceLocation texture, int argb, boolean glowing) {
        /**
         * Gives the look of a resting liquid.
         *
         * @param metal the liquid
         * @return its own texture and colour, glowing
         */
        static Look molten(FluidStack metal) {
            IClientFluidTypeExtensions look = IClientFluidTypeExtensions.of(metal.getFluid());
            return new Look(look.getStillTexture(metal), look.getTintColor(metal), true);
        }

        /**
         * Gives the look of something that has become solid.
         *
         * @param argb its colour
         * @return our grey texture in that colour, dull
         */
        static Look solid(int argb) {
            return new Look(MoltenLook.STILL, argb, false);
        }
    }

    /**
     * Draws the level surface of a resting metal.
     *
     * @param x0 left end
     * @param z0 front end
     * @param x1 right end
     * @param z1 back end
     * @param y height
     * @param look texture, colour and glow
     */
    protected void surface(float x0, float z0, float x1, float z1, float y, Look look) {
        VertexConsumer target = on(look.texture());
        float[][] corners = {{x1, z0}, {x1, z1}, {x0, z1}, {x0, z0}};
        for (float[] corner : corners) {
            corner(target, corner[0], y, corner[1], corner[0] / 16, corner[1] / 16, look.argb(),
                    look.glowing());
        }
    }

    /**
     * Draws the four sides of a falling stream.
     *
     * @param metal the metal
     * @param from left and front end
     * @param to right and back end
     * @param bottom lower end
     * @param top upper end
     */
    protected void stream(FluidStack metal, float from, float to, float bottom, float top) {
        IClientFluidTypeExtensions look = IClientFluidTypeExtensions.of(metal.getFluid());
        VertexConsumer target = on(look.getFlowingTexture(metal));
        float length = Math.min(1, (top - bottom) / 16);
        for (Direction side : UPRIGHT) {
            for (int corner = 0; corner < 4; corner++) {
                FaceInfo.VertexInfo ends = FaceInfo.fromFacing(side).getVertexInfo(corner);
                corner(target, ends.xFace == FaceInfo.Constants.MAX_X ? from : to,
                        ends.yFace == FaceInfo.Constants.MAX_Y ? top : bottom,
                        ends.zFace == FaceInfo.Constants.MAX_Z ? to : from, corner < 2 ? 0 : (to - from) / 16,
                        corner % 3 == 0 ? 0 : length, look.getTintColor(metal), true);
            }
        }
    }

    /**
     * Starts drawing with a texture of the block atlas.
     *
     * @param texture place of the texture
     * @return target for corners with texture places from 0 to 1
     */
    private VertexConsumer on(ResourceLocation texture) {
        return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(texture)
                .wrap(buffers.getBuffer(Sheets.cutoutBlockSheet()));
    }

    /**
     * Draws one corner of a quad.
     *
     * @param target target of the corners
     * @param x place from the left
     * @param y height
     * @param z depth
     * @param u column in the texture, 0 to 1
     * @param v row in the texture, 0 to 1
     * @param argb colour the texture is multiplied with
     * @param glowing whether it shines by itself
     */
    private void corner(VertexConsumer target, float x, float y, float z, float u, float v, int argb,
            boolean glowing) {
        target.addVertex(pose, 16 - x, y, z).setColor(argb).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(glowing ? LightTexture.FULL_BRIGHT : light).setNormal(pose, 0, 1, 0);
    }
}
