package de.wirezat.realisticores.smelter;

import de.wirezat.realisticores.RealisticOres;
import de.wirezat.realisticores.casting.Melt;
import de.wirezat.realisticores.casting.MoltenMetal;
import de.wirezat.realisticores.casting.MoltenMetals;
import de.wirezat.realisticores.machine.MachineBlockEntity;
import de.wirezat.realisticores.machine.MachineRun;
import de.wirezat.realisticores.press.PressCycle;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

/**
 * Block entity of the smelters: two inputs, fuel, two outputs, a place for a nether star, the burn cycle and the metal
 * that is still liquid.
 */
public class SmelterBlockEntity extends MachineBlockEntity implements MenuProvider {
    public static final int PRIMARY_SLOT = 0;
    public static final int SECONDARY_SLOT = 1;
    public static final int FUEL_SLOT = 2;
    public static final int RESULT_SLOT = 3;
    public static final int BYPRODUCT_SLOT = 4;
    public static final int SLOTS = 5;
    static final int CYCLE_VALUES = 4;
    public static final int DATA_VALUES =
            CYCLE_VALUES + SmelterMenu.MoltenPlace.values().length * SmelterMenu.MoltenPlace.VALUES;

    public static final TagKey<Item> PHLEGETHON_FUEL = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath(RealisticOres.MOD_ID, "fuel/phlegethon_forge"));
    private static final String NETHER_STAR = "NetherStar";
    private static final String MOLTEN = "Molten";
    private static final String RESTS = "Rests";
    private static final String SMELTS = "Smelts";
    private static final String RECYCLES = "Recycles";
    private static final List<String> PRODUCTS = List.of("Metal", "Byproduct");
    public static final int MOLTEN_CAPACITY = 360;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOTS) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return switch (slot) {
                case PRIMARY_SLOT, SECONDARY_SLOT -> isIngredient(slot, stack);
                case FUEL_SLOT -> burnTicks(stack) > 0;
                default -> false;
            };
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    private final ItemStackHandler star = new ItemStackHandler(1) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return station().holdsStar() && stack.is(Items.NETHER_STAR);
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return ItemStack.EMPTY;
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    private final FluidTank molten = new FluidTank(MOLTEN_CAPACITY, this::isMoltenIngredient) {
        @Override
        public int fill(FluidStack resource, FluidAction action) {
            return super.fill(MoltenMetals.main(resource), action);
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            return FluidStack.EMPTY;
        }

        @Override
        protected void onContentsChanged() {
            setChanged();
        }
    };

    private final Map<Fluid, Integer> rests = new HashMap<>();
    private List<MoltenMetal> metals = MoltenMetals.all();
    private final List<Product> products = List.of(new Product(rests), new Product(rests));
    private final MoltenOutput outlet = new MoltenOutput(products, this::setChanged);
    private final PressCycle cycle = new PressCycle();
    private Optional<SmelterRecipe> melting = Optional.empty();
    private boolean recycles;
    private boolean smelts;
    private final RecipeManager.CachedCheck<SmelterInput, SmelterRecipe> recipeCheck =
            RecipeManager.createCheck(ModSmelter.SMELTER_TYPE.get());

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> cycle.litTime();
                case 1 -> cycle.litDuration();
                case 2 -> cycle.progress();
                case 3 -> cycle.total();
                default -> molten((index - CYCLE_VALUES) / SmelterMenu.MoltenPlace.VALUES,
                        (index - CYCLE_VALUES) % SmelterMenu.MoltenPlace.VALUES);
            };
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return DATA_VALUES;
        }
    };

    /**
     * Creates the block entity.
     *
     * @param pos position of the smelter
     * @param state block state of the smelter
     */
    public SmelterBlockEntity(BlockPos pos, BlockState state) {
        super(ModSmelter.SMELTER_BLOCK_ENTITY.get(), pos, state);
    }

    /**
     * Gives the inventory: first input, second input, fuel, result, byproduct.
     *
     * @return the item handler
     */
    public ItemStackHandler inventory() {
        return inventory;
    }

    /**
     * Gives the values the menu synchronizes.
     *
     * @return burn and progress values, then four values for each place with molten metal
     */
    ContainerData data() {
        return data;
    }

    /**
     * Gives a synchronized value of a place with molten metal. While a run melts, that is what it will yield.
     *
     * @param place number of the place: liquid input, metal, byproduct
     * @param value 0 for the id of the liquid, 1 for mB, 2 for the ticks until it is solid, 3 for those of the whole
     *              cooling
     * @return the value
     */
    private int molten(int place, int value) {
        Product product = place == 0 ? null : products.get(place - 1);
        Optional<SmelterRecipe> coming = place == 0 || cycle.progress() == 0 ? Optional.empty() : melting;
        FluidStack liquid = product == null ? molten.getFluid()
                : coming.map(recipe -> place == 1 ? recipe.result(hasStar()) : recipe.byproduct())
                        .flatMap(SmelterRecipe::melt).map(Melt::liquid).map(melt -> melt.copyWithAmount(
                                melt.getAmount() + rests.getOrDefault(melt.getFluid(), 0)))
                        .orElseGet(product::liquid);
        return switch (value) {
            case 0 -> BuiltInRegistries.FLUID.getId(liquid.getFluid());
            case 1 -> liquid.getAmount();
            case 2 -> product == null ? 0 : coming.map(SmelterRecipe::coolingTime).orElseGet(product::left);
            default -> product == null ? 0 : coming.map(SmelterRecipe::coolingTime).orElseGet(product::duration);
        };
    }

    /**
     * Gives the place of the nether star, which lets nothing out.
     *
     * @return the item handler with one slot
     */
    public ItemStackHandler star() {
        return star;
    }

    /**
     * Tells whether a nether star is in the smelter.
     *
     * @return true with a star
     */
    public boolean hasStar() {
        return !star.getStackInSlot(0).isEmpty();
    }

    /**
     * Gives how long an item burns in this station.
     *
     * @param stack the fuel, may be empty
     * @return burn time in ticks, 0 if the station does not take it
     */
    private int burnTicks(ItemStack stack) {
        boolean refused = station() == Station.PHLEGETHON_FORGE && !stack.is(PHLEGETHON_FUEL);
        return stack.isEmpty() || refused ? 0 : stack.getBurnTime(RecipeType.SMELTING);
    }

    /**
     * Gives the station of the block.
     *
     * @return the station whose recipes run here
     */
    public Station station() {
        return ((SmelterBlock) getBlockState().getBlock()).station();
    }

    /**
     * Tells whether a stack may lie in an input slot, whatever its count: for a recipe or, in the first one, to melt.
     *
     * @param slot first or second input slot
     * @param stack the stack
     * @return true if the furnace uses it there
     */
    private boolean isIngredient(int slot, ItemStack stack) {
        if (level == null) {
            return false;
        }
        Recycling recycling = Recycling.of(station(), level.getRecipeManager());
        return slot == PRIMARY_SLOT && recycling.takes(stack, smelts) || recycling.recipes().stream()
                .anyMatch(recipe -> slot == PRIMARY_SLOT ? recipe.primary().ingredient().test(stack)
                        : recipe.secondary().map(second -> second.ingredient().test(stack)).orElse(false));
    }

    /**
     * Tells what happens to ingots that are also part of an alloy.
     *
     * @return true if they melt at once, false if they wait for the other ingredient
     */
    public boolean smelts() {
        return smelts;
    }

    /**
     * Sets what happens to ingots that are also part of an alloy.
     *
     * @param now true to melt them at once, false to let them wait for the other ingredient
     */
    void setSmelts(boolean now) {
        smelts = now;
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /**
     * Gives what the furnace can work with.
     *
     * @return items, liquid and star
     */
    SmelterInput input() {
        return new SmelterInput(station(), inventory.getStackInSlot(PRIMARY_SLOT),
                inventory.getStackInSlot(SECONDARY_SLOT), molten.getFluid(), hasStar());
    }

    /**
     * Tells whether any recipe of this station takes a liquid as its first input.
     *
     * @param stack the liquid
     * @return true if a recipe uses it
     */
    private boolean isMoltenIngredient(FluidStack stack) {
        return level != null && level.getRecipeManager().getAllRecipesFor(ModSmelter.SMELTER_TYPE.get()).stream()
                .map(RecipeHolder::value).filter(recipe -> recipe.station() == station())
                .anyMatch(recipe -> recipe.accepts(stack));
    }

    /**
     * Gives the liquids a face of the furnace lets in or out.
     *
     * @param side the face, or null for none in particular
     * @return the metal of the furnace on the right, the liquid input on top unless it is a shaft furnace, null
     *         elsewhere
     */
    @Nullable
    IFluidHandler fluidHandler(@Nullable Direction side) {
        if (side == Direction.UP && station().hasInlet()) {
            return molten;
        }
        return side == SmelterSides.outlet(getBlockState().getValue(SmelterBlock.FACING)) ? outlet : null;
    }

    /**
     * Finds what is connected to the outlet.
     *
     * @return the neighbour on the right, null if it takes no liquids or is the outlet of another furnace
     */
    @Nullable
    private IFluidHandler neighbor() {
        Direction side = SmelterSides.outlet(getBlockState().getValue(SmelterBlock.FACING));
        IFluidHandler found = level.getCapability(Capabilities.FluidHandler.BLOCK, worldPosition.relative(side),
                side.getOpposite());
        return found instanceof MoltenOutput ? null : found;
    }

    /**
     * Advances the smelter by one tick on the server.
     *
     * @param level the world
     * @param pos position of the smelter
     * @param state block state of the smelter
     * @param smelter the block entity
     */
    public static void tick(Level level, BlockPos pos, BlockState state, SmelterBlockEntity smelter) {
        smelter.refresh(level.registryAccess());
        SmelterInput input = smelter.input();
        boolean wasLit = smelter.cycle.isLit();
        IFluidHandler neighbor = smelter.neighbor();
        Optional<SmelterRecipe> recipe = smelter.recipeCheck.getRecipeFor(input, level).map(RecipeHolder::value);
        Recycling recycling = Recycling.of(smelter.station(), level.getRecipeManager());
        smelter.advance(smelter.choose(recipe, input, recycling, neighbor), neighbor);
        boolean lit = smelter.cycle.isLit();
        if (wasLit != lit) {
            level.setBlockAndUpdate(pos, state.setValue(SmelterBlock.LIT, lit));
            smelter.setChanged();
        }
        smelter.report(smelter.run(neighbor != null).withStar(smelter.hasStar())
                .withPowered(smelter.station().holdsStar() && level.hasNeighborSignal(pos)));
    }

    /**
     * Decides between a recipe and melting ingots or equipment down, and keeps to it during a run.
     *
     * @param recipe the recipe the input matches, empty without one
     * @param input content of the furnace
     * @param recycling what the furnace melts down
     * @param neighbor what is connected to the outlet, null without it
     * @return what to run, empty if nothing fits
     */
    Optional<SmelterRecipe> choose(Optional<SmelterRecipe> recipe, SmelterInput input, Recycling recycling,
            @Nullable IFluidHandler neighbor) {
        Optional<SmelterRecipe> mixed = recipe.filter(found -> !smelts || !recycling.isAlloy(found, input));
        Optional<SmelterRecipe> melted = recycling.find(input, smelts);
        if (cycle.progress() == 0) {
            recycles = melted.isPresent()
                    && (mixed.isEmpty() || smelts && canStart(melted.orElseThrow(), neighbor));
        }
        return recycles ? melted : mixed;
    }

    /**
     * Melts or, while there is still something of the last run in the furnace, pours and cools for one tick.
     *
     * @param recipe the recipe the inputs match, empty without one
     * @param neighbor what is connected to the outlet, null without it
     */
    void advance(Optional<SmelterRecipe> recipe, @Nullable IFluidHandler neighbor) {
        ItemStack fuel = inventory.getStackInSlot(FUEL_SLOT);
        melting = Optional.empty();
        boolean burnFuel;
        if (products.stream().allMatch(Product::isEmpty)) {
            melting = recipe.filter(found -> cycle.progress() > 0 || canStart(found, neighbor));
            PressCycle.Result result = cycle.tick(melting.isPresent(), burnTicks(fuel),
                    melting.map(SmelterRecipe::meltingTime).orElse(1));
            burnFuel = result.burnFuel();
            if (result.craft()) {
                melting.ifPresent(this::craft);
                pour(neighbor);
                settle(neighbor != null);
            }
        } else {
            products.forEach(product -> product.tick(neighbor != null));
            pour(neighbor);
            settle(neighbor != null);
            if (products.stream().allMatch(Product::isEmpty)) {
                melting = recipe.filter(found -> canStart(found, neighbor));
            }
            boolean hot = products.stream().anyMatch(product -> !product.isEmpty() && !product.isCold());
            burnFuel = cycle.keepLit(hot ? burnTicks(fuel) : 0);
        }
        if (burnFuel) {
            ItemStack remainder = fuel.getCraftingRemainingItem();
            fuel.shrink(1);
            if (fuel.isEmpty()) {
                inventory.setStackInSlot(FUEL_SLOT, remainder);
            }
            setChanged();
        }
    }

    /**
     * Tells whether a run may begin: each of its products fits into its slot or finds some room outside. Ingots that
     * only melt always need the room outside.
     *
     * @param recipe the recipe
     * @param neighbor what is connected to the outlet, null without it
     * @return true if it may
     */
    private boolean canStart(SmelterRecipe recipe, @Nullable IFluidHandler neighbor) {
        ItemStack result = recipe.result(hasStar());
        return (recipe.onlyMelts() ? runsOut(result, neighbor) : leaves(RESULT_SLOT, result, neighbor))
                && leaves(BYPRODUCT_SLOT, recipe.byproduct(), neighbor);
    }

    /**
     * Tells whether a product could leave the furnace.
     *
     * @param slot its output slot
     * @param made the product, may be empty
     * @param neighbor what is connected to the outlet, null without it
     * @return true if it fits into the slot or the neighbour takes some of it
     */
    private boolean leaves(int slot, ItemStack made, @Nullable IFluidHandler neighbor) {
        ItemStack solid = neighbor == null ? made : SmelterRecipe.melt(made)
                .map(melt -> melt.metal().cooled(melt.amount())).orElse(made);
        return SmelterOutputs.fits(inventory.getStackInSlot(slot), solid) || runsOut(made, neighbor);
    }

    /**
     * Tells whether the neighbour takes some of a product.
     *
     * @param made the product, may be empty
     * @param neighbor what is connected to the outlet, null without it
     * @return true if it is a metal that melts and there is room for the smallest amount it leaves in
     */
    private static boolean runsOut(ItemStack made, @Nullable IFluidHandler neighbor) {
        return neighbor != null && SmelterRecipe.melt(made)
                .map(melt -> new Melt(melt.metal(), melt.metal().step()).liquid())
                .filter(step -> neighbor.fill(step, FluidAction.SIMULATE) == step.getAmount()).isPresent();
    }

    /**
     * Pushes as much molten metal as fits into the neighbour, the main metal first.
     *
     * @param neighbor what is connected to the outlet, null without it
     */
    private void pour(@Nullable IFluidHandler neighbor) {
        if (neighbor == null) {
            return;
        }
        for (Product product : products) {
            FluidStack liquid = product.liquid();
            if (!liquid.isEmpty()) {
                int room = product.drain(neighbor.fill(liquid, FluidAction.SIMULATE), true);
                if (room > 0) {
                    product.remove(neighbor.fill(liquid.copyWithAmount(room), FluidAction.EXECUTE));
                    setChanged();
                }
            }
        }
    }

    /**
     * Moves the products that have cooled down into their slots, as far as they fit.
     *
     * @param connected whether something that takes liquids is next to the outlet
     */
    private void settle(boolean connected) {
        for (int index = 0; index < products.size(); index++) {
            Product product = products.get(index);
            if (!product.isEmpty() && product.isCold()) {
                ItemStack solid = product.solid(connected);
                if (SmelterOutputs.fits(inventory.getStackInSlot(RESULT_SLOT + index), solid)) {
                    addOutput(RESULT_SLOT + index, solid);
                    product.settle(connected);
                    setChanged();
                }
            }
        }
    }

    /**
     * Describes the current run for clients.
     *
     * @param connected whether something that takes liquids is next to the outlet
     * @return the run, whose time is 0 as long as the products are not cooling yet
     */
    MachineRun run(boolean connected) {
        if (products.stream().anyMatch(product -> !product.isEmpty())) {
            return products.stream().filter(product -> !product.isCold()).max(Comparator.comparingInt(Product::left))
                    .map(hottest -> cooling(hottest, connected)).orElse(MachineRun.IDLE);
        }
        MachineRun.State state = MachineRun.state(melting.isPresent(), cycle.isLit(), cycle.progress());
        if (state == MachineRun.State.IDLE) {
            return MachineRun.IDLE;
        }
        SmelterRecipe current = melting.orElseThrow();
        int first = primarySlot(current);
        return new MachineRun(state, cycle.progress(), cycle.total(), current.result(hasStar()).getItem(),
                current.byproduct().getItem(), Items.AIR, 0)
                .withInputs(first == PRIMARY_SLOT && !current.takes(molten.getFluid())
                                ? inventory.getStackInSlot(PRIMARY_SLOT).getItem() : Items.AIR,
                        first == SECONDARY_SLOT || current.secondary().isPresent()
                                ? inventory.getStackInSlot(SECONDARY_SLOT).getItem() : Items.AIR);
    }

    /**
     * Finds the slot a run takes its first input from.
     *
     * @param recipe the recipe
     * @return the first slot, or the second one if only that melts
     */
    private int primarySlot(SmelterRecipe recipe) {
        return recipe.secondary().isEmpty()
                && !recipe.primary().ingredient().test(inventory.getStackInSlot(PRIMARY_SLOT))
                ? SECONDARY_SLOT : PRIMARY_SLOT;
    }

    /**
     * Describes the cooling for clients.
     *
     * @param hottest the product that needs the longest
     * @param connected whether something that takes liquids is next to the outlet
     * @return the run
     */
    private MachineRun cooling(Product hottest, boolean connected) {
        Product metal = products.getFirst().isEmpty() ? hottest : products.getFirst();
        Item byproduct = products.getFirst().isEmpty() ? Items.AIR : products.getLast().item();
        int total = hottest.isWaiting(connected) ? 0 : hottest.duration();
        return new MachineRun(MachineRun.State.COOLING, total == 0 ? 0 : total - hottest.left(), total, metal.item(),
                byproduct, Items.AIR, 0);
    }

    /**
     * Finishes the melting: consumes the inputs of the recipe and keeps its products in the furnace.
     *
     * @param recipe the recipe
     */
    private void craft(SmelterRecipe recipe) {
        if (recipe.takes(molten.getFluid())) {
            molten.getFluid().shrink(recipe.primaryMolten().orElseThrow().amount());
        } else {
            inventory.getStackInSlot(primarySlot(recipe)).shrink(recipe.primary().count());
        }
        recipe.secondary().ifPresent(second -> inventory.getStackInSlot(SECONDARY_SLOT).shrink(second.count()));
        products.getFirst().set(recipe.result(hasStar()), recipe.coolingTime());
        products.getLast().set(recipe.byproduct(), recipe.coolingTime());
        setChanged();
    }

    /**
     * Adds a stack to an output slot it fits into.
     *
     * @param slot the output slot
     * @param added the stack, may be empty
     */
    private void addOutput(int slot, ItemStack added) {
        ItemStack present = inventory.getStackInSlot(slot);
        if (present.isEmpty()) {
            inventory.setStackInSlot(slot, added.copy());
        } else {
            present.grow(added.getCount());
        }
    }

    /** Drops the contents of all slots, the nether star and the metal as if it had cooled down. */
    public void dropContents() {
        for (int slot = 0; slot < SLOTS; slot++) {
            drop(inventory.getStackInSlot(slot));
        }
        drop(star.getStackInSlot(0));
        boolean connected = neighbor() != null;
        products.stream().filter(product -> !product.isEmpty()).forEach(product -> drop(product.solid(connected)));
        MoltenMetals.of(molten.getFluid().getFluid())
                .ifPresent(metal -> drop(metal.cooled(molten.getFluidAmount())));
    }

    /**
     * Drops a stack at the block position.
     *
     * @param stack the stack, may be empty
     */
    private void drop(ItemStack stack) {
        Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), stack);
    }

    /**
     * Turns the metal in the furnace into the metals known now, once they have changed.
     *
     * @param registries registry lookup
     */
    void refresh(HolderLookup.Provider registries) {
        if (metals != MoltenMetals.all()) {
            CompoundTag tag = new CompoundTag();
            saveAdditional(tag, registries);
            loadAdditional(tag, registries);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Inventory", inventory.serializeNBT(registries));
        if (hasStar()) {
            tag.put(NETHER_STAR, star.getStackInSlot(0).save(registries));
        }
        for (int index = 0; index < products.size(); index++) {
            if (!products.get(index).isEmpty()) {
                tag.put(PRODUCTS.get(index), products.get(index).save(registries));
            }
        }
        if (!molten.isEmpty()) {
            tag.put(MOLTEN, molten.writeToNBT(registries, new CompoundTag()));
        }
        CompoundTag kept = new CompoundTag();
        rests.forEach((fluid, rest) -> kept.putInt(BuiltInRegistries.FLUID.getKey(fluid).toString(), rest));
        tag.put(RESTS, kept);
        tag.putBoolean(SMELTS, smelts);
        tag.putBoolean(RECYCLES, recycles);
        tag.putInt("LitTime", cycle.litTime());
        tag.putInt("LitDuration", cycle.litDuration());
        tag.putInt("Progress", cycle.progress());
        tag.putInt("Total", cycle.total());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        inventory.deserializeNBT(registries, tag.getCompound("Inventory"));
        star.setStackInSlot(0, ItemStack.parseOptional(registries, tag.getCompound(NETHER_STAR)));
        metals = MoltenMetals.all();
        rests.clear();
        for (int index = 0; index < products.size(); index++) {
            products.get(index).load(tag.getCompound(PRODUCTS.get(index)), registries);
        }
        CompoundTag kept = tag.getCompound(RESTS);
        kept.getAllKeys().forEach(key -> Optional.ofNullable(ResourceLocation.tryParse(key))
                .flatMap(BuiltInRegistries.FLUID::getOptional)
                .map(fluid -> MoltenMetals.main(new FluidStack(fluid, kept.getInt(key))))
                .ifPresent(rest -> rests.merge(rest.getFluid(), rest.getAmount(), Integer::sum)));
        molten.readFromNBT(registries, tag.getCompound(MOLTEN));
        molten.setFluid(MoltenMetals.main(molten.getFluid()));
        smelts = tag.getBoolean(SMELTS);
        recycles = tag.getBoolean(RECYCLES);
        cycle.restore(tag.getInt("LitTime"), tag.getInt("LitDuration"), tag.getInt("Progress"), tag.getInt("Total"));
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        tag.putBoolean(SMELTS, smelts);
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries) {
        super.handleUpdateTag(tag, registries);
        smelts = tag.getBoolean(SMELTS);
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory playerInventory, Player player) {
        return new SmelterMenu(id, playerInventory, this, data);
    }
}
