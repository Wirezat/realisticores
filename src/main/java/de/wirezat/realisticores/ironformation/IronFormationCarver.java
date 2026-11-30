package de.wirezat.realisticores.ironformation;

import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.ore.ActiveMineral;
import de.wirezat.realisticores.ore.BlockIds;
import de.wirezat.realisticores.ore.MineralRoll;
import de.wirezat.realisticores.worldgen.Bands;
import de.wirezat.realisticores.worldgen.ChunkColumns;
import de.wirezat.realisticores.worldgen.NoiseRank;
import de.wirezat.realisticores.worldgen.TerrainProbe;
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

/** Writes the layers of the iron formations into a chunk, the ore bands in them and the red soil over the cap. */
public final class IronFormationCarver {
    private static final Set<String> BANDED = Set.of("hematite", "magnetite", "pyrolusite", "braunite");
    private static final long SOIL_SALT = 0x5245444541525448L;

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
        int bottomY = Math.max(chunk.getMinBuildHeight(), params.pinchOutY());
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        boolean changed = false;
        for (Formation formation : formations) {
            changed |= ChunkColumns.forEach(chunkPos, (localX, localZ, x, z) -> {
                Optional<FormationShape.Column> layers = FormationShape.column(formation, params, x, z, seed);
                if (layers.isEmpty()) {
                    return false;
                }
                FormationShape.Column column = layers.get();
                int groundY = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, localX, localZ);
                int highest = Math.min(groundY, (int) Math.ceil(column.hangingTop(formation)));
                boolean written = false;
                Zone top = Zone.HOST;
                int topY = bottomY;
                for (int y = Math.max(bottomY, (int) Math.floor(column.footwallBottom(formation))); y <= highest; y++) {
                    if (!chunk.getBlockState(pos.set(x, y, z)).is(BlockTags.BASE_STONE_OVERWORLD)) {
                        continue;
                    }
                    Zone zone = FormationShape.zoneAt(formation, params, column, y, groundY);
                    if (zone != Zone.HOST) {
                        chunk.setBlockState(pos, block(seed, formation, column, zone, x, y, z), false);
                        written = true;
                        top = zone;
                        topY = y;
                    }
                }
                if (top == Zone.CAP && bareAbove(chunk, pos, x, z, topY, groundY) && NoiseRank.rank(
                        seed ^ formation.salt() ^ SOIL_SALT, x, z, params.soilWavelength()) < params.soilShare()) {
                    written |= stainSoil(chunk, pos, x, z, topY, groundY);
                }
                return written;
            });
        }
        return changed;
    }

    /**
     * Picks the block of one position: the first ore of its zone that hits, else the host rock of the zone.
     *
     * @return ore or host block
     */
    private BlockState block(long seed, Formation formation, FormationShape.Column column, Zone zone, int x, int y,
            int z) {
        for (OreBlock ore : ores.get(zone)) {
            String id = ore.mineral().ore();
            double share = ore.mineral().fraction();
            boolean hit = ore.banded()
                    ? Bands.inBand(seed ^ formation.salt(), id, share, column.along(), column.ironTop() - y,
                            column.downDip())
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
     * Tells whether no rock lies between the top of the cap and the ground.
     *
     * @return true if every block above the cap up to the ground is soil or another non-rock block
     */
    private static boolean bareAbove(ChunkAccess chunk, BlockPos.MutableBlockPos pos, int x, int z, int rockY,
            int groundY) {
        for (int y = rockY + 1; y <= groundY; y++) {
            if (chunk.getBlockState(pos.set(x, y, z)).is(BlockTags.BASE_STONE_OVERWORLD)) {
                return false;
            }
        }
        return true;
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
}
