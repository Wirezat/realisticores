package de.wirezat.realisticores.client;

import de.wirezat.realisticores.placer.Placers;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.OptionalInt;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.Tags;

/**
 * Sediment that is being washed in a pan.
 *
 * @param grain size of its grains
 * @param color ARGB colour of the sediment
 * @param mineral ARGB colour of the heavy mineral of a placer, empty for other blocks
 * @param elapsed ticks since the wash began
 * @param duration ticks the whole wash takes
 */
record PanWash(Grain grain, int color, OptionalInt mineral, int elapsed, int duration) {
    private static final int PHASES = 8;
    private static final int PHASE_TICKS = 2;
    private static final int STAGES = 5;
    private static final int FIRST_TILTED_COLUMN = 17;
    private static final double DARKEST = 90.0;
    private static final int BRIGHT_GREY = 215;
    private static final Map<String, Integer> MINERALS = Map.ofEntries(
            Map.entry("gold", 0xFFFFFD4B),
            Map.entry("topaz", 0xFFFF9717),
            Map.entry("diamond", 0xFFA8FFFF),
            Map.entry("cassiterite", 0xFF7D4928),
            Map.entry("magnetite", 0xFF2F313D),
            Map.entry("ilmenite", 0xFF45556D),
            Map.entry("heavy_mineral", 0xFF38283D),
            Map.entry("native_platinum", 0xFFC7C9CA),
            Map.entry("osmiridium", 0xFF8FA6C8),
            Map.entry("chromite", 0xFF2C2A31),
            Map.entry("wolframite", 0xFF2A2733),
            Map.entry("pyrope", 0xFFC42A40),
            Map.entry("cinnabar", 0xFFC9241A),
            Map.entry("adamantite", 0xFFBCC1CC),
            Map.entry("truesilver", 0xFFA2AED0),
            Map.entry("quadrillum", 0xFF246C72),
            Map.entry("starrite", 0xFFD450C4));

    /** Size of the grains of a sediment, from sand over gravel to soil. */
    enum Grain { FINE, COARSE, CLUMP }

    /**
     * Gives the sediment a block consists of.
     *
     * @param state the washed block
     * @return the host of a placer block, otherwise the block itself
     */
    static BlockState sediment(BlockState state) {
        return Placers.host(state.getBlock()).map(Block::defaultBlockState).orElse(state);
    }

    /**
     * Gives the grain size of a block.
     *
     * @param state the washed block
     * @return fine for sand, coarse for gravel, clumps for everything else
     */
    static Grain grain(BlockState state) {
        BlockState sediment = sediment(state);
        if (sediment.is(Tags.Blocks.SANDS)) {
            return Grain.FINE;
        }
        return sediment.is(Tags.Blocks.GRAVELS) ? Grain.COARSE : Grain.CLUMP;
    }

    /**
     * Gives the colour of the heavy mineral in a block.
     *
     * @param state the washed block
     * @return ARGB colour, empty if the block is no placer
     */
    static OptionalInt mineral(BlockState state) {
        return Placers.mineral(state.getBlock()).map(MINERALS::get).map(OptionalInt::of).orElse(OptionalInt.empty());
    }

    /**
     * Turns the colour of a block into the colour of its grey sediment sprites, brighter for dark blocks.
     *
     * @param red red of the block, 0 to 255
     * @param green green of the block, 0 to 255
     * @param blue blue of the block, 0 to 255
     * @return ARGB colour
     */
    static int tint(int red, int green, int blue) {
        double lift = Math.max(1.0, DARKEST / Math.max(1, Math.max(red, Math.max(green, blue))));
        return 0xFF000000 | channel(red, lift) << 16 | channel(green, lift) << 8 | channel(blue, lift);
    }

    /**
     * Brightens one colour channel.
     *
     * @param value the channel, 0 to 255
     * @param lift factor for dark blocks, at least 1
     * @return the channel, 0 to 255
     */
    private static int channel(int value, double lift) {
        return Math.min(255, (int) (value * lift) * 255 / BRIGHT_GREY);
    }

    /**
     * Gives how far the pan has circled.
     *
     * @param elapsed ticks since the wash began
     * @param partialTick progress into the next tick, 0 to 1
     * @return angle in radians, one full circle every 16 ticks
     */
    static double angle(int elapsed, float partialTick) {
        return (elapsed + partialTick) * 2 * Math.PI / (PHASES * PHASE_TICKS);
    }

    /**
     * Draws the circling water and sediment.
     *
     * @param water water in millibuckets
     * @return water, swirl, sediment and mineral grains from bottom to top, nothing for an empty pan
     */
    PanFrame frame(int water) {
        int level = PanFrame.level(water);
        if (level == 0) {
            return PanFrame.still(water);
        }
        int phase = elapsed / PHASE_TICKS % PHASES;
        int stage = Math.min(STAGES - 1, elapsed * STAGES / duration);
        List<PanLayer> layers = new ArrayList<>();
        layers.add(PanLayer.of("pan/water/" + level + "_2_" + (FIRST_TILTED_COLUMN + phase * 2)));
        layers.add(PanLayer.of("pan/swirl_calm/" + level + "_" + phase));
        String size = grain.name().toLowerCase(Locale.ROOT);
        layers.add(PanLayer.of("pan/sediment/" + size + "_" + stage + "_" + phase).tinted(color));
        mineral.ifPresent(tint -> layers.add(PanLayer.of("pan/specks/" + stage + "_" + phase).tinted(tint)));
        return new PanFrame(layers);
    }
}
