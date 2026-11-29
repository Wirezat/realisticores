package de.wirezat.realisticores.ironformation;

import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.ore.ActiveMineral;
import de.wirezat.realisticores.ore.BlockIds;
import de.wirezat.realisticores.ore.MineralRoll;
import de.wirezat.realisticores.worldgen.ChunkColumns;
import de.wirezat.realisticores.worldgen.NoiseRank;
import de.wirezat.realisticores.worldgen.SplitMix64;
import de.wirezat.realisticores.worldgen.TerrainProbe;
import de.wirezat.realisticores.worldgen.ValueNoise;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;

/** Writes the layers of the iron formations into a chunk, the ore bands in them and the red soil over the cap. */
public final class IronFormationCarver {
    private static final Set<String> BANDED = Set.of("hematite", "magnetite", "pyrolusite", "braunite");
    private static final double BAND_ALONG = 24.0;
    private static final double BAND_ACROSS = 2.0;
    private static final long SOIL_SALT = 0x5245444541525448L;
    private static final double[] QUANTILES = quantiles();

    private final IronFormationParams params;
    private final FormationGenerator generator;
    private final Map<Zone, List<OreBlock>> ores;

    private record OreBlock(ActiveMineral mineral, BlockState block, boolean banded) {
    }

    /**
     * Creates the carver.
     *
     * @param params formation settings
     * @param generator source of the formations
     * @param minerals minerals of the deposit, each with its ore or replacement block
     */
    public IronFormationCarver(IronFormationParams params, FormationGenerator generator,
            List<ActiveMineral> minerals) {
        this.params = params;
        this.generator = generator;
        this.ores = oreBlocks(minerals);
    }

