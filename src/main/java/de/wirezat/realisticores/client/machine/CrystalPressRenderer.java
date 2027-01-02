package de.wirezat.realisticores.client.machine;

import com.mojang.blaze3d.vertex.VertexConsumer;
import de.wirezat.realisticores.machine.MachineRun;
import de.wirezat.realisticores.machine.MeltColor;
import de.wirezat.realisticores.machine.PressPhase;
import de.wirezat.realisticores.press.CrystalPressBlockEntity;
import java.util.stream.IntStream;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Draws the crystal press at work: four pistons follow a block of graphite that shrinks and turns into diamond. */
public class CrystalPressRenderer extends MachineRenderer<CrystalPressBlockEntity> {
    private static final int STAGES = 8;
    private static final int HEAP = 3;
    private static final ResourceLocation STEEL = part("steel");
    private static final ResourceLocation ROD = part("rod");
    private static final ResourceLocation GOLD = part("gold");
    private static final ResourceLocation GEM = part("gem");
    private static final ResourceLocation CONVEYOR = part("conveyor");
    private static final ResourceLocation[] CORE = stages("core_");
    private static final ResourceLocation[] SEEDED = stages("core_seeded_");
    private static final Direction[] CORE_SIDES = {Direction.UP, Direction.NORTH, Direction.WEST, Direction.EAST};
    private static final float[][] GEMS = {{-0.85F, 0}, {0.85F, 0}, {0, 1.45F}};
    private static final float[] SLITS = {4, 5.5F, 6.5F, 7.5F, 8.5F, 9.5F, 10.5F, 12};
    private static final int GEM_LIGHT = 0xA8F0E8;
    private static final float LEFT = 2.1F;
    private static final float RIGHT = 13.9F;
    private static final float DEPTH = 5.6F;
    private static final float WALL = 6.6F;
    private static final int DARK = 0x1D1B20;
    private static final float LIFT = 0.02F;

    private MeltColor color;
    private float heat;

    @Override
    protected float time(MachineRun run, float progress) {
        return run.total() == 0 ? 0 : PressPhase.of(progress, run.total());
    }

    @Override
    protected void draw(MachineRun run, float time, boolean lit) {
        color = MeltColor.of(run.tint());
        heat = run.state() == MachineRun.State.RUNNING ? part(time, 0.13F, 0.36F) - part(time, 0.83F, 0.93F) : 0;
        float done = Mth.clamp((time - 0.13F) / 0.67F, 0, 1);
        float half = 3.4F - 1.9F * done;
        float sunk = part(time, 0.88F, 0.93F) + 1 - part(time, 0.06F, 0.1F);
        float reach = half + 1.9F * (1 - part(time, 0.08F, 0.13F)) + 3.5F * part(time, 0.83F, 0.89F);
        float face = Math.max(2.6F, 8 - half - 3.6F * sunk);
        piston(Direction.EAST, reach, 1.9F);
        piston(Direction.WEST, reach, 1.9F);
        piston(Direction.UP, reach, 1.9F);
        piston(Direction.DOWN, 8 - face, 1.2F);
        if (run.state() == MachineRun.State.IDLE) {
            return;
        }
        if (run.state() == MachineRun.State.RUNNING && (time < 0.06F || time > 0.93F)) {
            belt(6.9F, 8.8F);
            belt(2.4F, 4.3F);
        }
        float middle = 8 - 9.4F * (1 - Mth.clamp(time / 0.055F, 0, 1))
                + 8.5F * Mth.clamp((time - 0.93F) / 0.055F, 0, 1);
        float grown = Mth.clamp((done - 0.15F) / 0.8F, 0, 1);
        float rest = Math.max(2.9F, face);
        if (run.crystals() >= HEAP && done > 0.93F) {
            heap(middle, rest);
        } else {
            core(run, middle, rest, half, grown, 1 - part(time, 0.16F, 0.36F));
        }
        if (heat > 0) {
            glow(8, 8, DEPTH, 6, 0.4F * heat, grown > 0.6F ? GEM_LIGHT : warm());
            shine();
        }
    }

