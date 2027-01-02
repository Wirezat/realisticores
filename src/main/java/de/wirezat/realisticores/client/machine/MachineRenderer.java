package de.wirezat.realisticores.client.machine;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import de.wirezat.realisticores.RealisticOres;
import de.wirezat.realisticores.machine.MachineBlockEntity;
import de.wirezat.realisticores.machine.MachineRun;
import de.wirezat.realisticores.machine.MeltColor;
import de.wirezat.realisticores.smelter.SmelterBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FaceInfo;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;

/**
 * Draws the moving parts of a machine. Coordinates are pixels as seen from the front: x runs to the right, y up and z
 * into the block.
 *
 * @param <T> block entity of the machine
 */
public abstract class MachineRenderer<T extends MachineBlockEntity> implements BlockEntityRenderer<T> {
    protected static final int FIRE = 0xFF9A2C;
    protected static final int WHITE = 0xFFFFFF;
    protected static final ResourceLocation COAL = part("coal");
    protected static final ResourceLocation EMBERS = part("embers");
    protected static final ResourceLocation BLANK = part("white");
    protected static final ResourceLocation STREAM_SHINE = part("stream_shine");
    protected static final Direction[] ALL = Direction.values();

    private static final RenderType GLOW = RenderType.eyes(
            ResourceLocation.fromNamespaceAndPath(RealisticOres.MOD_ID, "textures/entity/machine_glow.png"));
    private static final int VIEW_DISTANCE = 48;
    private static final int DAY = 24_000;
    private static final float GLOW_LIFT = 0.6F;
    private static final double MARGIN = 0.6;
    private static final float DROP = 21;
    private static final float SOLID = 1.24F;

    protected PoseStack pose;
    protected int light;
    protected float seconds;
    protected float partialTick;
    protected T machine;
    private MultiBufferSource buffers;
    private Direction facing;

    /**
     * Draws the machine.
     *
     * @param run what the machine does
     * @param time point in the run, 0 to 1
     * @param lit whether fuel burns
     */
    protected abstract void draw(MachineRun run, float time, boolean lit);

    /**
     * Gives the point in the run.
     *
     * @param run what the machine does
     * @param progress ticks the run has taken so far
     * @return point from 0 to 1
     */
    protected float time(MachineRun run, float progress) {
        float share = run.total() == 0 ? 0 : progress / run.total();
        return machine instanceof SmelterBlockEntity smelter ? Tap.of(smelter.station()).point(run, share) : share;
    }

    @Override
    public void render(T machine, float partialTick, PoseStack stack, MultiBufferSource source, int packedLight,
            int overlay) {
        BlockState state = machine.getBlockState();
        MachineRun run = machine.clock().run();
        this.machine = machine;
        this.partialTick = partialTick;
        pose = stack;
        buffers = source;
        light = packedLight;
        facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        long gameTime = machine.getLevel().getGameTime();
        seconds = (gameTime % DAY + partialTick) / 20;
        stack.pushPose();
        stack.translate(0.5F, 0, 0.5F);
        stack.mulPose(Axis.YP.rotationDegrees(180 - facing.toYRot()));
        stack.translate(-0.5F, 0, -0.5F);
        stack.scale(1 / 16F, 1 / 16F, 1 / 16F);
        draw(run, time(run, machine.clock().progress(gameTime, partialTick)),
                state.getValue(BlockStateProperties.LIT));
        stack.popPose();
        this.machine = null;
    }

    @Override
    public int getViewDistance() {
        return VIEW_DISTANCE;
    }

    @Override
    public AABB getRenderBoundingBox(T machine) {
        return new AABB(machine.getBlockPos()).inflate(MARGIN);
    }

    /**
     * Gives the share of a section of the run that has passed, eased in and out.
     *
     * @param t point in the run, 0 to 1
     * @param from start of the section
     * @param to end of the section
     * @return 0 before the section to 1 after it
     */
    protected static float part(float t, float from, float to) {
        float k = Mth.clamp((t - from) / (to - from), 0, 1);
        return k * k * (3 - 2 * k);
    }

