package de.wirezat.realisticores.smelter;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;

/**
 * Recipe of the crucible, the shaft furnace or the phlegethon forge: one or two inputs are smelted into a result and
 * a byproduct.
 *
 * @param station furnace the recipe runs in
 * @param primary ingredient and count one run consumes from the first input slot
 * @param secondary ingredient and count one run consumes from the second input slot, empty if it needs none
 * @param result item produced by one run
 * @param byproduct second item produced by one run, or an empty stack
 * @param time duration of one run in ticks of burning fuel
 * @param star what a nether star in the furnace changes
 */
public record SmelterRecipe(Station station, SizedIngredient primary, Optional<SizedIngredient> secondary,
        ItemStack result, ItemStack byproduct, int time, StarRule star) implements Recipe<SmelterInput> {
    public static final MapCodec<SmelterRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Station.CODEC.fieldOf("station").forGetter(SmelterRecipe::station),
            SizedIngredient.FLAT_CODEC.fieldOf("primary").forGetter(SmelterRecipe::primary),
            SizedIngredient.FLAT_CODEC.optionalFieldOf("secondary").forGetter(SmelterRecipe::secondary),
            ItemStack.CODEC.fieldOf("result").forGetter(SmelterRecipe::result),
            ItemStack.CODEC.optionalFieldOf("byproduct", ItemStack.EMPTY).forGetter(SmelterRecipe::byproduct),
            Codec.intRange(1, Short.MAX_VALUE).fieldOf("time").forGetter(SmelterRecipe::time),
            StarRule.CODEC.forGetter(SmelterRecipe::star))
            .apply(instance, SmelterRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, SmelterRecipe> STREAM_CODEC =
            NeoForgeStreamCodecs.composite(
            Station.STREAM_CODEC, SmelterRecipe::station,
            SizedIngredient.STREAM_CODEC, SmelterRecipe::primary,
            ByteBufCodecs.optional(SizedIngredient.STREAM_CODEC), SmelterRecipe::secondary,
            ItemStack.STREAM_CODEC, SmelterRecipe::result,
            ItemStack.OPTIONAL_STREAM_CODEC, SmelterRecipe::byproduct,
            ByteBufCodecs.VAR_INT, SmelterRecipe::time,
            StarRule.STREAM_CODEC, SmelterRecipe::star,
            SmelterRecipe::new);

    /** Serializer of {@link SmelterRecipe}. */
    public static final class Serializer implements RecipeSerializer<SmelterRecipe> {
        @Override
        public MapCodec<SmelterRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, SmelterRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }

    /**
     * Gives what one run yields.
     *
     * @param netherStar whether a nether star is in the furnace
     * @return a new stack of the result
     */
    public ItemStack result(boolean netherStar) {
        return result.copyWithCount(netherStar ? star.count().orElse(result.getCount()) : result.getCount());
    }

    @Override
    public boolean matches(SmelterInput input, Level level) {
        return station == input.station() && (input.netherStar() || !star.needed()) && primary.test(input.primary())
                && secondary.map(ingredient -> ingredient.test(input.secondary())).orElse(true);
    }

    @Override
    public ItemStack assemble(SmelterInput input, HolderLookup.Provider registries) {
        return result(input.netherStar());
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return result;
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        return NonNullList.copyOf(Stream.concat(Stream.of(primary), secondary.stream())
                .map(SizedIngredient::ingredient).toList());
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModSmelter.SMELTER_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModSmelter.SMELTER_TYPE.get();
    }
}