    /**
     * Gives the textures of the growing diamond.
     *
     * @param name start of the file names
     * @return places of the textures from graphite to diamond
     */
    private static ResourceLocation[] stages(String name) {
        return IntStream.range(0, STAGES).mapToObj(stage -> part(name + stage)).toArray(ResourceLocation[]::new);
    }

    /**
     * Gives the colour of hot graphite.
     *
     * @return colour as 0xRRGGBB
     */
    private int warm() {
        return mix(color.melt(), color.hot(), 0.35F);
    }

    /**
     * Gives a see-through colour for the glow on a part.
     *
     * @param rgb colour as 0xRRGGBB
     * @param strength opacity, 0 to 1
     * @return colour as 0xAARRGGBB
     */
    private static int veil(int rgb, float strength) {
        return Math.round(255 * strength) << 24 | rgb;
    }

    /**
     * Draws a piston that points at the middle: a rod from the wall, a steel head and a gold face.
     *
     * @param from side of the picture the piston comes from, east is the left
     * @param distance distance of its face from the middle
     * @param width half the width of the head
     */
    private void piston(Direction from, float distance, float width) {
        int dark = mix(0, color.melt(), 0.76F);
        segment(ROD, from, distance + 1.4F, WALL, 0.9F, veil(dark, heat * 0.1F));
        segment(STEEL, from, distance + 0.4F, distance + 1.4F, width, veil(dark, heat * 0.35F));
        segment(GOLD, from, distance, distance + 0.4F, Math.min(width, 1.5F), veil(color.melt(), heat * 0.8F));
    }

    /**
     * Draws one part of a piston.
     *
     * @param texture texture of the part
     * @param from side of the picture the piston comes from
     * @param near end towards the middle, measured from it
     * @param far end towards the wall
     * @param width half the width
     * @param tint colour of the glow on it as 0xAARRGGBB
     */
    private void segment(ResourceLocation texture, Direction from, float near, float far, float width, int tint) {
        float end = Math.min(far, 7.9F);
        if (end - near < 0.1F) {
            return;
        }
        boolean upright = from.getAxis() == Direction.Axis.Y;
        boolean negative = from == Direction.EAST || from == Direction.DOWN;
        float low = negative ? 8 - end : 8 + near;
        float high = negative ? 8 - near : 8 + end;
        float x0 = upright ? 8 - width : low;
        float x1 = upright ? 8 + width : high;
        float y0 = upright ? low : 8 - width;
        float y1 = upright ? high : 8 + width;
        box(opaque(texture), x0, y0, DEPTH - width, x1, y1, DEPTH + width, opaque(WHITE), false, ALL);
        if (heat > 0) {
            box(clear(BLANK), x0, y0, DEPTH - width, x1, y1, DEPTH + width, tint, true, ALL);
        }
    }

    /**
     * Draws the moving surface of a rail of the conveyor.
     *
     * @param z0 front end
     * @param z1 back end
     */
    private void belt(float z0, float z1) {
        VertexConsumer target = opaque(CONVEYOR);
        float start = (3 - Mth.floor(seconds * 12) % 3) / 16F;
        float end = start + 12 / 16F;
        float top = 2.91F;
        float front = z0 - 0.01F;
        corner(target, 14, top, front, end, 0, opaque(WHITE), false, Direction.UP);
        corner(target, 14, top, z1, end, 2 / 16F, opaque(WHITE), false, Direction.UP);
        corner(target, 2, top, z1, start, 2 / 16F, opaque(WHITE), false, Direction.UP);
        corner(target, 2, top, front, start, 0, opaque(WHITE), false, Direction.UP);
        corner(target, 2, top, front, start, 0, opaque(WHITE), false, Direction.NORTH);
        corner(target, 2, 2.2F, front, start, 1 / 16F, opaque(WHITE), false, Direction.NORTH);
        corner(target, 14, 2.2F, front, end, 1 / 16F, opaque(WHITE), false, Direction.NORTH);
        corner(target, 14, top, front, end, 0, opaque(WHITE), false, Direction.NORTH);
    }

