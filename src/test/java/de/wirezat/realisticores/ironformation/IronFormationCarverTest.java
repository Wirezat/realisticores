package de.wirezat.realisticores.ironformation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.Lifecycle;
import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.TestOres;
import de.wirezat.realisticores.ore.ActiveMineral;
import de.wirezat.realisticores.ore.DepositRegistry;
import de.wirezat.realisticores.ore.DepositSetup;
import de.wirezat.realisticores.worldgen.Bands;
import de.wirezat.realisticores.worldgen.Climate;
import de.wirezat.realisticores.worldgen.CratonMask;
import de.wirezat.realisticores.worldgen.DoubleRange;
import de.wirezat.realisticores.worldgen.IntRange;
import de.wirezat.realisticores.worldgen.TerrainProbe;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import org.junit.jupiter.api.Test;

class IronFormationCarverTest {
    private static final long SEED = 4242L;
    private static final int GROUND = 80;
    private static final IronFormationParams PARAMS = IronFormationParams.defaults();
    private static final FormationGenerator GENERATOR = new FormationGenerator(PARAMS, new CratonMask(8000.0, -2.0));
    private static final TerrainProbe FLAT = new TerrainProbe() {
        @Override
        public int terrainHeight(int x, int z) {
            return GROUND;
        }

        @Override
        public Climate climate(int x, int z) {
            return Climate.TEMPERATE;
        }

        @Override
        public boolean hasPrecipitation(int x, int y, int z) {
            return true;
        }

        @Override
        public int seaLevel() {
            return 63;
        }
    };

    private static List<ActiveMineral> minerals(Set<String> enabled) {
        DepositRegistry registry = DepositRegistry.load();
        return DepositSetup.activeMinerals(registry.deposits().get(IronFormationDeposit.ID), registry, enabled,
                Map.of());
    }

    private static Set<String> allOres() {
        return Set.of("hematite", "tigers_eye", "magnetite", "siderite", "pyrolusite", "braunite", "pyrite");
    }

    private static ProtoChunk carved(int x, int z, Set<String> enabled) {
        return carved(PARAMS, GENERATOR, x, z, enabled);
    }

    private static ProtoChunk carved(IronFormationParams params, FormationGenerator generator, int x, int z,
            Set<String> enabled) {
        return carved(params, generator, x, z, minerals(enabled));
    }

