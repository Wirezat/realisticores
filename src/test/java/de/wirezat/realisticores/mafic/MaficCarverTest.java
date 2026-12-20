package de.wirezat.realisticores.mafic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.TestOres;
import de.wirezat.realisticores.ore.ActiveMineral;
import de.wirezat.realisticores.worldgen.CratonMask;
import de.wirezat.realisticores.worldgen.TerrainProbe;
import de.wirezat.realisticores.worldgen.TestBiomes;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class MaficCarverTest {
    private static final long SEED = 11L;
    private static final int GROUND = 90;
    private static final int SOIL = 3;
    private static final MaficParams PARAMS = MaficParams.defaults();
    private static final TerrainProbe PROBE = TestBiomes.probe(63, (x, z) -> GROUND, (x, z) -> Biomes.PLAINS);

    @BeforeAll
    static void bindTags() {
        BuiltInRegistries.BLOCK.bindTags(Map.of(
                BlockTags.BASE_STONE_OVERWORLD, List.of(BuiltInRegistries.BLOCK.wrapAsHolder(Blocks.STONE)),
                BlockTags.DIRT, List.of(BuiltInRegistries.BLOCK.wrapAsHolder(Blocks.DIRT),
                        BuiltInRegistries.BLOCK.wrapAsHolder(Blocks.GRASS_BLOCK),
                        BuiltInRegistries.BLOCK.wrapAsHolder(Blocks.COARSE_DIRT))));
    }

    private static List<ActiveMineral> minerals(Set<String> off) {
        return OreConfig.registry().deposits().get(MaficIntrusion.ID).minerals().stream()
                .filter(m -> !off.contains(m.ore())).map(m -> new ActiveMineral(m.ore(), m.zones(), m.fraction(),
                        false, OreConfig.registry().ores().get(m.ore()).block(), true, m.zoneBlocks())).toList();
    }

    private static IntrusionGenerator generator() {
        return new IntrusionGenerator(PARAMS, new CratonMask(4000.0, -2.0));
    }

    private static MaficCarver carver(IntrusionGenerator generator, Set<String> off) {
        IntrusionShape shape = new IntrusionShape(PARAMS);
        return new MaficCarver(PARAMS, generator, shape, new MaficHints(PARAMS, shape, !off.contains(
                "intrusion_chromite"), !off.contains("titanomagnetite")), minerals(off));
    }

    private static MaficCarver carver(IntrusionGenerator generator, List<ActiveMineral> minerals) {
        IntrusionShape shape = new IntrusionShape(PARAMS);
        return new MaficCarver(PARAMS, generator, shape, new MaficHints(PARAMS, shape, true, true), minerals);
    }

    private static int count(ProtoChunk chunk, Block block) {
        int found = 0;
        ChunkPos pos = chunk.getPos();
        for (BlockPos b : BlockPos.betweenClosed(pos.getMinBlockX(), -64, pos.getMinBlockZ(), pos.getMaxBlockX(),
                GROUND, pos.getMaxBlockZ())) {
            found += chunk.getBlockState(b).is(block) ? 1 : 0;
        }
        return found;
    }

    private static ProtoChunk chunk(ChunkPos pos) {
        ProtoChunk chunk = new ProtoChunk(pos, UpgradeData.EMPTY, LevelHeightAccessor.create(-64, 384),
                TestBiomes.REGISTRY, null);
        chunk.setPersistedStatus(ChunkStatus.SURFACE);
        BlockPos.MutableBlockPos block = new BlockPos.MutableBlockPos();
        for (int x = pos.getMinBlockX(); x <= pos.getMaxBlockX(); x++) {
            for (int z = pos.getMinBlockZ(); z <= pos.getMaxBlockZ(); z++) {
                for (int y = -64; y <= GROUND; y++) {
                    Block b = y == GROUND ? Blocks.GRASS_BLOCK : y > GROUND - SOIL ? Blocks.DIRT : Blocks.STONE;
                    chunk.setBlockState(block.set(x, y, z), b.defaultBlockState(), false);
                }
            }
        }
        Heightmap.primeHeightmaps(chunk, EnumSet.of(Heightmap.Types.OCEAN_FLOOR_WG, Heightmap.Types.WORLD_SURFACE_WG));
        return chunk;
    }

    private static Site site(IntrusionGenerator generator) {
        return generator.nearest(SEED, PROBE, 0, 0, 20000).orElseThrow();
    }

    @Test
    void carvesOnlyBaseStone() {
        IntrusionGenerator generator = generator();
        Site s = site(generator);
        ProtoChunk chunk = chunk(new ChunkPos(new BlockPos(s.x(), 0, s.z())));
        BlockPos ore = new BlockPos(s.x(), GROUND - 10, s.z());
        BlockPos air = ore.below(2);
        chunk.setBlockState(ore, Blocks.IRON_ORE.defaultBlockState(), false);
        chunk.setBlockState(air, Blocks.AIR.defaultBlockState(), false);
        carver(generator, Set.of()).carve(chunk, SEED, PROBE);
        assertTrue(chunk.getBlockState(ore).is(Blocks.IRON_ORE));
        assertTrue(chunk.getBlockState(air).isAir());
        assertEquals("realisticores", BuiltInRegistries.BLOCK.getKey(chunk.getBlockState(ore.below()).getBlock())
                .getNamespace());
    }

    @Test
    void shapeIsChunkIndependent() {
        IntrusionGenerator alone = generator();
        IntrusionGenerator after = generator();
        Site s = site(alone);
        ChunkPos pos = new ChunkPos(new BlockPos(s.x() + (int) (s.radius() * s.aspect()) - 12, 0, s.z()));
        ProtoChunk first = chunk(pos);
        ProtoChunk second = chunk(pos);
        carver(alone, Set.of()).carve(first, SEED, PROBE);
        MaficCarver later = carver(after, Set.of());
        later.carve(chunk(new ChunkPos(pos.x - 1, pos.z)), SEED, PROBE);
        later.carve(second, SEED, PROBE);
        int changed = 0;
        for (BlockPos block : BlockPos.betweenClosed(pos.getMinBlockX(), GROUND - 50, pos.getMinBlockZ(),
                pos.getMaxBlockX(), GROUND, pos.getMaxBlockZ())) {
            assertEquals(first.getBlockState(block), second.getBlockState(block), block.toString());
            changed += first.getBlockState(block).is(Blocks.STONE) ? 0 : 1;
        }
        assertTrue(changed > 1000, "changed blocks: " + changed);
    }

    @Test
    void switchedOffOreLeavesTheZoneRock() {
        IntrusionGenerator generator = generator();
        Site s = site(generator);
        Intrusion intrusion = generator.intrusion(s, PROBE);
        IntrusionShape shape = new IntrusionShape(PARAMS);
        Set<String> off = Set.of("intrusion_chromite");
        ChunkPos pos = new ChunkPos(new BlockPos(s.x(), 0, s.z()));
        ProtoChunk chunk = chunk(pos);
        carver(generator, off).carve(chunk, SEED, PROBE);
        int layer = 0;
        for (BlockPos block : BlockPos.betweenClosed(pos.getMinBlockX(), GROUND - 40, pos.getMinBlockZ(),
                pos.getMaxBlockX(), GROUND - SOIL, pos.getMaxBlockZ())) {
            IntrusionShape.Column column = shape.column(intrusion, block.getX(), block.getZ()).orElseThrow();
            if (shape.zone(intrusion, column, block.getY()) == Zone.CHROMITITE) {
                assertTrue(chunk.getBlockState(block).is(ModBlocks.PERIDOTITE.get()), block.toString());
                layer++;
            }
        }
        assertTrue(layer > 256, "chromitite blocks: " + layer);
        MaficHints hints = new MaficHints(PARAMS, shape, false, true);
        int reach = (int) s.radius();
        for (int x = s.x() - reach; x <= s.x() + reach; x++) {
            for (int z = s.z() - reach; z <= s.z() + reach; z++) {
                assertTrue(hints.hint(intrusion, x, GROUND - SOIL, z) != MaficHints.Hint.CHROMITITE_PIECES);
            }
        }
    }

    @Test
    void orichalcumAppearsInItsZone() {
        IntrusionGenerator generator = generator();
        Site s = site(generator);
        ProtoChunk chunk = chunk(new ChunkPos(new BlockPos(s.x(), 0, s.z())));
        carver(generator, TestOres.minerals(MaficIntrusion.ID, mod -> true)).carve(chunk, SEED, PROBE);
        assertTrue(count(chunk, ModBlocks.PERIDOTITE_ORICHALCUM_ORE.get()) > 0);
    }

    @Test
    void missingModLeavesTheZoneRock() {
        IntrusionGenerator generator = generator();
        Site s = site(generator);
        ChunkPos pos = new ChunkPos(new BlockPos(s.x(), 0, s.z()));
        ProtoChunk on = chunk(pos);
        ProtoChunk off = chunk(pos);
        carver(generator, TestOres.minerals(MaficIntrusion.ID, mod -> true)).carve(on, SEED, PROBE);
        carver(generator, TestOres.minerals(MaficIntrusion.ID, mod -> false)).carve(off, SEED, PROBE);
        assertEquals(0, count(off, ModBlocks.PERIDOTITE_ORICHALCUM_ORE.get()));
        assertEquals(count(on, ModBlocks.PERIDOTITE_ORICHALCUM_ORE.get())
                + count(on, ModBlocks.PERIDOTITE.get()), count(off, ModBlocks.PERIDOTITE.get()));
    }

    @Test
    void hintsStandOverTheirLayer() {
        IntrusionGenerator generator = generator();
        Site s = site(generator);
        Intrusion intrusion = generator.intrusion(s, PROBE);
        IntrusionShape shape = new IntrusionShape(PARAMS);
        MaficHints hints = new MaficHints(PARAMS, shape, true, true);
        int rockY = GROUND - SOIL;
        int reach = (int) s.radius() + 8;
        Map<MaficHints.Hint, Integer> seen = new EnumMap<>(MaficHints.Hint.class);
        for (int x = s.x() - reach; x <= s.x() + reach; x++) {
            for (int z = s.z() - reach; z <= s.z() + reach; z++) {
                MaficHints.Hint hint = hints.hint(intrusion, x, rockY, z);
                seen.merge(hint, 1, Integer::sum);
                if (hint == MaficHints.Hint.NONE) {
                    continue;
                }
                IntrusionShape.Column column = shape.column(intrusion, x, z).orElseThrow();
                double floor = rockY - column.floorY();
                if (hint == MaficHints.Hint.GOSSAN) {
                    assertTrue(floor > -3 && floor < shape.sulfideTop(intrusion) + 3, x + " " + z + " " + floor);
                } else if (hint == MaficHints.Hint.RIB) {
                    assertTrue(Set.of(Zone.GABBRO, Zone.NORITE, Zone.CHROMITITE).contains(shape.zone(intrusion, column,
                            rockY)), x + " " + z);
                }
            }
        }
        for (MaficHints.Hint hint : MaficHints.Hint.values()) {
            assertTrue(seen.getOrDefault(hint, 0) > 0, hint + " in " + seen);
        }
    }
}
