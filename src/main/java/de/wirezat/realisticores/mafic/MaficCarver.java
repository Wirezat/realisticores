package de.wirezat.realisticores.mafic;

import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.ore.ActiveMineral;
import de.wirezat.realisticores.ore.BlockIds;
import de.wirezat.realisticores.ore.MineralRoll;
import de.wirezat.realisticores.worldgen.ChunkColumns;
import de.wirezat.realisticores.worldgen.GossanSoil;
import de.wirezat.realisticores.worldgen.NoiseRank;
import de.wirezat.realisticores.worldgen.TerrainProbe;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;

/** Writes the mafic intrusions into a chunk: the layered rocks, their ores and the hints in the soil above. */
public final class MaficCarver {
    private static final long REEF_SALT = 0x4D414652454546L;

    private final MaficParams params;
    private final IntrusionGenerator generator;
    private final IntrusionShape shape;
    private final MaficHints hints;
    private final Map<Zone, List<OreBlock>> ores;

    private record OreBlock(ActiveMineral mineral, BlockState block) {
    }

    /**
     * Creates the carver.
     *
     * @param params generation settings
     * @param generator source of the intrusions
     * @param shape shape rule of the intrusions
     * @param hints hint rule of the soil
     * @param minerals minerals of the deposit, each with its ore or replacement block
     */
    public MaficCarver(MaficParams params, IntrusionGenerator generator, IntrusionShape shape, MaficHints hints,
            List<ActiveMineral> minerals) {
        this.params = params;
        this.generator = generator;
        this.shape = shape;
        this.hints = hints;
        this.ores = oreBlocks(minerals);
    }

    /**
     * Finds the rock below the soil of a column.
     *
     * @param chunk the chunk
     * @param pos reusable position
     * @param x world X
     * @param ground Y of the top block of the column
     * @param z world Z
     * @return Y of the highest block that is not soil
     */
    static int rockY(ChunkAccess chunk, BlockPos.MutableBlockPos pos, int x, int ground, int z) {
        int y = ground;
        while (chunk.getBlockState(pos.set(x, y, z)).is(BlockTags.DIRT)) {
            y--;
        }
        return y;
    }

    /**
     * Writes every intrusion that touches a chunk.
     *
     * @param chunk the chunk after its surface is built
     * @param seed world seed
     * @param probe reader for the original terrain and biomes
     * @return true if any block changed
     */
    public boolean carve(ChunkAccess chunk, long seed, TerrainProbe probe) {
        ChunkPos chunkPos = chunk.getPos();
        List<Site> sites = generator.sitesNear(seed, probe, chunkPos.getMinBlockX(), chunkPos.getMinBlockZ(),
                chunkPos.getMaxBlockX(), chunkPos.getMaxBlockZ());
        boolean changed = false;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (Site site : sites) {
            Intrusion intrusion = generator.intrusion(site, probe);
            changed |= ChunkColumns.forEach(chunkPos, (localX, localZ, x, z) -> {
                Optional<IntrusionShape.Column> found = shape.column(intrusion, x, z);
                if (found.isEmpty()) {
                    return false;
                }
                IntrusionShape.Column column = found.get();
                int ground = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, localX, localZ);
                int rockY = rockY(chunk, pos, x, ground, z);
                boolean written = false;
                int top = Math.min(ground, (int) Math.floor(column.roofY()));
                for (int y = (int) Math.floor(column.floorY() - params.veins().depth()); y <= top; y++) {
                    if (!chunk.getBlockState(pos.set(x, y, z)).is(BlockTags.BASE_STONE_OVERWORLD)) {
                        continue;
                    }
                    BlockState block = block(seed, intrusion, column, x, y, z);
                    if (block != null) {
                        chunk.setBlockState(pos, block, false);
                        written = true;
                    }
                }
                MaficHints.Hint hint = hints.soil(intrusion, column, x, rockY, z);
                if (hint == MaficHints.Hint.GOSSAN) {
                    GossanSoil.stain(chunk, pos, site.salt(), x, z, rockY, ground);
                    return true;
                }
                if (hint == MaficHints.Hint.RIB) {
                    BlockState below = block(seed, intrusion, column, x, rockY, z);
                    for (int y = rockY + 1; y <= ground; y++) {
                        BlockState block = block(seed, intrusion, column, x, y, z);
                        chunk.setBlockState(pos.set(x, y, z), block != null ? block : below, false);
                        written = true;
                    }
                }
                return written;
            });
        }
        return changed;
    }

    /**
     * Picks the block of one position: the first ore of its layer that hits, else the rock of the layer.
     *
     * @param seed world seed
     * @param intrusion the intrusion
     * @param column the column
     * @param x world X
     * @param y world Y
     * @param z world Z
     * @return ore or rock, null to keep the block that is there
     */
    private BlockState block(long seed, Intrusion intrusion, IntrusionShape.Column column, int x, int y, int z) {
        Zone zone = shape.zone(intrusion, column, y);
        if (zone == Zone.HOST) {
            return null;
        }
        for (OreBlock ore : ores.get(zone)) {
            String id = ore.mineral().ore();
            boolean hit = switch (zone) {
                case VEIN, CHROMITITE, MAGNETITITE -> true;
                case REEF -> NoiseRank.rank(intrusion.site().salt() ^ REEF_SALT, x, z,
                        params.layers().reefWavelength()) < ore.mineral().fraction();
                case NORITE -> shape.belowReef(intrusion, column, y)
                        && MineralRoll.roll(seed, id, x, y, z) < params.layers().disseminatedShare();
                default -> MineralRoll.roll(seed, id, x, y, z) < ore.mineral().fraction();
            };
            if (hit) {
                return ore.block();
            }
        }
        return switch (zone) {
            case SULFIDE -> ModBlocks.PYRRHOTITE.get().defaultBlockState();
            case PERIDOTITE, CHROMITITE -> ModBlocks.PERIDOTITE.get().defaultBlockState();
            case NORITE, REEF -> ModBlocks.NORITE.get().defaultBlockState();
            case GABBRO, MAGNETITITE -> ModBlocks.GABBRO.get().defaultBlockState();
            default -> null;
        };
    }

    /**
     * Resolves the block of every mineral in each of its layers once.
     *
     * @param minerals minerals of the deposit
     * @return ore blocks by layer, in the order of the data file; minerals without a block are left out
     */
    private static Map<Zone, List<OreBlock>> oreBlocks(List<ActiveMineral> minerals) {
        Map<Zone, List<OreBlock>> byZone = new EnumMap<>(Zone.class);
        for (Zone zone : Zone.values()) {
            List<OreBlock> list = new ArrayList<>();
            for (ActiveMineral mineral : minerals) {
                if (mineral.zones().contains(zone.name())) {
                    BlockIds.state(mineral.blockFor(zone.name())).ifPresent(state ->
                            list.add(new OreBlock(mineral, state)));
                }
            }
            byZone.put(zone, list);
        }
        return byZone;
    }
}