    private static ProtoChunk carved(IronFormationParams params, FormationGenerator generator, int x, int z,
            List<ActiveMineral> minerals) {
        BuiltInRegistries.BLOCK.bindTags(Map.of(
                BlockTags.BASE_STONE_OVERWORLD, List.of(BuiltInRegistries.BLOCK.wrapAsHolder(Blocks.STONE)),
                BlockTags.DIRT, List.of(BuiltInRegistries.BLOCK.wrapAsHolder(Blocks.DIRT),
                        BuiltInRegistries.BLOCK.wrapAsHolder(Blocks.GRASS_BLOCK))));
        MappedRegistry<Biome> biomes = new MappedRegistry<>(Registries.BIOME, Lifecycle.stable());
        Registry.register(biomes, Biomes.PLAINS,
                VanillaRegistries.createLookup().lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS).value());
        biomes.freeze();
        ChunkPos pos = new ChunkPos(new BlockPos(x, 0, z));
        ProtoChunk chunk = new ProtoChunk(pos, UpgradeData.EMPTY, LevelHeightAccessor.create(-64, 384), biomes, null);
        chunk.setPersistedStatus(ChunkStatus.SURFACE);
        BlockPos.MutableBlockPos block = new BlockPos.MutableBlockPos();
        for (int bx = pos.getMinBlockX(); bx <= pos.getMaxBlockX(); bx++) {
            for (int bz = pos.getMinBlockZ(); bz <= pos.getMaxBlockZ(); bz++) {
                for (int y = -64; y < GROUND - 3; y++) {
                    chunk.setBlockState(block.set(bx, y, bz), Blocks.STONE.defaultBlockState(), false);
                }
                for (int y = GROUND - 3; y < GROUND; y++) {
                    chunk.setBlockState(block.set(bx, y, bz), Blocks.DIRT.defaultBlockState(), false);
                }
                chunk.setBlockState(block.set(bx, GROUND, bz), Blocks.GRASS_BLOCK.defaultBlockState(), false);
            }
        }
        Heightmap.primeHeightmaps(chunk, EnumSet.of(Heightmap.Types.OCEAN_FLOOR_WG, Heightmap.Types.WORLD_SURFACE_WG));
        new IronFormationCarver(params, generator, minerals).carve(chunk, SEED, FLAT);
        return chunk;
    }

    private static Formation formation() {
        return GENERATOR.nearest(SEED, FLAT, 0, 0, 30000).orElseThrow();
    }

    private static BlockPos point(Formation formation, double along, double downDip) {
        double cos = Math.cos(formation.strike());
        double sin = Math.sin(formation.strike());
        return new BlockPos((int) Math.round(formation.x() + along * cos - downDip * sin), 0,
                (int) Math.round(formation.z() + along * sin + downDip * cos));
    }

    private static boolean holds(ProtoChunk chunk, Block wanted, int fromY, int toY) {
        BlockPos.MutableBlockPos block = new BlockPos.MutableBlockPos();
        ChunkPos pos = chunk.getPos();
        for (int x = pos.getMinBlockX(); x <= pos.getMaxBlockX(); x++) {
            for (int z = pos.getMinBlockZ(); z <= pos.getMaxBlockZ(); z++) {
                for (int y = fromY; y <= toY; y++) {
                    if (chunk.getBlockState(block.set(x, y, z)).is(wanted)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    @Test
    void columnFarFromCellCentreIsCarved() {
        Formation formation = formation();
        BlockPos far = point(formation, 0.4 * formation.length(), 40.0 / Math.tan(formation.dip()));
        ProtoChunk chunk = carved(far.getX(), far.getZ(), allOres());
        assertTrue(holds(chunk, ModBlocks.TACONITE.get(), -64, GROUND)
                || holds(chunk, ModBlocks.JASPILITE.get(), -64, GROUND));
    }

    @Test
    void quadrillumAppearsInTheTaconite() {
        Formation formation = formation();
        BlockPos deep = point(formation, 0.0, 40.0 / Math.tan(formation.dip()));
        ProtoChunk chunk = carved(PARAMS, GENERATOR, deep.getX(), deep.getZ(),
                TestOres.minerals(IronFormationDeposit.ID, mod -> true));
        assertTrue(holds(chunk, ModBlocks.BANDED_QUADRILLUM_ORE.get(), -64, GROUND));
    }

    @Test
    void missingModLeavesTheTaconite() {
        Formation formation = formation();
        BlockPos deep = point(formation, 0.0, 40.0 / Math.tan(formation.dip()));
        ProtoChunk on = carved(PARAMS, GENERATOR, deep.getX(), deep.getZ(),
                TestOres.minerals(IronFormationDeposit.ID, mod -> true));
        ProtoChunk off = carved(PARAMS, GENERATOR, deep.getX(), deep.getZ(),
                TestOres.minerals(IronFormationDeposit.ID, mod -> false));
        assertEquals(0, count(off, ModBlocks.BANDED_QUADRILLUM_ORE.get()));
        assertEquals(count(on, ModBlocks.BANDED_QUADRILLUM_ORE.get()) + count(on, ModBlocks.MAGNETITE_ORE.get())
                + count(on, ModBlocks.TACONITE.get()),
                count(off, ModBlocks.MAGNETITE_ORE.get()) + count(off, ModBlocks.TACONITE.get()));
    }

    private static int count(ProtoChunk chunk, Block wanted) {
        int found = 0;
        ChunkPos pos = chunk.getPos();
        for (BlockPos block : BlockPos.betweenClosed(pos.getMinBlockX(), -64, pos.getMinBlockZ(), pos.getMaxBlockX(),
                GROUND, pos.getMaxBlockZ())) {
            found += chunk.getBlockState(block).is(wanted) ? 1 : 0;
        }
        return found;
    }

    @Test
    void switchedOffHematiteKeepsJaspilite() {
        Formation formation = formation();
        BlockPos outcrop = point(formation, 0.0, 10.0);
        Set<String> withoutHematite = Set.of("tigers_eye", "magnetite", "siderite", "pyrolusite", "braunite", "pyrite");
        ProtoChunk chunk = carved(outcrop.getX(), outcrop.getZ(), withoutHematite);
        assertTrue(holds(chunk, ModBlocks.JASPILITE.get(), -64, GROUND));
        assertFalse(holds(chunk, ModBlocks.HEMATITE_ORE.get(), -64, GROUND));
    }

    @Test
    void capOutcropStainsSoilRed() {
        Formation formation = formation();
        boolean stained = false;
        for (int along = -200; along <= 200 && !stained; along += 40) {
            BlockPos outcrop = point(formation, along, -20.0);
            ProtoChunk chunk = carved(outcrop.getX(), outcrop.getZ(), allOres());
            stained = holds(chunk, ModBlocks.RED_GRASS_BLOCK.get(), GROUND, GROUND)
                    && holds(chunk, ModBlocks.RED_EARTH.get(), GROUND - 3, GROUND - 1);
        }
        assertTrue(stained);
    }

    @Test
    void nothingAboveGround() {
        Formation formation = formation();
        BlockPos outcrop = point(formation, 0.0, 10.0);
        ProtoChunk chunk = carved(outcrop.getX(), outcrop.getZ(), allOres());
        assertFalse(holds(chunk, ModBlocks.JASPILITE.get(), GROUND + 1, GROUND + 40)
                || holds(chunk, ModBlocks.RED_GRASS_BLOCK.get(), GROUND + 1, GROUND + 40));
        assertTrue(holds(chunk, ModBlocks.HEMATITE_ORE.get(), -64, GROUND));
    }

    private static IronFormationParams bare() {
        IronFormationParams d = PARAMS;
        return new IronFormationParams(d.cellSize(), d.chance(), d.jitter(), d.length(), d.dip(), d.iron(), 0.0,
                d.manganese(), d.footwall(), new IntRange(0, 0), d.capDepth(), d.capNoise(), d.capWavelength(),
                d.pinchOutY(), d.pinchOutRamp(), 0, new DoubleRange(0.0, 0.0), d.anchorSamples(), d.maxRelief(),
                d.taper(), 1.0, d.soilDepth(), d.soilWavelength(), d.trailSpacing(), d.plume());
    }

    @Test
    void noRedSoilOverBuriedCap() {
        IronFormationParams params = bare();
        FormationGenerator generator = new FormationGenerator(params, new CratonMask(8000.0, -2.0));
        Formation formation = generator.nearest(SEED, FLAT, 0, 0, 30000).orElseThrow();
        BlockPos buried = point(formation, 0.0, 15.0 / Math.tan(formation.dip()));
        ProtoChunk chunk = carved(params, generator, buried.getX(), buried.getZ(), allOres());
        assertFalse(holds(chunk, ModBlocks.RED_EARTH.get(), GROUND - 3, GROUND)
                || holds(chunk, ModBlocks.RED_GRASS_BLOCK.get(), GROUND, GROUND));
    }

    @Test
    void onlyStoneIsReplaced() {
        Formation formation = formation();
        BlockPos outcrop = point(formation, 0.0, -20.0);
        ProtoChunk chunk = carved(outcrop.getX(), outcrop.getZ(), allOres());
        BlockPos.MutableBlockPos block = new BlockPos.MutableBlockPos();
        ChunkPos pos = chunk.getPos();
        for (int x = pos.getMinBlockX(); x <= pos.getMaxBlockX(); x++) {
            for (int z = pos.getMinBlockZ(); z <= pos.getMaxBlockZ(); z++) {
                for (int y = GROUND - 3; y < GROUND; y++) {
                    Block found = chunk.getBlockState(block.set(x, y, z)).getBlock();
                    assertTrue(found == Blocks.DIRT || found == ModBlocks.RED_EARTH.get(), found.toString());
                }
            }
        }
    }

    @Test
    void bandShareIsTheSameInEveryRow() {
        int[] hits = new int[2];
        int samples = 40000;
        for (int i = 0; i < samples; i++) {
            for (int row = 0; row < 2; row++) {
                if (Bands.inBand(SEED, "hematite", 0.3, i * 7.0, 10.0 + row, i * 13.0)) {
                    hits[row]++;
                }
            }
        }
        assertTrue(Math.abs(hits[0] - hits[1]) < samples * 0.02, hits[0] + " " + hits[1]);
    }
}
