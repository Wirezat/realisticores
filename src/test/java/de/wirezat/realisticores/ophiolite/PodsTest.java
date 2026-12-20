package de.wirezat.realisticores.ophiolite;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.TestOres;
import de.wirezat.realisticores.indicator.Plume;
import de.wirezat.realisticores.indicator.PlumePath;
import de.wirezat.realisticores.indicator.Plumes;
import de.wirezat.realisticores.ore.ActiveMineral;
import de.wirezat.realisticores.worldgen.TerrainProbe;
import de.wirezat.realisticores.worldgen.TestBiomes;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import org.junit.jupiter.api.Test;

class PodsTest {
    private static final long SEED = 11L;
    private static final int GROUND = 90;
    private static final OphioliteParams PARAMS = OphioliteParams.defaults();
    private static final TerrainProbe PROBE = TestBiomes.probe(63, (x, z) -> GROUND - x / 20,
            (x, z) -> Biomes.SAVANNA);

    private static List<Massif> massifs(MassifGenerator generator, int count) {
        List<Massif> found = new ArrayList<>();
        for (int cellX = 0; found.size() < count; cellX++) {
            for (int cellZ = 0; cellZ < 64 && found.size() < count; cellZ++) {
                generator.massifInCell(SEED, PROBE, cellX, cellZ).ifPresent(found::add);
            }
        }
        return found;
    }

    private static ProtoChunk carved(ChunkPos pos, MassifGenerator generator, Optional<BlockState> ore) {
        return carved(pos, generator, ore, Optional.empty());
    }

    private static ProtoChunk carved(ChunkPos pos, MassifGenerator generator, Optional<BlockState> ore,
            Optional<OphioliteCarver.Halo> halo) {
        ProtoChunk chunk = new ProtoChunk(pos, UpgradeData.EMPTY, LevelHeightAccessor.create(-64, 384),
                TestBiomes.REGISTRY, null);
        chunk.setPersistedStatus(ChunkStatus.SURFACE);
        for (BlockPos block : BlockPos.betweenClosed(pos.getMinBlockX(), 0, pos.getMinBlockZ(), pos.getMaxBlockX(),
                GROUND, pos.getMaxBlockZ())) {
            chunk.setBlockState(block, Blocks.STONE.defaultBlockState(), false);
        }
        Heightmap.primeHeightmaps(chunk, EnumSet.of(Heightmap.Types.OCEAN_FLOOR_WG, Heightmap.Types.WORLD_SURFACE_WG));
        new OphioliteCarver(PARAMS, generator, ore, halo).carve(chunk, SEED, PROBE);
        return chunk;
    }

    @Test
    void threeInTenMassifsHoldPods() {
        Pods pods = new Pods(PARAMS);
        int with = 0;
        for (Massif m : massifs(new MassifGenerator(PARAMS), 2000)) {
            int count = pods.of(m, SEED).size();
            assertTrue(count <= 4, m.toString());
            with += count > 0 ? 1 : 0;
        }
        assertEquals(0.3, with / 2000.0, 0.04);
    }

    @Test
    void podsReplaceOnlyPeridotite() {
        BuiltInRegistries.BLOCK.bindTags(Map.of(BlockTags.BASE_STONE_OVERWORLD,
                List.of(BuiltInRegistries.BLOCK.wrapAsHolder(Blocks.STONE))));
        MassifGenerator generator = new MassifGenerator(PARAMS);
        Pods pods = new Pods(PARAMS);
        Massif m = massifs(generator, 2000).stream().filter(massif -> !pods.of(massif, SEED).isEmpty()).findFirst()
                .orElseThrow();
        Pod pod = pods.of(m, SEED).getFirst();
        ChunkPos pos = new ChunkPos(new BlockPos((int) pod.x(), 0, (int) pod.z()));
        ProtoChunk plain = carved(pos, generator, Optional.empty());
        ProtoChunk rich = carved(pos, generator, Optional.of(ModBlocks.CHROMITITE.get().defaultBlockState()));
        int differing = 0;
        for (BlockPos block : BlockPos.betweenClosed(pos.getMinBlockX(), 0, pos.getMinBlockZ(), pos.getMaxBlockX(),
                GROUND, pos.getMaxBlockZ())) {
            if (plain.getBlockState(block) != rich.getBlockState(block)) {
                assertTrue(plain.getBlockState(block).is(ModBlocks.PERIDOTITE.get()), block.toString());
                assertTrue(rich.getBlockState(block).is(ModBlocks.CHROMITITE.get()), block.toString());
                differing++;
            }
        }
        assertTrue(differing > 0);
    }