    /**
     * Draws the block of real items with the diamond growing in it, as far as it is inside the press.
     *
     * @param run what the press does
     * @param middle middle of the block from the left
     * @param rest height it rests on
     * @param half half its size
     * @param grown share that is diamond, 0 to 1
     * @param catalyst share of the catalyst that has not melted, 0 to 1
     */
    private void core(MachineRun run, float middle, float rest, float half, float grown, float catalyst) {
        boolean seeded = run.seed() != Items.AIR;
        int stage = Math.min(STAGES - 1, Mth.floor(grown * STAGES));
        if (stage < STAGES - 1) {
            cube(opaque(BLANK), middle, rest + LIFT, DEPTH, half - LIFT, opaque(DARK), false);
            VertexConsumer material = opaque(icon(run.primary()));
            for (int part = 0; part < 8; part++) {
                cube(material, middle + (part % 2 - 0.5F) * half, rest + part / 2 % 2 * half,
                        DEPTH + (part / 4 - 0.5F) * half, half / 2, opaque(WHITE), false);
            }
        }
        cube(opaque((seeded ? SEEDED : CORE)[stage]), middle, rest - LIFT, DEPTH, half + LIFT, opaque(WHITE), false);
        if (seeded && grown < 0.92F) {
            front(run.seed(), middle, rest + half, DEPTH - half - 2 * LIFT, half / 2);
        }
        if (catalyst > 0) {
            front(run.tint(), middle, rest + half, DEPTH - half - (seeded ? 3 : 0.5F) * LIFT, half / 2 * catalyst);
        }
        if (heat > 0) {
            cube(clear(BLANK), middle, rest - 4 * LIFT, DEPTH, half + 4 * LIFT, veil(warm(), heat * 0.22F), true);
        }
    }

    /**
     * Gives the picture of an item.
     *
     * @param item the item
     * @return its place in the block atlas
     */
    private static ResourceLocation icon(Item item) {
        return WarmItem.model(new ItemStack(item)).getParticleIcon().contents().name();
    }

    /**
     * Draws a cube cut off at the walls, each side showing the whole texture, unless it is outside the press.
     *
     * @param target target of the corners
     * @param middle middle of the cube from the left
     * @param rest height of its lower side
     * @param depth depth of its middle
     * @param half half its size
     * @param argb colour the texture is multiplied with
     * @param glowing whether it shines by itself
     */
    private void cube(VertexConsumer target, float middle, float rest, float depth, float half, int argb,
            boolean glowing) {
        float from = Math.max(LEFT, middle - half);
        float to = Math.min(RIGHT, middle + half);
        if (to - from < 0.1F) {
            return;
        }
        float u0 = (from - middle + half) / (2 * half);
        float u1 = (to - middle + half) / (2 * half);
        float top = rest + 2 * half;
        float front = depth - half;
        float back = depth + half;
        for (Direction side : CORE_SIDES) {
            for (int i = 0; i < 4; i++) {
                boolean second = i == 1 || i == 2;
                boolean late = i > 1;
                switch (side) {
                    case UP -> corner(target, late ? from : to, top, second ? back : front, late ? u0 : u1,
                            second ? 0 : 1, argb, glowing, side);
                    case NORTH -> corner(target, late ? to : from, second ? rest : top, front, late ? u1 : u0,
                            second ? 1 : 0, argb, glowing, side);
                    case WEST -> corner(target, to, second ? rest : top, late ? back : front, late ? 1 : 0,
                            second ? 1 : 0, argb, glowing, side);
                    default -> corner(target, from, second ? rest : top, late ? front : back, late ? 0 : 1,
                            second ? 1 : 0, argb, glowing, side);
                }
            }
        }
    }

