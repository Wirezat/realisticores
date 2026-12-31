package de.wirezat.realisticores.evaporite;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.TestOres;
import de.wirezat.realisticores.coal.CoalBasin;
import de.wirezat.realisticores.ore.ActiveMineral;
import de.wirezat.realisticores.ore.DepositRegistry;
import de.wirezat.realisticores.ore.DepositSetup;
import de.wirezat.realisticores.ore.Deposits;
import de.wirezat.realisticores.worldgen.TerrainProbe;
import de.wirezat.realisticores.worldgen.TestBiomes;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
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

class EvaporiteCarverTest {
    private static final long SEED = 5L;
    private static final int GROUND = 70;
    private static final EvaporiteParams PARAMS = EvaporiteParams.defaults();
    private static final TerrainProbe PROBE = TestBiomes.probe(63, (x, z) -> GROUND, (x, z) -> Biomes.DESERT);

    @BeforeAll
    static void bindTags() {
        BuiltInRegistries.BLOCK.bindTags(Map.of(
                BlockTags.BASE_STONE_OVERWORLD, List.of(BuiltInRegistries.BLOCK.wrapAsHolder(Blocks.STONE)),
                BlockTags.SAND, List.of(BuiltInRegistries.BLOCK.wrapAsHolder(Blocks.SAND))));
    }

    private static ProtoChunk chunk(ChunkPos pos) {
        ProtoChunk chunk = new ProtoChunk(pos, UpgradeData.EMPTY, LevelHeightAccessor.create(-64, 384),
                TestBiomes.REGISTRY, null);
        chunk.setPersistedStatus(ChunkStatus.SURFACE);
        BlockPos.MutableBlockPos block = new BlockPos.MutableBlockPos();
        for (int x = pos.getMinBlockX(); x <= pos.getMaxBlockX(); x++) {
            for (int z = pos.getMinBlockZ(); z <= pos.getMaxBlockZ(); z++) {
                for (int y = -64; y <= GROUND; y++) {
                    Block b = y > GROUND - 3 ? Blocks.SAND : Blocks.STONE;
                    chunk.setBlockState(block.set(x, y, z), b.defaultBlockState(), false);
                }
            }
        }
        Heightmap.primeHeightmaps(chunk, EnumSet.of(Heightmap.Types.OCEAN_FLOOR_WG, Heightmap.Types.WORLD_SURFACE_WG));
        return chunk;
    }

    private static List<ActiveMineral> minerals(Set<String> off) {
        DepositRegistry registry = DepositRegistry.load();
        Set<String> ores = registry.deposits().get(EvaporiteBasin.ID).minerals().stream().map(m -> m.ore())
                .filter(ore -> !off.contains(ore)).collect(Collectors.toSet());
        return DepositSetup.activeMinerals(registry.deposits().get(EvaporiteBasin.ID), registry, ores, Map.of());
    }

    private static EvaporiteCarver carver(EvaporiteParams params, Set<String> off) {
        return new EvaporiteCarver(params, new EvaporiteGenerator(params), minerals(off));
    }

    private static Evaporite basin(EvaporiteParams params) {
        return new EvaporiteGenerator(params).nearest(SEED, PROBE, 0, 0, 20000, b -> !b.domes().isEmpty())
                .orElseThrow();
    }

    private static int count(ProtoChunk chunk, Block block) {
        int found = 0;
        ChunkPos pos = chunk.getPos();
        for (int x = pos.getMinBlockX(); x <= pos.getMaxBlockX(); x++) {
            for (int z = pos.getMinBlockZ(); z <= pos.getMaxBlockZ(); z++) {
                for (int y = -64; y <= GROUND; y++) {
                    found += chunk.getBlockState(new BlockPos(x, y, z)).is(block) ? 1 : 0;
                }
            }
        }
        return found;
    }

    @Test
    void readsEvaporiteBasin() {
        assertEquals(Set.of("sylvite", "rock_salt", "carmot", "native_sulfur", "emerald", "pyrite"),
                minerals(Set.of()).stream().map(ActiveMineral::ore).collect(Collectors.toSet()));
        assertEquals(Deposits.ALL.indexOf(CoalBasin.INSTANCE) - 1, Deposits.ALL.indexOf(EvaporiteBasin.INSTANCE));
    }

    @Test
    void carvesOnlyBaseStone() {
        Evaporite b = basin(PARAMS);
        ProtoChunk chunk = chunk(new ChunkPos(new BlockPos(b.x() + 100, 0, b.z())));
        int x = chunk.getPos().getMinBlockX() + 3;
        int z = chunk.getPos().getMinBlockZ() + 3;
        EvaporiteShape.Layers layers = new EvaporiteShape(PARAMS).layers(b, x, z).orElseThrow();
        BlockPos ore = new BlockPos(x, layers.saltBottom() + 1, z);
        BlockPos air = new BlockPos(x, layers.saltBottom() + 2, z);
        chunk.setBlockState(ore, Blocks.IRON_ORE.defaultBlockState(), false);
        chunk.setBlockState(air, Blocks.AIR.defaultBlockState(), false);
        carver(PARAMS, Set.of()).carve(chunk, SEED, PROBE);
        assertTrue(chunk.getBlockState(ore).is(Blocks.IRON_ORE));
        assertTrue(chunk.getBlockState(air).isAir());
        assertTrue(count(chunk, ModBlocks.ROCK_SALT.get()) > 1000);
        assertTrue(count(chunk, ModBlocks.ANHYDRITE.get()) > 300);
    }