    /**
     * Gives the place of a texture for moving parts.
     *
     * @param name file name without ending
     * @return its place in the block atlas
     */
    protected static ResourceLocation part(String name) {
        return ResourceLocation.fromNamespaceAndPath(RealisticOres.MOD_ID, "block/machine/" + name);
    }

    /**
     * Gives the place of a block model that only renderers use.
     *
     * @param name file name without ending
     * @return its place among the models
     */
    protected static ModelResourceLocation model(String name) {
        return ModelResourceLocation.standalone(
                ResourceLocation.fromNamespaceAndPath(RealisticOres.MOD_ID, "block/" + name));
    }

    /**
     * Mixes two colours.
     *
     * @param from first colour as 0xRRGGBB
     * @param to second colour as 0xRRGGBB
     * @param share share of the second colour, 0 to 1
     * @return the mixed colour
     */
    protected static int mix(int from, int to, float share) {
        int mixed = 0;
        for (int shift = 16; shift >= 0; shift -= 8) {
            mixed |= Math.round(Mth.lerp(share, from >> shift & 255, to >> shift & 255)) << shift;
        }
        return mixed;
    }

    /**
     * Starts drawing opaque parts with a texture of the block atlas.
     *
     * @param texture place of the texture
     * @return target for corners with texture places from 0 to 1
     */
    protected VertexConsumer opaque(ResourceLocation texture) {
        return on(texture, Sheets.cutoutBlockSheet());
    }

    /**
     * Starts drawing see-through parts with a texture of the block atlas.
     *
     * @param texture place of the texture
     * @return target for corners with texture places from 0 to 1
     */
    protected VertexConsumer clear(ResourceLocation texture) {
        return on(texture, Sheets.translucentCullBlockSheet());
    }

    /**
     * Starts drawing with a texture of the block atlas.
     *
     * @param texture place of the texture
     * @param type how the corners are drawn
     * @return target for corners with texture places from 0 to 1
     */
    private VertexConsumer on(ResourceLocation texture, RenderType type) {
        return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(texture)
                .wrap(buffers.getBuffer(type));
    }

    /**
     * Starts drawing triangles of coloured light that are added to the picture.
     *
     * @return target for corners with a place and a colour
     */
    protected VertexConsumer rays() {
        return buffers.getBuffer(RenderType.dragonRays());
    }