    /**
     * Writes every formation that reaches a chunk.
     *
     * @param chunk the chunk after its surface is built
     * @param seed world seed
     * @param probe reader for the original terrain
     * @return true if any block changed
     */
    public boolean carve(ChunkAccess chunk, long seed, TerrainProbe probe) {
        ChunkPos chunkPos = chunk.getPos();
        List<Formation> formations = generator.formationsNear(seed, probe, chunkPos.getMinBlockX(),
                chunkPos.getMinBlockZ(), chunkPos.getMaxBlockX(), chunkPos.getMaxBlockZ());
        if (formations.isEmpty()) {
            return false;
        }
        int bottomY = Math.max(chunk.getMinBuildHeight(), params.bottomY());
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        boolean changed = false;
        for (Formation formation : formations) {
            changed |= ChunkColumns.forEach(chunkPos, (localX, localZ, x, z) -> {
                int groundY = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, localX, localZ);
                boolean column = false;
                Zone top = Zone.HOST;
                int topY = bottomY;
                for (int y = bottomY; y <= groundY; y++) {
                    if (!chunk.getBlockState(pos.set(x, y, z)).is(BlockTags.BASE_STONE_OVERWORLD)) {
                        continue;
                    }
                    Zone zone = FormationShape.zoneAt(formation, params, x, y, z, groundY, seed);
                    if (zone != Zone.HOST) {
                        chunk.setBlockState(pos, block(seed, formation, zone, x, y, z), false);
                        column = true;
                        top = zone;
                        topY = y;
                    }
                }
                if (top == Zone.CAP && NoiseRank.rank(seed ^ formation.salt() ^ SOIL_SALT, x, z,
                        params.soilWavelength()) < params.soilShare()) {
                    column |= stainSoil(chunk, pos, x, z, topY, groundY);
                }
                return column;
            });
        }
        return changed;
    }

    /**
     * Picks the block of one position: the first ore of its zone that hits, else the host rock of the zone.
     *
     * @return ore or host block
     */
    private BlockState block(long seed, Formation formation, Zone zone, int x, int y, int z) {
        for (OreBlock ore : ores.get(zone)) {
            String id = ore.mineral().ore();
            double share = ore.mineral().fraction();
            boolean hit = ore.banded() ? inBand(seed ^ formation.salt(), id, share, x, y, z)
                    : MineralRoll.roll(seed, id, x, y, z) < share;
            if (share > 0.0 && hit) {
                return ore.block();
            }
        }
        return host(zone);
    }

    /**
     * Gives the rock a zone is made of.
     *
     * @param zone a zone other than HOST
     * @return quartzite below, jaspilite in the cap, taconite below it, black shale for manganese and on top
     */
    private static BlockState host(Zone zone) {
        return switch (zone) {
            case FOOTWALL -> ModBlocks.QUARTZITE.get().defaultBlockState();
            case CAP -> ModBlocks.JASPILITE.get().defaultBlockState();
            case TACONITE -> ModBlocks.TACONITE.get().defaultBlockState();
            default -> ModBlocks.BLACK_SHALE.get().defaultBlockState();
        };
    }

    /**
     * Stains the soil over a cap outcrop: dirt turns to red earth, grass to red grass.
     *
     * @return true if any block changed
     */
    private boolean stainSoil(ChunkAccess chunk, BlockPos.MutableBlockPos pos, int x, int z, int rockY,
            int groundY) {
        boolean changed = false;
        for (int y = Math.max(rockY + 1, groundY - params.soilDepth() + 1); y <= groundY; y++) {
            BlockState state = chunk.getBlockState(pos.set(x, y, z));
            if (state.is(Blocks.GRASS_BLOCK)) {
                chunk.setBlockState(pos, ModBlocks.RED_GRASS_BLOCK.get().defaultBlockState(), false);
                changed = true;
            } else if (state.is(Blocks.DIRT)) {
                chunk.setBlockState(pos, ModBlocks.RED_EARTH.get().defaultBlockState(), false);
                changed = true;
            }
        }
        return changed;
    }

    /**
     * Tells whether a position lies in an ore band: noise stretched along the layer, ranked so the share holds.
     *
     * @param seed seed of the formation
     * @param ore ore id
     * @param share wanted share of ore blocks
     * @return true inside a band
     */
    private static boolean inBand(long seed, String ore, double share, int x, int y, int z) {
        double noise = ValueNoise.sample3(seed ^ SplitMix64.mix(ore.hashCode()), x / BAND_ALONG, y / BAND_ACROSS,
                z / BAND_ALONG);
        int index = (int) ((1.0 - Math.min(1.0, share)) * (QUANTILES.length - 1));
        return noise > QUANTILES[index];
    }

    /**
     * Sorts the minerals by zone, single-block ores before banded ones.
     *
     * @param minerals minerals of the deposit
     * @return ore blocks per zone
     */
    private static Map<Zone, List<OreBlock>> oreBlocks(List<ActiveMineral> minerals) {
        Map<Zone, List<OreBlock>> byZone = new EnumMap<>(Zone.class);
        for (Zone zone : Zone.values()) {
            List<OreBlock> list = new ArrayList<>();
            for (ActiveMineral mineral : minerals) {
                if (mineral.zones().contains(zone.name())) {
                    BlockIds.state(mineral.blockFor(zone.name())).ifPresent(state ->
                            list.add(new OreBlock(mineral, state, BANDED.contains(mineral.ore()))));
                }
            }
            list.sort((a, b) -> Boolean.compare(a.banded(), b.banded()));
            byZone.put(zone, list);
        }
        return byZone;
    }

    /**
     * Samples the 3D noise to rank its values.
     *
     * @return sorted noise values
     */
    private static double[] quantiles() {
        SplitMix64 rng = new SplitMix64(0x42414E44L);
        double[] values = new double[20000];
        for (int i = 0; i < values.length; i++) {
            values[i] = ValueNoise.sample3(1L, rng.nextDouble(-5000, 5000), rng.nextDouble(-5000, 5000),
                    rng.nextDouble(-5000, 5000));
        }
        Arrays.sort(values);
        return values;
    }
}
