package de.wirezat.realisticores.fantasy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.Lifecycle;
import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.TestOres;
import de.wirezat.realisticores.laterite.Laterite;
import de.wirezat.realisticores.ore.ActiveMineral;
import java.lang.reflect.Proxy;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class PrometheumRootsFeatureTest {
    private static final long SEED = 7L;

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static int replaced(ActiveMineral prometheum, Block block) {
        int n = 0;
        for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, 15, 15, 15)) {
            Optional<?> next = PrometheumRootsFeature.replace(prometheum, SEED, block.defaultBlockState(),
                    pos.getX(), pos.getY(), pos.getZ());
            if (next.isPresent()) {
                assertEquals(Optional.of(ModBlocks.PROMETHEUM_ROOT_SOIL.get().defaultBlockState()), next);
                n++;
            }
        }
        return n;
    }

    @Test
    void lushFeatureNeedsTheMod() {
        assertEquals(Optional.empty(),
                PrometheumRootsFeature.prometheum(TestOres.minerals(Laterite.ID, mod -> false)));
    }

    @Test
    void lushFeatureReplacesOnlyRootedDirt() {
        ActiveMineral prometheum = PrometheumRootsFeature.prometheum(TestOres.minerals(Laterite.ID, mod -> true))
                .orElseThrow();
        assertTrue(replaced(prometheum, Blocks.ROOTED_DIRT) > 0);
        assertEquals(0, replaced(prometheum, Blocks.DIRT));
        assertEquals(0, replaced(prometheum, Blocks.STONE));
    }

    @Test
    void biomeAtTheEdgeComesFromTheScannedChunk() {
        MappedRegistry<Biome> biomes = new MappedRegistry<>(Registries.BIOME, Lifecycle.stable());
        HolderGetter<Biome> vanilla = VanillaRegistries.createLookup().lookupOrThrow(Registries.BIOME);
        List.of(Biomes.PLAINS, Biomes.LUSH_CAVES)
                .forEach(key -> Registry.register(biomes, key, vanilla.getOrThrow(key).value()));
        biomes.freeze();
        ProtoChunk chunk = new ProtoChunk(new ChunkPos(0, 0), UpgradeData.EMPTY, LevelHeightAccessor.create(-64, 384),
                biomes, null);
        chunk.setPersistedStatus(ChunkStatus.SURFACE);
        chunk.fillBiomesFromNoise((x, y, z, sampler) ->
                biomes.getHolderOrThrow(x == 3 ? Biomes.LUSH_CAVES : Biomes.PLAINS), Climate.empty());
        BlockPos.betweenClosed(0, 0, 0, 15, 15, 15)
                .forEach(pos -> chunk.setBlockState(pos, Blocks.ROOTED_DIRT.defaultBlockState(), false));
        Set<BlockPos> changed = new HashSet<>();
        WorldGenLevel level = (WorldGenLevel) Proxy.newProxyInstance(WorldGenLevel.class.getClassLoader(),
                new Class<?>[] {WorldGenLevel.class}, (proxy, method, args) -> switch (method.getName()) {
                    case "getSeed" -> SEED;
                    case "setBlock" -> changed.add(((BlockPos) args[0]).immutable());
                    default -> throw new IllegalStateException(method.getName());
                });
        PrometheumRootsFeature.scan(level, chunk, PrometheumRootsFeature
                .prometheum(TestOres.minerals(Laterite.ID, mod -> true)).orElseThrow());
        assertFalse(changed.isEmpty());
        assertTrue(changed.stream().allMatch(pos -> pos.getX() >= 12), changed.toString());
    }
}