    /**
     * Draws a block model that only renderers use.
     *
     * @param place place of the model
     */
    protected void model(ModelResourceLocation place) {
        Minecraft minecraft = Minecraft.getInstance();
        pose.pushPose();
        pose.scale(16, 16, 16);
        minecraft.getBlockRenderer().getModelRenderer().renderModel(pose.last(),
                buffers.getBuffer(Sheets.cutoutBlockSheet()), null, minecraft.getModelManager().getModel(place), 1, 1,
                1, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    /**
     * Draws an item around the origin, one unit wide.
     *
     * @param stack the item
     * @param brightness packed light the item is drawn with
     */
    protected void item(ItemStack stack, int brightness) {
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.getItemRenderer().renderStatic(stack, ItemDisplayContext.FIXED, brightness,
                OverlayTexture.NO_OVERLAY, pose, buffers, minecraft.level, 0);
    }

    /**
     * Draws the four real items of the charge, which fall in from above, glow and melt.
     *
     * @param items times of the machine
     * @param run what the machine does
     * @param time point in the run, 0 to 1
     * @param size width of an item in pixels
     * @param sinking pixels the items sink during a run
     * @param places where the items rest: from the left, into the block and height
     */
    protected void charge(MeltingItems items, MachineRun run, float time, float size, float sinking,
            float[][] places) {
        int veil = items.veil(time, MeltColor.of(run.tint()));
        for (int item = 0; item < places.length; item++) {
            float fall = ThrownItems.flight(time, item);
            float left = items.left(time, item);
            if (fall <= 0 || left <= 0) {
                continue;
            }
            float[] place = places[item];
            boolean second = MeltingItems.input(item, run.primary() != Items.AIR,
                    run.secondary() != Items.AIR) == 1;
            Item thrown = second ? run.secondary() : run.primary();
            boolean solid = WarmItem.model(new ItemStack(thrown)).isGui3d();
            float width = size * left * (solid ? SOLID : 1);
            pose.pushPose();
            pose.translate(16 - place[0], place[2] + (DROP - place[2]) * (1 - fall * fall)
                    - sinking * Math.max(0, time - ThrownItems.landing(item)) + (solid ? width / 4 : 0), place[1]);
            pose.mulPose(Axis.YP.rotation(1.3F * item + 0.4F));
            pose.mulPose(Axis.XP.rotationDegrees(90));
            pose.scale(width, width, width);
            WarmItem.draw(thrown, ItemDisplayContext.FIXED, pose, buffers, light, veil);
            pose.popPose();
        }
    }

    /**
     * Draws some sides of a box, the texture starting at the corner of each side.
     *
     * @param target target from {@link #opaque} or {@link #clear}
     * @param x0 left end
     * @param y0 lower end
     * @param z0 front end
     * @param x1 right end
     * @param y1 upper end
     * @param z1 back end
     * @param argb colour the texture is multiplied with
     * @param glowing whether the box shines by itself
     * @param sides sides to draw, north is the front and west the right
     */
    protected void box(VertexConsumer target, float x0, float y0, float z0, float x1, float y1, float z1, int argb,
            boolean glowing, Direction... sides) {
        for (Direction side : sides) {
            float width = Math.min(1, (side.getAxis() == Direction.Axis.X ? z1 - z0 : x1 - x0) / 16);
            float height = Math.min(1, (side.getAxis() == Direction.Axis.Y ? z1 - z0 : y1 - y0) / 16);
            for (int corner = 0; corner < 4; corner++) {
                FaceInfo.VertexInfo ends = FaceInfo.fromFacing(side).getVertexInfo(corner);
                corner(target, ends.xFace == FaceInfo.Constants.MAX_X ? x0 : x1,
                        ends.yFace == FaceInfo.Constants.MAX_Y ? y1 : y0,
                        ends.zFace == FaceInfo.Constants.MAX_Z ? z1 : z0, corner < 2 ? 0 : width,
                        corner % 3 == 0 ? 0 : height, argb, glowing, side);
            }
        }
    }

    /**
     * Draws a level surface that shows the texture as it lies in the block.
     *
     * @param target target from {@link #opaque} or {@link #clear}
     * @param x0 left end
     * @param z0 front end
     * @param x1 right end
     * @param z1 back end
     * @param y height
     * @param argb colour the texture is multiplied with
     */
    protected void surface(VertexConsumer target, float x0, float z0, float x1, float z1, float y, int argb) {
        corner(target, x1, y, z0, x1 / 16, z0 / 16, argb, true, Direction.UP);
        corner(target, x1, y, z1, x1 / 16, z1 / 16, argb, true, Direction.UP);
        corner(target, x0, y, z1, x0 / 16, z1 / 16, argb, true, Direction.UP);
        corner(target, x0, y, z0, x0 / 16, z0 / 16, argb, true, Direction.UP);
    }

    /**
     * Draws one corner of a quad.
     *
     * @param target target from {@link #opaque} or {@link #clear}
     * @param x place from the left
     * @param y height
     * @param z depth
     * @param u column in the texture, 0 to 1
     * @param v row in the texture, 0 to 1
     * @param argb colour the texture is multiplied with
     * @param glowing whether the quad shines by itself
     * @param side side of the block the quad faces
     */
    protected void corner(VertexConsumer target, float x, float y, float z, float u, float v, int argb,
            boolean glowing, Direction side) {
        Direction lit = glowing ? Direction.UP : side;
        target.addVertex(pose.last(), 16 - x, y, z).setColor(argb).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(glowing ? LightTexture.FULL_BRIGHT : light)
                .setNormal(pose.last(), lit.getStepX(), lit.getStepY(), lit.getStepZ());
    }

    /**
     * Draws a box of running melt.
     *
     * @param x0 left end
     * @param y0 lower end
     * @param z0 front end
     * @param x1 right end
     * @param y1 upper end
     * @param z1 back end
     * @param color colours of the melt
     */
    protected void stream(float x0, float y0, float z0, float x1, float y1, float z1, MeltColor color) {
        box(opaque(BLANK), x0, y0, z0, x1, y1, z1, opaque(color.melt()), true, ALL);
        box(clear(STREAM_SHINE), x0, y0, z0, x1, y1, z1, opaque(color.hot()), true, ALL);
    }

    /**
     * Draws the bed of coal under the flames and the flames themselves.
     *
     * @param flames texture of the flames
     * @param lit whether the fire burns
     */
    protected void fire(ResourceLocation flames, boolean lit) {
        if (!lit) {
            box(opaque(COAL), 2.15F, 1.4F, 2.15F, 13.85F, 1.5F, 13.85F, opaque(WHITE), false, Direction.UP);
            return;
        }
        surface(opaque(EMBERS), 2.15F, 2.15F, 13.85F, 13.85F, 1.5F, opaque(WHITE));
        VertexConsumer target = opaque(flames);
        for (float at = 3.4F; at < 13; at += 4.6F) {
            upright(target, 2.3F, at, 13.7F, at);
            upright(target, 13.7F, at, 2.3F, at);
            upright(target, at, 2.3F, at, 13.7F);
            upright(target, at, 13.7F, at, 2.3F);
        }
    }

    /**
     * Draws one side of an upright sheet of flames.
     *
     * @param target target of the corners
     * @param x0 left end as seen from the side it shows
     * @param z0 depth of the left end
     * @param x1 right end
     * @param z1 depth of the right end
     */
    private void upright(VertexConsumer target, float x0, float z0, float x1, float z1) {
        corner(target, x0, 11.5F, z0, 2 / 16F, 6 / 16F, opaque(WHITE), true, Direction.UP);
        corner(target, x0, 1.5F, z0, 2 / 16F, 1, opaque(WHITE), true, Direction.UP);
        corner(target, x1, 1.5F, z1, 14 / 16F, 1, opaque(WHITE), true, Direction.UP);
        corner(target, x1, 11.5F, z1, 14 / 16F, 6 / 16F, opaque(WHITE), true, Direction.UP);
    }

    /**
     * Makes a colour opaque.
     *
     * @param rgb colour as 0xRRGGBB
     * @return the colour as 0xAARRGGBB
     */
    protected static int opaque(int rgb) {
        return 0xFF000000 | rgb;
    }

    /**
     * Draws a soft light that always faces the camera.
     *
     * @param x place from the left
     * @param y height
     * @param z depth
     * @param radius radius of the light
     * @param strength brightness, 0 to 1
     * @param color colour as 0xRRGGBB
     */
    protected void glow(float x, float y, float z, float radius, float strength, int color) {
        VertexConsumer target = buffers.getBuffer(GLOW);
        int argb = opaque(mix(0, color, strength));
        pose.pushPose();
        pose.translate(16 - x, y, z);
        pose.mulPose(Axis.YP.rotationDegrees(facing.toYRot() - 180));
        pose.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
        pose.translate(0, 0, radius * GLOW_LIFT);
        for (int corner = 0; corner < 4; corner++) {
            float u = corner == 1 || corner == 2 ? 1 : 0;
            float v = corner < 2 ? 1 : 0;
            target.addVertex(pose.last(), (2 * u - 1) * radius, (1 - 2 * v) * radius, 0).setColor(argb).setUv(u, v)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT)
                    .setNormal(pose.last(), 0, 1, 0);
        }
        pose.popPose();
    }
}