    /**
     * Draws an item flat on the front of the block, cut off at the left wall.
     *
     * @param item the item
     * @param x middle from the left
     * @param y middle height
     * @param z depth
     * @param size half the edge length
     */
    private void front(Item item, float x, float y, float z, float size) {
        float from = Math.max(LEFT, x - size);
        if (x + size <= from) {
            return;
        }
        float start = (from - x + size) / (2 * size);
        VertexConsumer target = opaque(icon(item));
        for (int i = 0; i < 4; i++) {
            boolean lower = i == 1 || i == 2;
            corner(target, i > 1 ? x + size : from, lower ? y - size : y + size, z, i > 1 ? 1 : start,
                    lower ? 1 : 0, opaque(WHITE), false, Direction.NORTH);
        }
    }

    /**
     * Draws the heap of small diamonds a larger run leaves on the conveyor.
     *
     * @param middle middle of the heap from the left
     * @param rest height it rests on
     */
    private void heap(float middle, float rest) {
        for (float[] gem : GEMS) {
            float from = Math.max(LEFT, middle + gem[0] - 0.72F);
            float to = Math.min(RIGHT, middle + gem[0] + 0.72F);
            if (to - from > 0.1F) {
                float bottom = rest + gem[1];
                box(opaque(GEM), from, bottom, 4.9F, to, bottom + 1.4F, 6.3F, opaque(WHITE), false, ALL);
                if (heat > 0) {
                    box(clear(BLANK), from, bottom, 4.9F, to, bottom + 1.4F, 6.3F, veil(warm(), heat * 0.22F), true,
                            ALL);
                }
            }
        }
    }

    /** Draws the light that falls through the slits between the bars and widens in front of the press. */
    private void shine() {
        VertexConsumer target = rays();
        int near = veil(color.melt(), heat * (0.85F + 0.15F * Mth.sin(seconds * 2.5F)) * 0.1F);
        for (int slit = 0; slit < SLITS.length; slit += 2) {
            float left = SLITS[slit];
            float right = SLITS[slit + 1];
            float high = slit % 6 == 0 ? 2.2F : 3.6F;
            ray(target, left, 8 + high, right, 8 + high, near);
            ray(target, right, 8 + high, right, 8 - high, near);
            ray(target, right, 8 - high, left, 8 - high, near);
            ray(target, left, 8 - high, left, 8 + high, near);
        }
    }

    /**
     * Draws one side of a ray, seen from inside and outside.
     *
     * @param target target of the corners
     * @param x0 start of its edge at the window
     * @param y0 height of the start
     * @param x1 end of the edge
     * @param y1 height of the end
     * @param argb colour at the window, the far end is invisible
     */
    private void ray(VertexConsumer target, float x0, float y0, float x1, float y1, int argb) {
        int gone = argb & WHITE;
        for (int turn = 0; turn < 2; turn++) {
            float a = turn == 0 ? x0 : x1;
            float b = turn == 0 ? y0 : y1;
            float c = turn == 0 ? x1 : x0;
            float d = turn == 0 ? y1 : y0;
            point(target, a, b, false, argb);
            point(target, c, d, false, argb);
            point(target, a, b, true, gone);
            point(target, a, b, true, gone);
            point(target, c, d, false, argb);
            point(target, c, d, true, gone);
        }
    }

    /**
     * Draws a corner of a ray.
     *
     * @param target target of the corner
     * @param x place at the window from the left
     * @param y height at the window
     * @param far whether the corner is the far end of the ray
     * @param argb colour of the corner
     */
    private void point(VertexConsumer target, float x, float y, boolean far, int argb) {
        target.addVertex(pose.last(), 16 - (far ? 8 + (x - 8) * 1.6F : x),
                far ? Math.max(0.1F, 8 + (y - 8) * 1.6F - 3) : y, far ? -9 : 0).setColor(argb);
    }
}
