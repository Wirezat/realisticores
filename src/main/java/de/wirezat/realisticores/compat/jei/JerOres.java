package de.wirezat.realisticores.compat.jei;

import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.OreMatcher;
import java.util.List;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.recipe.IFocus;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.Tags;

/** Hides the vanilla ore distributions of Just Enough Resources that this mod suppresses. */
final class JerOres {
    private static final ResourceLocation WORLD_GEN =
            ResourceLocation.fromNamespaceAndPath("jeresources", "worldgen");

    private JerOres() {
    }

    /**
     * Hides the suppressed vanilla ores from the world generation pages, if Just Enough Resources is present.
     *
     * @param runtime the running JEI
     */
    static void hide(IJeiRuntime runtime) {
        runtime.getRecipeManager().getRecipeType(WORLD_GEN).ifPresent(type -> hide(runtime, type));
    }

    /**
     * Hides the pages of one recipe type that show a suppressed vanilla ore.
     *
     * @param <T> recipe class of the type
     * @param runtime the running JEI
     * @param type recipe type of the world generation pages
     */
    private static <T> void hide(IJeiRuntime runtime, RecipeType<T> type) {
        List<IFocus<ItemStack>> ores = hidden(OreConfig.matcher()).stream()
                .map(block -> runtime.getJeiHelpers().getFocusFactory().createFocus(RecipeIngredientRole.OUTPUT,
                        VanillaTypes.ITEM_STACK, new ItemStack(block))).toList();
        for (IFocus<ItemStack> ore : ores) {
            runtime.getRecipeManager().hideRecipes(type, runtime.getRecipeManager().createRecipeLookup(type)
                    .limitFocus(List.of(ore)).get().toList());
        }
    }

    /**
     * Lists the vanilla blocks whose overworld generation is suppressed.
     *
     * @param matcher matcher of the suppressed ores
     * @return suppressed vanilla blocks except nether ores and blocks without an item
     */
    static List<Block> hidden(OreMatcher matcher) {
        return BuiltInRegistries.BLOCK.stream()
                .filter(block -> BuiltInRegistries.BLOCK.getKey(block).getNamespace()
                        .equals(ResourceLocation.DEFAULT_NAMESPACE))
                .filter(block -> block.asItem() != Items.AIR)
                .filter(block -> matcher.matches(block.defaultBlockState()))
                .filter(block -> !block.defaultBlockState().is(Tags.Blocks.ORES_IN_GROUND_NETHERRACK)).toList();
    }
}