    @Test
    void shapeIsChunkIndependent() {
        Evaporite b = basin(PARAMS);
        EvaporiteShape shape = new EvaporiteShape(PARAMS);
        EvaporiteCarver carver = carver(PARAMS, Set.of());
        ChunkPos first = new ChunkPos(new BlockPos(b.x() + 120, 0, b.z() + 40));
        for (ChunkPos pos : List.of(first, new ChunkPos(first.x + 1, first.z))) {
            ProtoChunk chunk = chunk(pos);
            carver.carve(chunk, SEED, PROBE);
            for (int x = pos.getMinBlockX(); x <= pos.getMaxBlockX(); x++) {
                for (int z = pos.getMinBlockZ(); z <= pos.getMaxBlockZ(); z++) {
                    for (int y = -64; y <= GROUND - 3; y++) {
                        Optional<Zone> zone = shape.zone(b, x, y, z, GROUND, true);
                        boolean stone = chunk.getBlockState(new BlockPos(x, y, z)).is(Blocks.STONE);
                        assertEquals(zone.isEmpty(), stone, x + " " + y + " " + z + " " + zone);
                    }
                }
            }
        }
    }

    @Test
    void switchedOffOreLeavesHost() {
        Evaporite b = basin(PARAMS);
        ChunkPos pos = new ChunkPos(new BlockPos(b.x(), 0, b.z()));
        ProtoChunk on = chunk(pos);
        ProtoChunk off = chunk(pos);
        carver(PARAMS, Set.of()).carve(on, SEED, PROBE);
        carver(PARAMS, Set.of("sylvite")).carve(off, SEED, PROBE);
        assertTrue(count(on, ModBlocks.SYLVITE_ORE.get()) > 50);
        assertEquals(0, count(off, ModBlocks.SYLVITE_ORE.get()));
        assertEquals(count(on, ModBlocks.SYLVITE_ORE.get()) + count(on, ModBlocks.ROCK_SALT.get()),
                count(off, ModBlocks.ROCK_SALT.get()));
    }

    @Test
    void carmotAppearsInTheCapRock() {
        Evaporite b = basin(PARAMS);
        ProtoChunk chunk = domeChunk(b);
        new EvaporiteCarver(PARAMS, new EvaporiteGenerator(PARAMS), TestOres.minerals(EvaporiteBasin.ID))
                .carve(chunk, SEED, PROBE);
        assertTrue(count(chunk, ModBlocks.CAP_CARMOT_ORE.get()) > 0);
    }

    @Test
    void switchedOffOreLeavesTheCapRock() {
        Evaporite b = basin(PARAMS);
        ProtoChunk on = domeChunk(b);
        ProtoChunk off = domeChunk(b);
        new EvaporiteCarver(PARAMS, new EvaporiteGenerator(PARAMS), TestOres.minerals(EvaporiteBasin.ID))
                .carve(on, SEED, PROBE);
        new EvaporiteCarver(PARAMS, new EvaporiteGenerator(PARAMS),
                TestOres.minerals(EvaporiteBasin.ID, TestOres.fantasy()))
                .carve(off, SEED, PROBE);
        assertEquals(0, count(off, ModBlocks.CAP_CARMOT_ORE.get()));
        int capOn = count(on, ModBlocks.CAP_CARMOT_ORE.get()) + count(on, ModBlocks.NATIVE_SULFUR_ORE.get())
                + count(on, Blocks.CALCITE);
        assertEquals(capOn, count(off, ModBlocks.NATIVE_SULFUR_ORE.get()) + count(off, Blocks.CALCITE));
    }

    private static ProtoChunk domeChunk(Evaporite b) {
        SaltDome dome = b.domes().get(0);
        return chunk(new ChunkPos(new BlockPos(dome.x(), 0, dome.z())));
    }

    @Test
    void glacierReachesTheSurface() {
        EvaporiteParams.DomeParams d = PARAMS.domes();
        EvaporiteParams glaciers = new EvaporiteParams(PARAMS.cells(), PARAMS.basin(), PARAMS.relief(),
                PARAMS.layers(), PARAMS.fold(), new EvaporiteParams.DomeParams(d.count(), d.diameter(), d.stem(),
                        d.headShare(), d.topDepth(), d.cap(), 1.0, d.potashStreaks(), d.reach()),
                PARAMS.emerald(), PARAMS.surface());
        SaltDome dome = basin(glaciers).domes().get(0);
        ProtoChunk chunk = chunk(new ChunkPos(new BlockPos(dome.x(), 0, dome.z())));
        carver(glaciers, Set.of()).carve(chunk, SEED, PROBE);
        Block top = chunk.getBlockState(new BlockPos(dome.x(), GROUND, dome.z())).getBlock();
        assertTrue(top == ModBlocks.ROCK_SALT.get() || top == ModBlocks.SYLVITE_ORE.get(), top.toString());
        assertFalse(chunk.getBlockState(new BlockPos(dome.x(), GROUND + 1, dome.z())).is(ModBlocks.ROCK_SALT.get()));
    }
}
