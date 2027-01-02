package de.wirezat.realisticores.smelter;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import de.wirezat.realisticores.casting.Melt;
import de.wirezat.realisticores.casting.MoltenMetals;
import java.util.Arrays;
import java.util.List;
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
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.crafting.FluidIngredient;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;

/**
 * Recipe of the crucible, the shaft furnace or the phlegethon forge: one or two inputs are smelted into a result and
 * a byproduct.
 *
 * @param station furnace the recipe runs in
 * @param primary ingredient and count one run consumes from the first input slot
 * @param primaryMolten liquid one run may consume instead of the first input slot, empty if it takes none
 * @param secondary ingredient and count one run consumes from the second input slot, empty if it needs none
 * @param result item produced by one run
 * @param byproduct second item produced by one run, or an empty stack
 * @param time duration of one run in ticks, melting and cooling together
 * @param star what a nether star in the furnace changes
 */
public record SmelterRecipe(Station station, SizedIngredient primary, Optional<SizedFluidIngredient> primaryMolten,
        Optional<SizedIngredient> secondary, ItemStack result, ItemStack byproduct, int time, StarRule star)
        implements Recipe<SmelterInput> {
    public static final MapCodec<SmelterRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Station.CODEC.fieldOf("station").forGetter(SmelterRecipe::station),
            SizedIngredient.FLAT_CODEC.fieldOf("primary").forGetter(SmelterRecipe::primary),
            SizedFluidIngredient.FLAT_CODEC.optionalFieldOf("primary_molten").forGetter(SmelterRecipe::primaryMolten),
            SizedIngredient.FLAT_CODEC.optionalFieldOf("secondary").forGetter(SmelterRecipe::secondary),
            ItemStack.CODEC.fieldOf("result").forGetter(SmelterRecipe::result),
            ItemStack.CODEC.optionalFieldOf("byproduct", ItemStack.EMPTY).forGetter(SmelterRecipe::byproduct),
            Codec.intRange(1, Short.MAX_VALUE).fieldOf("time").forGetter(SmelterRecipe::time),
            StarRule.CODEC.forGetter(SmelterRecipe::star))
            .apply(instance, SmelterRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, SmelterRecipe> STREAM_CODEC =
            StreamCodec.of(SmelterRecipe::write, SmelterRecipe::read);
    private static final StreamCodec<RegistryFriendlyByteBuf, Optional<SizedFluidIngredient>> MOLTEN_STREAM_CODEC =
            ByteBufCodecs.optional(SizedFluidIngredient.STREAM_CODEC);
    private static final StreamCodec<RegistryFriendlyByteBuf, Optional<SizedIngredient>> SECONDARY_STREAM_CODEC =
            ByteBufCodecs.optional(SizedIngredient.STREAM_CODEC);

    /**
     * Creates a recipe that takes its first input only as items.
     *
     * @param station furnace the recipe runs in
     * @param primary ingredient and count one run consumes from the first input slot
     * @param secondary ingredient and count one run consumes from the second input slot, empty if it needs none
     * @param result item produced by one run
     * @param byproduct second item produced by one run, or an empty stack
     * @param time duration of one run in ticks
     * @param star what a nether star in the furnace changes
     */
    public SmelterRecipe(Station station, SizedIngredient primary, Optional<SizedIngredient> secondary,
            ItemStack result, ItemStack byproduct, int time, StarRule star) {
        this(station, primary, Optional.empty(), secondary, result, byproduct, time, star);
    }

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
     * Writes the recipe for the client.
     *
     * @param buffer target
     * @param recipe the recipe
     */
    private static void write(RegistryFriendlyByteBuf buffer, SmelterRecipe recipe) {
        Station.STREAM_CODEC.encode(buffer, recipe.station);
        SizedIngredient.STREAM_CODEC.encode(buffer, recipe.primary);
        MOLTEN_STREAM_CODEC.encode(buffer, recipe.primaryMolten);
        SECONDARY_STREAM_CODEC.encode(buffer, recipe.secondary);
        ItemStack.STREAM_CODEC.encode(buffer, recipe.result);
        ItemStack.OPTIONAL_STREAM_CODEC.encode(buffer, recipe.byproduct);
        buffer.writeVarInt(recipe.time);
        StarRule.STREAM_CODEC.encode(buffer, recipe.star);
    }

    /**
     * Reads a recipe on the client.
     *
     * @param buffer source
     * @return the recipe
     */
    private static SmelterRecipe read(RegistryFriendlyByteBuf buffer) {
        return new SmelterRecipe(Station.STREAM_CODEC.decode(buffer), SizedIngredient.STREAM_CODEC.decode(buffer),
                MOLTEN_STREAM_CODEC.decode(buffer), SECONDARY_STREAM_CODEC.decode(buffer),
                ItemStack.STREAM_CODEC.decode(buffer), ItemStack.OPTIONAL_STREAM_CODEC.decode(buffer),
                buffer.readVarInt(), StarRule.STREAM_CODEC.decode(buffer));
    }

    /**
     * Gives how long the furnace melts.
     *
     * @return ticks of a run until the metal is liquid, two fifths of the whole time
     */
    public int meltingTime() {
        return Math.max(1, time * 2 / 5);
    }

    /**
     * Gives how long the metal cools in the furnace.
     *
     * @return the rest of the time of a run in ticks
     */
    public int coolingTime() {
        return time - meltingTime();
    }

    /**
     * Gives what a product is when molten.
     *
     * @param product what a run makes, may be empty
     * @return metal and amount, empty if it stays solid or is more than the furnace holds
     */
    public static Optional<Melt> melt(ItemStack product) {
        return Melt.of(product).filter(melt -> melt.amount() <= SmelterBlockEntity.MOLTEN_CAPACITY);
    }

    /**
     * Lists the ways to feed the recipe, for recipe viewers.
     *
     * @return the recipe with items only and, if the furnace can take a liquid for it, a second one with the
     *         liquid
     */
    public List<SmelterRecipe> variants() {
        SmelterRecipe solid = new SmelterRecipe(station, primary, secondary, result, byproduct, time, star);
        if (primaryMolten.isEmpty() || !station.hasInlet()) {
            return List.of(solid);
        }
        return List.of(solid, new SmelterRecipe(station, new SizedIngredient(Ingredient.EMPTY, 1), primaryMolten,
                secondary, result, byproduct, time, star));
    }

    /**
     * Tells whether a liquid can take the place of the first input.
     *
     * @param molten the liquid
     * @return true if it is the right one and enough
     */
    boolean takes(FluidStack molten) {
        return accepts(molten) && molten.getAmount() >= primaryMolten.orElseThrow().amount();
    }

    /**
     * Tells whether a liquid is the one that can take the place of the first input.
     *
     * @param molten the liquid in any amount
     * @return true if the recipe names it or another liquid of the same metal
     */
    boolean accepts(FluidStack molten) {
        if (primaryMolten.isEmpty() || molten.isEmpty()) {
            return false;
        }
        FluidIngredient named = primaryMolten.get().ingredient();
        return named.test(molten) || MoltenMetals.of(molten.getFluid()).stream()
                .flatMap(metal -> metal.liquids().stream()).anyMatch(liquid -> named.test(new FluidStack(liquid, 1)));
    }

    /**
     * Tells whether the recipe only makes ingots liquid, so nothing but the liquid is new.
     *
     * @return true if the first input is the same metal in the same amount as the result
     */
    public boolean onlyMelts() {
        return melt(result).isPresent()
                && Arrays.stream(primary.getItems()).anyMatch(stack -> Melt.of(stack).equals(melt(result)));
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
        return station == input.station() && (input.netherStar() || !star.needed())
                && (takes(input.molten()) || primary.test(input.primary()))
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
