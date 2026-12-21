package de.wirezat.realisticores.placer;

import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.indicator.IndicatorSource;
import de.wirezat.realisticores.ore.Deposit;
import de.wirezat.realisticores.ore.DepositType;
import de.wirezat.realisticores.ore.Deposits;
import de.wirezat.realisticores.ore.Indicator;
import de.wirezat.realisticores.worldgen.ChunkColumns;
import de.wirezat.realisticores.worldgen.LevelTerrainProbe;
import de.wirezat.realisticores.worldgen.TerrainProbe;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Turns gravel and sand into placers where an indicator trail meets water or a slope break. */
public class PlacerFeature extends Feature<NoneFeatureConfiguration> {
    private static final Map<String, List<Indicator>> PLACERS = new ConcurrentHashMap<>();

    /** Creates the feature. */
    public PlacerFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        PlacerParams params = OreConfig.placer();
        if (level.getLevel().dimension() != Level.OVERWORLD || !params.enabled()) {
            return false;
        }
        Optional<TerrainProbe> probe = LevelTerrainProbe.of(level.getLevel());
        List<PlacerTrails.Kind> kinds = probe.isEmpty() ? List.of() : kinds(level, probe.get());
        if (kinds.isEmpty()) {
            return false;
        }
        long seed = level.getSeed();
        ChunkPos chunk = new ChunkPos(context.origin());
        List<PlacerTrail> trails = PlacerTrails.SHARED.touching(seed, kinds, chunk);
        if (trails.isEmpty()) {
            return false;
        }
        int centreX = chunk.getMiddleBlockX();
        int centreZ = chunk.getMiddleBlockZ();
        List<PlacerSite.Chance> chances = chances(trails, OreConfig.resolved()::indicatorsOff, centreX, centreZ,
                params);
        if (chances.isEmpty()) {
            return false;
        }
        double[] downstream = strongest(trails, chances, centreX, centreZ).downstream(centreX, centreZ);
        int stepX = (int) Math.round(downstream[0] * params.slopeDistance());
        int stepZ = (int) Math.round(downstream[1] * params.slopeDistance());
        return ChunkColumns.forEach(chunk, (localX, localZ, x, z) ->
                column(level, x, z, stepX, stepZ, chances, params, seed));
    }

    /**
     * Lists the active deposit kinds whose trails carry at least one placer mineral.
     *
     * @param level the level being generated
     * @param probe reader for the original terrain
     * @return the kinds with a blocking trail lookup
     */
    private static List<PlacerTrails.Kind> kinds(WorldGenLevel level, TerrainProbe probe) {
        OreConfig.Resolved config = OreConfig.resolved();
        List<PlacerTrails.Kind> kinds = new ArrayList<>();
        for (DepositType type : Deposits.ALL) {
            Optional<IndicatorSource> source = type.indicators();
            if (source.isEmpty() || !config.active(type.id()) || placers(type.id()).isEmpty()) {
                continue;
            }
            IndicatorSource indicators = source.get();
            long seed = level.getSeed();
            int seaLevel = level.getSeaLevel();
            kinds.add(new PlacerTrails.Kind(type.id(), indicators.plume(), (minX, minZ, maxX, maxZ) ->
                    indicators.reaching(seed, probe, seaLevel, minX, minZ, maxX, maxZ)));
        }
        return kinds;
    }

    /**
     * Gives the indicators of a deposit that form placers, worked out once per deposit.
     *
     * @param deposit deposit id
     * @return indicators with placer data and placer blocks
     */
    private static List<Indicator> placers(String deposit) {
        return PLACERS.computeIfAbsent(deposit, id -> {
            Deposit data = OreConfig.registry().deposits().get(id);
            return data == null ? List.of() : data.indicators().stream()
                    .filter(i -> i.placer().isPresent() && Placers.forms(i.id())).toList();
        });
    }

    /**
     * Rates every placer mineral at the chunk centre, keeping the best trail per mineral.
     *
     * @param trails trails touching the chunk
     * @param off indicator ids whose placer ore is switched off, by deposit id
     * @param x centre X
     * @param z centre Z
     * @param params placer settings
     * @return chances above zero
     */
    static List<PlacerSite.Chance> chances(List<PlacerTrail> trails, Function<String, Set<String>> off, int x, int z,
            PlacerParams params) {
        Map<String, PlacerSite.Chance> best = new HashMap<>();
        for (PlacerTrail trail : trails) {
            Set<String> offHere = off.apply(trail.deposit());
            for (Indicator indicator : placers(trail.deposit())) {
                boolean oreOn = !offHere.contains(indicator.id());
                PlacerSite.Chance chance = PlacerSite.Chance.of(indicator.id(), trail.density(indicator.id(), x, z),
                        indicator.placer().orElseThrow().share(), oreOn, trail.params().maxSeaDepth(), params);
                if (chance.value() > 0.0) {
                    best.merge(indicator.id(), chance, (a, b) -> a.value() >= b.value() ? a : b);
                }
            }
        }
        return List.copyOf(best.values());
    }

    /**
     * Finds the trail that gives the highest chance at the chunk centre, to take its flow direction.
     *
     * @param trails trails touching the chunk
     * @param chances chances at the centre
     * @param x centre X
     * @param z centre Z
     * @return the trail with the densest placer mineral
     */
    private static PlacerTrail strongest(List<PlacerTrail> trails, List<PlacerSite.Chance> chances, int x, int z) {
        PlacerTrail best = trails.get(0);
        double value = -1.0;
        for (PlacerTrail trail : trails) {
            for (PlacerSite.Chance chance : chances) {
                double density = trail.density(chance.indicator(), x, z);
                if (density > value) {
                    value = density;
                    best = trail;
                }
            }
        }
        return best;
    }

    /**
     * Reads one column and turns its top host blocks into a placer if it is a trap.
     *
     * @param level the level being generated
     * @param x world X
     * @param z world Z
     * @param stepX blocks downstream along X over the slope distance
     * @param stepZ blocks downstream along Z over the slope distance
     * @param chances chances of the minerals
     * @param params placer settings
     * @param seed world seed
     * @return true if a placer was set
     */
    private static boolean column(WorldGenLevel level, int x, int z, int stepX, int stepZ,
            List<PlacerSite.Chance> chances, PlacerParams params, long seed) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int ground = ground(level, pos, x, z);
        Block host = level.getBlockState(pos).getBlock();
        if (host != Blocks.GRAVEL && host != Blocks.SAND) {
            return false;
        }
        int water = 0;
        while (level.getFluidState(pos.set(x, ground + water + 1, z)).is(FluidTags.WATER)) {
            water++;
        }
        int up = water > 0 ? ground : ground(level, new BlockPos.MutableBlockPos(), x - stepX, z - stepZ);
        int down = water > 0 ? ground : ground(level, new BlockPos.MutableBlockPos(), x + stepX, z + stepZ);
        Optional<String> mineral = PlacerSite.pick(new PlacerSite.Column(host, water, ground, up, down), chances,
                params, seed, x, z);
        if (mineral.isEmpty()) {
            return false;
        }
        BlockState placer = Placers.of(mineral.get(), host).orElseThrow().defaultBlockState();
        pos.set(x, ground, z);
        int depth = PlacerSite.depth(seed, x, z, params);
        for (int y = ground; y > ground - depth && level.getBlockState(pos.setY(y)).is(host); y--) {
            level.setBlock(pos, placer, Block.UPDATE_CLIENTS);
        }
        return true;
    }

    /**
     * Finds the ground of a column below trees, ice and water, which the heightmap counts as surface.
     *
     * @param level the level being generated
     * @param pos scratch position, left on the ground block
     * @param x world X
     * @param z world Z
     * @return Y of the top ground block
     */
    private static int ground(WorldGenLevel level, BlockPos.MutableBlockPos pos, int x, int z) {
        int y = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) - 1;
        while (y > level.getMinBuildHeight() && !PlacerSite.isGround(level.getBlockState(pos.set(x, y, z)))) {
            y--;
        }
        pos.set(x, y, z);
        return y;
    }
}
