package de.wirezat.realisticores.greisen;

import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.ore.ActiveMineral;
import de.wirezat.realisticores.ore.BlockIds;
import de.wirezat.realisticores.ore.MineralRoll;
import de.wirezat.realisticores.worldgen.Bands;
import de.wirezat.realisticores.worldgen.ChunkColumns;
import de.wirezat.realisticores.worldgen.TerrainProbe;
import de.wirezat.realisticores.worldgen.VeinBody;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;

/** Writes the granite domes into a chunk: granite, greisen cap, quartz veins and skarn lenses with their ores. */
public final class GreisenCarver {
    private static final Map<String, Map<Zone, Double>> ZONE_FACTORS = Map.of(
            "cassiterite", Map.of(Zone.VEIN, 2.0 / 3.0, Zone.SKARN, 5.0 / 6.0),
            "wolframite", Map.of(Zone.VEIN, 2.0 / 3.0),
            "arsenopyrite", Map.of(Zone.VEIN, 0.5),
            "fluorite", Map.of(Zone.VEIN, 2.0 / 3.0),
            "tourmaline", Map.of(Zone.VEIN, 0.5));
    private static final Set<String> SHOOT_ORES = Set.of("cassiterite", "wolframite", "arsenopyrite");
    private static final String BANDED = "lapis";
    private static final double BAND_STRETCH = 2.0;

    private GreisenCarver() {
    }

    /**
     * An ore of a zone with its resolved block.
     *
     * @param mineral the ore and its share
     * @param block the block it places
     */
    record OreBlock(ActiveMineral mineral, BlockState block) {
    }

    /**
     * Writes every dome that reaches the chunk; only base overworld stone is replaced.
     *
     * @param chunk the chunk after its surface is built
     * @param seed world seed
     * @param probe reader for the original terrain
     */
    public static void carve(ChunkAccess chunk, long seed, TerrainProbe probe) {
        ChunkPos chunkPos = chunk.getPos();
        int minX = chunkPos.getMinBlockX();
        int minZ = chunkPos.getMinBlockZ();
        DomeGenerator generator = Greisen.generator();
        List<Dome> domes = generator.domesNear(seed, probe, minX, minZ, minX + 15, minZ + 15);
        if (domes.isEmpty()) {
            return;
        }
        GreisenParams params = Greisen.params();
        GreisenShape shape = Greisen.shape();
        Map<Zone, List<OreBlock>> ores = oreBlocks(OreConfig.resolved().minerals(GraniteGreisen.ID));
        int reach = generator.reach();
        int bottomY = Math.max(chunk.getMinBuildHeight(), GreisenShape.BASE - GreisenShape.FRAY);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (Dome dome : domes) {
            int topY = dome.roofY() + params.veinHeight().max() + (int) VeinBody.FRAY;
            ChunkColumns.forEach(chunkPos, (localX, localZ, x, z) -> {
                double dx = x - dome.x();
                double dz = z - dome.z();
                if (dx * dx + dz * dz > (double) reach * reach) {
                    return false;
                }
                int surfaceY = Math.min(Math.min(chunk.getMaxBuildHeight() - 1, topY),
                        chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, localX, localZ));
                GreisenShape.Column column = shape.column(dome, seed, x, z);
                boolean changed = false;
                for (int y = bottomY; y <= surfaceY; y++) {
                    if (!chunk.getBlockState(pos.set(x, y, z)).is(BlockTags.BASE_STONE_OVERWORLD)) {
                        continue;
                    }
                    Optional<GreisenShape.Part> part = shape.partAt(column, x, y, z);
                    if (part.isPresent()) {
                        Zone zone = part.get().zone();
                        BlockState ore = ore(seed, dome, ores.get(zone), zone, part.get().shoot(), x, y, z);
                        chunk.setBlockState(pos, ore != null ? ore : rock(zone), false);
                        changed = true;
                    }
                }
                return changed;
            });
        }
    }

    /**
     * Picks the ore of a zone at a position, if any; each ore keeps its share although earlier ores take blocks.
     *
     * @param seed world seed
     * @param dome the dome, for its grade and its lapis layers
     * @param ores ore blocks of the zone
     * @param zone the zone
     * @param shoot ore shoot factor at the position, 1 outside the veins
     * @param x world X
     * @param y world Y
     * @param z world Z
     * @return the ore block, null for plain rock
     */
    static BlockState ore(long seed, Dome dome, List<OreBlock> ores, Zone zone, double shoot, int x, int y, int z) {
        double taken = 0.0;
        for (OreBlock ore : ores) {
            ActiveMineral mineral = ore.mineral();
            double share = share(mineral, zone, dome.grade(), shoot);
            if (share <= 0.0) {
                continue;
            }
            double left = Math.min(1.0, share / Math.max(1e-9, 1.0 - taken));
            boolean hit = mineral.ore().equals(BANDED)
                    ? Bands.inBand(seed ^ dome.salt(), mineral.ore(), left, x * BAND_STRETCH, y, z * BAND_STRETCH)
                    : MineralRoll.roll(seed, mineral.ore(), x, y, z) < left;
            if (hit) {
                return ore.block();
            }
            taken += share;
        }
        return null;
    }

    /**
     * Gives the share of the blocks of a zone that a mineral takes.
     *
     * @param mineral the mineral
     * @param zone the zone
     * @param grade grade of the dome, applied to graded minerals
     * @param shoot ore shoot factor, applied to the ore minerals only
     * @return share of the blocks in [0, 1) for sane settings
     */
    static double share(ActiveMineral mineral, Zone zone, double grade, double shoot) {
        return mineral.fraction() * ZONE_FACTORS.getOrDefault(mineral.ore(), Map.of()).getOrDefault(zone, 1.0)
                * (mineral.graded() ? grade : 1.0) * (SHOOT_ORES.contains(mineral.ore()) ? shoot : 1.0);
    }

    /**
     * Gives the rock of a zone.
     *
     * @param zone the zone
     * @return its rock block
     */
    private static BlockState rock(Zone zone) {
        return switch (zone) {
            case GRANITE -> Blocks.GRANITE.defaultBlockState();
            case GREISEN -> ModBlocks.GREISEN.get().defaultBlockState();
            case VEIN -> ModBlocks.VEIN_QUARTZ.get().defaultBlockState();
            case SKARN -> ModBlocks.SKARN.get().defaultBlockState();
            case MARBLE -> ModBlocks.MARBLE.get().defaultBlockState();
        };
    }

    /**
     * Resolves the ore blocks of every zone once per chunk.
     *
     * @param minerals minerals of the deposit
     * @return ore blocks per zone
     */
    static Map<Zone, List<OreBlock>> oreBlocks(List<ActiveMineral> minerals) {
        Map<Zone, List<OreBlock>> byZone = new EnumMap<>(Zone.class);
        for (Zone zone : Zone.values()) {
            List<OreBlock> list = new ArrayList<>();
            for (ActiveMineral mineral : minerals) {
                if (mineral.zones().contains(zone.name())) {
                    BlockIds.state(mineral.blockFor(zone.name()))
                            .ifPresent(state -> list.add(new OreBlock(mineral, state)));
                }
            }
            byZone.put(zone, list);
        }
        return byZone;
    }
}