    @Test
    void orichalcumSitsAroundTheLenses() {
        BuiltInRegistries.BLOCK.bindTags(Map.of(BlockTags.BASE_STONE_OVERWORLD,
                List.of(BuiltInRegistries.BLOCK.wrapAsHolder(Blocks.STONE))));
        MassifGenerator generator = new MassifGenerator(PARAMS);
        Pods pods = new Pods(PARAMS);
        Massif m = massifs(generator, 2000).stream().filter(massif -> !pods.of(massif, SEED).isEmpty()).findFirst()
                .orElseThrow();
        Pod pod = pods.of(m, SEED).getFirst();
        ChunkPos center = new ChunkPos(new BlockPos((int) pod.x(), 0, (int) pod.z()));
        Optional<BlockState> chromitite = Optional.of(ModBlocks.CHROMITITE.get().defaultBlockState());
        Optional<OphioliteCarver.Halo> halo = Optional.of(new OphioliteCarver.Halo("orichalcum",
                ModBlocks.PERIDOTITE_ORICHALCUM_ORE.get().defaultBlockState(), 1.0));
        Map<ChunkPos, ProtoChunk> chunks = new HashMap<>();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                ChunkPos pos = new ChunkPos(center.x + dx, center.z + dz);
                chunks.put(pos, carved(pos, generator, chromitite, halo));
            }
        }
        int orichalcum = 0;
        for (BlockPos block : BlockPos.betweenClosed(center.getMinBlockX(), 0, center.getMinBlockZ(),
                center.getMaxBlockX(), GROUND, center.getMaxBlockZ())) {
            if (chunks.get(center).getBlockState(block).is(ModBlocks.PERIDOTITE_ORICHALCUM_ORE.get())) {
                orichalcum++;
                BlockPos ore = block.immutable();
                assertTrue(BlockPos.betweenClosedStream(ore.offset(-4, -4, -4), ore.offset(4, 4, 4))
                        .anyMatch(near -> chunks.get(new ChunkPos(near)).getBlockState(near)
                                .is(ModBlocks.CHROMITITE.get())), ore.toString());
            }
        }
        assertTrue(orichalcum > 0);
    }

    @Test
    void haloGrowsWhileChromiteIsOff() {
        BuiltInRegistries.BLOCK.bindTags(Map.of(BlockTags.BASE_STONE_OVERWORLD,
                List.of(BuiltInRegistries.BLOCK.wrapAsHolder(Blocks.STONE))));
        MassifGenerator generator = new MassifGenerator(PARAMS);
        Pods pods = new Pods(PARAMS);
        Massif m = massifs(generator, 2000).stream().filter(massif -> !pods.of(massif, SEED).isEmpty()).findFirst()
                .orElseThrow();
        Pod pod = pods.of(m, SEED).getFirst();
        ChunkPos pos = new ChunkPos(new BlockPos((int) pod.x(), 0, (int) pod.z()));
        ProtoChunk chunk = carved(pos, generator, Optional.empty(), Optional.of(new OphioliteCarver.Halo(
                "orichalcum", ModBlocks.PERIDOTITE_ORICHALCUM_ORE.get().defaultBlockState(), 1.0)));
        assertTrue(BlockPos.betweenClosedStream(pos.getMinBlockX(), 0, pos.getMinBlockZ(), pos.getMaxBlockX(),
                GROUND, pos.getMaxBlockZ()).anyMatch(b -> chunk.getBlockState(b)
                .is(ModBlocks.PERIDOTITE_ORICHALCUM_ORE.get())));
    }

    @Test
    void lensOreStaysChromiteWithACompanion() {
        List<ActiveMineral> minerals = TestOres.minerals(Ophiolite.ID, mod -> true);
        assertEquals("orichalcum", minerals.getFirst().ore());
        assertEquals("podiform_chromite", Ophiolites.lens(minerals).orElseThrow().ore());
        assertEquals("orichalcum", Ophiolites.halo(minerals).orElseThrow().ore());
    }

    @Test
    void missingModLeavesThePeridotite() {
        List<ActiveMineral> minerals = TestOres.minerals(Ophiolite.ID, mod -> false);
        assertTrue(Ophiolites.halo(minerals).isEmpty());
        assertEquals("podiform_chromite", Ophiolites.lens(minerals).orElseThrow().ore());
    }

    @Test
    void osmiridiumOnlyFromMassifsWithPods() {
        MassifGenerator generator = new MassifGenerator(PARAMS);
        Pods pods = new Pods(PARAMS);
        Plumes.Finder<Massif> sources = Ophiolites.podSources(generator, pods, true);
        List<Massif> all = massifs(generator, 200);
        Massif barren = all.stream().filter(m -> pods.of(m, SEED).isEmpty()).findFirst().orElseThrow();
        Massif rich = all.stream().filter(m -> !pods.of(m, SEED).isEmpty()).findFirst().orElseThrow();
        assertFalse(sources.near(SEED, PROBE, barren.x(), barren.z(), barren.x(), barren.z()).contains(barren));
        assertTrue(sources.near(SEED, PROBE, rich.x(), rich.z(), rich.x(), rich.z()).contains(rich));
        assertTrue(Ophiolites.podSources(generator, pods, false).near(SEED, PROBE, rich.x(), rich.z(), rich.x(),
                rich.z()).isEmpty());
        PlumePath<Massif> path = Plume.trace(rich, 0.0, PROBE, 63, PARAMS.plume());
        assertTrue(Plume.densities(path, path.xs()[1], path.zs()[1], PARAMS.plume()).get("osmiridium") > 0.0);
    }
}
