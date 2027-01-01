package de.wirezat.realisticores.client.machine;

import de.wirezat.realisticores.client.machine.StarPose.Eyes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;

/**
 * Turns a pose of the captive nether star into coloured pixels. The star is cut from its item texture into a core and
 * four spikes with an inner and an outer segment: piece 0 is the core, 1 to 4 and 5 to 8 are the segments.
 */
final class StarBody {
    private static final ResourceLocation TEXTURE = ResourceLocation.withDefaultNamespace("item/nether_star");
    private static final int SIZE = 16;
    private static final int MIDDLE = 8;
    private static final float CENTER = 8.5F;
    private static final int[] LAYERS = {5, 6, 7, 8, 1, 2, 3, 4, 0};
    private static final int[][] SPIKES = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};
    private static final int NONE = -1;
    private static final int EDGE = 0x0B1626;
    private static final int WHITE = 0xFFFFFF;
    private static final int DARK_DROP = 0x2F6FC4;

    private StarBody() {
    }

    /** Parts of the star in the order they cover each other. */
    enum Layer {
        EDGE, BODY, EYES
    }

    /** Takes the pixels of the star. */
    interface Target {
        /**
         * Draws a pixel.
         *
         * @param piece number of the piece it belongs to, 0 for the core
         * @param x distances of its corners from the middle of the star to the right in pixels of the texture, in the
         *     order top left, bottom left, bottom right, top right
         * @param y distances downwards
         * @param argb colour as 0xAARRGGBB
         * @param layer what it is part of
         */
        void quad(int piece, float[] x, float[] y, int argb, Layer layer);
    }

    /**
     * Draws the star, its dark edge only in front of the burning fire.
     *
     * @param pose how it looks
     * @param target takes the pixels
     */
    static void draw(StarPose pose, Target target) {
        int[][] colors = colors(pose);
        if (pose.lit > 0.3F) {
            for (int piece : LAYERS) {
                for (int i = 0; i < SIZE * SIZE; i++) {
                    if (near(colors, piece, i % SIZE, i / SIZE)) {
                        pixel(pose, target, piece, i % SIZE, i / SIZE, EDGE, Layer.EDGE);
                    }
                }
            }
        }
        for (int piece : LAYERS) {
            for (int i = 0; i < SIZE * SIZE; i++) {
                if (shows(colors, piece, i % SIZE, i / SIZE)) {
                    pixel(pose, target, piece, i % SIZE, i / SIZE, colors[i % SIZE][i / SIZE], Layer.BODY);
                }
            }
        }
        eyes(pose, target);
    }

    /**
     * Gives how much the star darkens the fire behind it.
     *
     * @param distance distance from its middle in pixels of the texture
     * @return 1 near the star to 0 far away
     */
    static float shadow(double distance) {
        return (float) (1 - StarMotion.ease(Mth.clamp((distance - 6) / 7, 0, 1)));
    }

    /**
     * Gives the colour of a splash, which is dark in front of the burning fire.
     *
     * @param pose how the star looks
     * @param color colour of the drop as 0xRRGGBB
     * @return colour to draw as 0xRRGGBB
     */
    static int drop(StarPose pose, int color) {
        return pose.lit > 0.3F && color != WHITE ? DARK_DROP : color;
    }

    /**
     * Reads the texture and tints it with heat, anger, weariness and soot.
     *
     * @param pose how the star looks
     * @return colour by column and row as 0xRRGGBB, {@link #NONE} for empty pixels
     */
    private static int[][] colors(StarPose pose) {
        TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(TEXTURE);
        int width = sprite.contents().width();
        int height = sprite.contents().height();
        int[][] colors = new int[SIZE][SIZE];
        for (int x = 0; x < SIZE; x++) {
            for (int y = 0; y < SIZE; y++) {
                int pixel = sprite.getPixelRGBA(0, (2 * x + 1) * width / (2 * SIZE), (2 * y + 1) * height / (2 * SIZE));
                colors[x][y] = FastColor.ABGR32.alpha(pixel) < 128 ? NONE : tone(pose, x, y,
                        FastColor.ABGR32.red(pixel) << 16 | FastColor.ABGR32.green(pixel) << 8
                                | FastColor.ABGR32.blue(pixel));
            }
        }
        return colors;
    }

    /**
     * Tints a pixel.
     *
     * @param pose how the star looks
     * @param x column in the texture
     * @param y row in the texture
     * @param color colour in the texture as 0xRRGGBB
     * @return tinted colour as 0xRRGGBB
     */
    private static int tone(StarPose pose, int x, int y, int color) {
        int across = Math.abs(x - MIDDLE);
        int down = Math.abs(y - MIDDLE);
        int near = Math.min(across, down);
        if (pose.xray > 0) {
            return near == 0 || near == 1 && Math.max(across, down) % 3 == 0 ? 0xFFF6D8 : 0x1D1420;
        }
        int tone = across + down == 0 ? 0xFDFFA8 : color;
        tone = MachineRenderer.mix(tone, (x + y) % 2 == 1 ? 0xFFD23A : 0xFFF0A0, pose.hot * 0.6F);
        tone = MachineRenderer.mix(tone, 0xE2492C, pose.red * 0.7F);
        tone = MachineRenderer.mix(tone, 0x4D6470, pose.dim * 0.6F);
        return MachineRenderer.mix(tone, (x + y) % 3 > 0 ? 0x3B3337 : 0x51464A, pose.soot * 0.85F);
    }

    /**
     * Tells whether a pixel is part of a piece. Inner segments reach below the core.
     *
     * @param colors colours of the texture
     * @param piece number of the piece
     * @param x column in the texture
     * @param y row in the texture
     * @return true if the piece shows it
     */
    private static boolean shows(int[][] colors, int piece, int x, int y) {
        if (x < 0 || y < 0 || x >= SIZE || y >= SIZE || colors[x][y] == NONE) {
            return false;
        }
        int across = x - MIDDLE;
        int down = y - MIDDLE;
        boolean level = Math.abs(across) > Math.abs(down);
        int far = Math.max(Math.abs(across), Math.abs(down));
        int spike = level ? across > 0 ? 1 : 3 : down < 0 ? 0 : 2;
        int owner = far <= 2 ? 0 : far <= 4 ? 1 + spike : 5 + spike;
        return owner == piece || far == 2 && piece == 1 + spike && Math.min(Math.abs(across), Math.abs(down)) < 2;
    }

    /**
     * Tells whether a pixel is part of a piece or touches it.
     *
     * @param colors colours of the texture
     * @param piece number of the piece
     * @param x column in the texture
     * @param y row in the texture
     * @return true if the dark edge of the piece covers it
     */
    private static boolean near(int[][] colors, int piece, int x, int y) {
        return shows(colors, piece, x, y) || shows(colors, piece, x + 1, y) || shows(colors, piece, x - 1, y)
                || shows(colors, piece, x, y + 1) || shows(colors, piece, x, y - 1);
    }

    /**
     * Draws a pixel of a piece where the joints have moved it.
     *
     * @param pose how the star looks
     * @param target takes the pixel
     * @param piece number of the piece
     * @param column column in the texture
     * @param row row in the texture
     * @param color colour as 0xRRGGBB
     * @param layer what it is part of
     */
    private static void pixel(StarPose pose, Target target, int piece, int column, int row, int color, Layer layer) {
        float[] x = new float[4];
        float[] y = new float[4];
        for (int corner = 0; corner < 4; corner++) {
            float[] place = place(pose, piece, column + corner / 2, row + (corner == 1 || corner == 2 ? 1 : 0));
            x[corner] = place[0];
            y[corner] = place[1];
        }
        target.quad(piece, x, y, 0xFF000000 | color, layer);
    }

    /**
     * Gives where the joints have moved a corner of a pixel.
     *
     * @param pose how the star looks
     * @param piece number of the piece
     * @param column column of the corner in the texture
     * @param row row of the corner in the texture
     * @return distance from the middle of the resting star to the right and downwards
     */
    private static float[] place(StarPose pose, int piece, int column, int row) {
        float[] point = {column - CENTER, row - CENTER};
        if (piece > 0) {
            int spike = (piece - 1) % 4;
            int[] way = SPIKES[spike];
            float reach = pose.reach[spike];
            float more = (point[0] * way[0] + point[1] * way[1] - 2) * (reach - 1);
            point[0] += way[0] * more;
            point[1] += way[1] * more;
            if (piece > 4) {
                turn(point, way, 2 + 2 * reach, pose.bend[spike][1]);
            }
            turn(point, way, 2, pose.bend[spike][0]);
        }
        turn(point, SPIKES[0], 0, pose.rot);
        point[0] += pose.x + pose.jx;
        point[1] += pose.y + pose.jy;
        return point;
    }

    /**
     * Turns a point around a joint.
     *
     * @param point distance from the middle to the right and downwards, which changes
     * @param way direction of the spike
     * @param distance distance of the joint from the middle
     * @param degrees angle clockwise
     */
    private static void turn(float[] point, int[] way, float distance, float degrees) {
        float sin = Mth.sin(degrees * Mth.DEG_TO_RAD);
        float cos = Mth.cos(degrees * Mth.DEG_TO_RAD);
        float x = point[0] - way[0] * distance;
        float y = point[1] - way[1] * distance;
        point[0] = way[0] * distance + x * cos - y * sin;
        point[1] = way[1] * distance + x * sin + y * cos;
    }

    /**
     * Draws the eyes, each one pixel wide and two high. They stay upright.
     *
     * @param pose how the star looks
     * @param target takes the pixels
     */
    private static void eyes(StarPose pose, Target target) {
        int color = pose.soot > 0.5F || pose.xray > 0 ? 0xFFE9B0 : 0x26123A;
        boolean shut = pose.eyes == Eyes.SHUT;
        for (int side = -1; side <= 1; side += 2) {
            float x = side - 0.5F + pose.look[0] + pose.x + pose.jx;
            float y = -1.5F + pose.look[1] + pose.y + pose.jy;
            if (pose.eyes == Eyes.OPEN || pose.eyes == Eyes.HIGH) {
                eye(target, x, y, color);
            }
            if (pose.eyes != Eyes.HIGH) {
                eye(target, x, y + 1, shut ? MachineRenderer.mix(color, 0x8B8F92, 0.45F) : color);
            }
        }
    }

    /**
     * Draws half an eye.
     *
     * @param target takes the pixel
     * @param x distance of its left end from the middle of the star
     * @param y distance of its upper end downwards
     * @param color colour as 0xRRGGBB
     */
    private static void eye(Target target, float x, float y, int color) {
        target.quad(0, new float[] {x, x, x + 1, x + 1}, new float[] {y, y + 1, y + 1, y}, 0xFF000000 | color,
                Layer.EYES);
    }
}
