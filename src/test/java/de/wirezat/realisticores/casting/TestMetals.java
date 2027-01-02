package de.wirezat.realisticores.casting;

import com.mojang.datafixers.util.Pair;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.registries.BaseMappedRegistry;
import net.neoforged.neoforge.registries.datamaps.DataMapType;

/** A metal of another mod for tests. */
public final class TestMetals {
    public static final MoltenMetal FOREIGN = new MoltenMetal("foreign", "test_foreign",
            () -> new CastItems(Optional.empty(), Items.NETHER_BRICK, Optional.of(Items.AIR)), () -> Fluids.WATER);

    static {
        MoltenMetals.join(FOREIGN);
    }

    private TestMetals() {
    }

    /**
     * Gives some of the metal.
     *
     * @param amount amount in mB
     * @return the liquid
     */
    public static FluidStack water(int amount) {
        return new FluidStack(Fluids.WATER, amount);
    }

    /**
     * Runs a check while a data pack says something about a liquid.
     *
     * @param type the data map
     * @param liquid the liquid
     * @param value the entry
     * @param check the check
     * @param <T> type of the entry
     */
    @SuppressWarnings("unchecked")
    public static <T> void withEntry(DataMapType<Fluid, T> type, Fluid liquid, T value, Runnable check) {
        try {
            Field field = BaseMappedRegistry.class.getDeclaredField("dataMaps");
            field.setAccessible(true);
            var maps = (Map<DataMapType<Fluid, ?>, Map<ResourceKey<Fluid>, ?>>) field.get(BuiltInRegistries.FLUID);
            maps.put(type, Map.of(liquid.builtInRegistryHolder().key(), value));
            try {
                check.run();
            } finally {
                maps.remove(type);
            }
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError(exception);
        }
    }

    /**
     * Runs a check while only the given liquids have tags.
     *
     * @param liquids liquids by path of their common tag
     * @param check the check
     */
    public static void withTags(Map<String, List<Fluid>> liquids, Runnable check) {
        Map<TagKey<Fluid>, List<Holder<Fluid>>> before = BuiltInRegistries.FLUID.getTags()
                .collect(Collectors.toMap(Pair::getFirst, entry -> entry.getSecond().stream()
                        .filter(liquid -> liquid.is(entry.getFirst())).toList()));
        try {
            BuiltInRegistries.FLUID.bindTags(liquids.entrySet().stream().collect(Collectors.toMap(
                    entry -> FluidTags.create(ResourceLocation.fromNamespaceAndPath("c", entry.getKey())),
                    entry -> entry.getValue().stream().map(BuiltInRegistries.FLUID::wrapAsHolder).toList())));
            MoltenMetals.find();
            check.run();
        } finally {
            BuiltInRegistries.FLUID.bindTags(before);
            MoltenMetals.find();
        }
    }
}
