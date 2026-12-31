package de.wirezat.realisticores.client.machine;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Draws items that glow in the colour of a melt. */
final class WarmItem {
    private static final RenderType ITEM = RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS);
    private static final RenderType VEIL = RenderType.create("realisticores_warm_item",
            DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, RenderType.SMALL_BUFFER_SIZE,
            RenderType.CompositeState.builder().setShaderState(RenderStateShard.POSITION_COLOR_SHADER)
                    .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                    .setDepthTestState(RenderStateShard.EQUAL_DEPTH_TEST).setCullState(RenderStateShard.NO_CULL)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE).createCompositeState(false));
    private static final int ICON = 16;

    private WarmItem() {
    }

    /**
     * A target that keeps only the places of the corners and gives all of them one colour.
     *
     * @param target target of the corners
     * @param argb colour as 0xAARRGGBB
     */
    private record Veil(VertexConsumer target, int argb) implements VertexConsumer {
        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            target.addVertex(x, y, z).setColor(argb);
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            return this;
        }
    }

    /**
     * Gives the model of an item.
     *
     * @param stack the item
     * @return the model
     */
    static BakedModel model(ItemStack stack) {
        return Minecraft.getInstance().getItemRenderer().getModel(stack, null, null, 0);
    }

    /**
     * Draws an item around the origin, one unit wide.
     *
     * @param item the item
     * @param context how the model is turned and sized
     * @param pose place of the item
     * @param buffers targets of the corners
     * @param light packed light the item is drawn with
     * @param veil colour laid over the item as 0xAARRGGBB, without effect at an alpha of 0
     */
    static void draw(Item item, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light,
            int veil) {
        ItemStack stack = new ItemStack(item);
        stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, false);
        ItemRenderer renderer = Minecraft.getInstance().getItemRenderer();
        BakedModel model = model(stack);
        if (model.isCustomRenderer()) {
            renderer.render(stack, context, false, pose, buffers, light, OverlayTexture.NO_OVERLAY, model);
            return;
        }
        renderer.render(stack, context, false, pose, type -> buffers.getBuffer(ITEM), light,
                OverlayTexture.NO_OVERLAY, model);
        if (veil >>> 24 > 0) {
            renderer.render(stack, context, false, pose, type -> new Veil(buffers.getBuffer(VEIL), veil), light,
                    OverlayTexture.NO_OVERLAY, model);
        }
    }

    /**
     * Draws an icon into a window.
     *
     * @param graphics graphics to draw with
     * @param item the item
     * @param x column of its middle
     * @param y row of its middle
     * @param z height above the window
     * @param size edge length in pixels
     * @param veil colour laid over the item as 0xAARRGGBB
     */
    static void icon(GuiGraphics graphics, Item item, float x, float y, float z, float size, int veil) {
        boolean flat = !model(new ItemStack(item)).usesBlockLight();
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, z);
        graphics.pose().scale(size, -size, ICON);
        if (flat) {
            Lighting.setupForFlatItems();
        }
        draw(item, ItemDisplayContext.GUI, graphics.pose(), graphics.bufferSource(), LightTexture.FULL_BRIGHT, veil);
        graphics.flush();
        if (flat) {
            Lighting.setupFor3DItems();
        }
        graphics.pose().popPose();
    }
}
