package de.wirezat.realisticores.smelter;

import de.wirezat.realisticores.RealisticOres;
import de.wirezat.realisticores.machine.MachineBlockEntity;
import de.wirezat.realisticores.machine.MachineRun;
import de.wirezat.realisticores.press.PressCycle;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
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
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;

/** Block entity of the smelters: two inputs, fuel, two outputs, a place for a nether star and the burn cycle. */
public class SmelterBlockEntity extends MachineBlockEntity implements MenuProvider {
    public static final int PRIMARY_SLOT = 0;
    public static final int SECONDARY_SLOT = 1;
    public static final int FUEL_SLOT = 2;
    public static final int RESULT_SLOT = 3;
    public static final int BYPRODUCT_SLOT = 4;
    public static final int SLOTS = 5;
    public static final int DATA_VALUES = 4;

    public static final TagKey<Item> PHLEGETHON_FUEL = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath(RealisticOres.MOD_ID, "fuel/phlegethon_forge"));
    private static final String NETHER_STAR = "NetherStar";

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

    private final PressCycle cycle = new PressCycle();
    private final RecipeManager.CachedCheck<SmelterInput, SmelterRecipe> recipeCheck =
            RecipeManager.createCheck(ModSmelter.SMELTER_TYPE.get());

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> cycle.litTime();
                case 1 -> cycle.litDuration();
                case 2 -> cycle.progress();
                default -> cycle.total();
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
     * Tells whether any recipe of this station takes a stack in an input slot, whatever its count.
     *
     * @param slot first or second input slot
     * @param stack the stack
     * @return true if a recipe uses it there
     */
    private boolean isIngredient(int slot, ItemStack stack) {
        return level != null && level.getRecipeManager().getAllRecipesFor(ModSmelter.SMELTER_TYPE.get()).stream()
                .map(RecipeHolder::value).filter(recipe -> recipe.station() == station())
                .anyMatch(recipe -> slot == PRIMARY_SLOT ? recipe.primary().ingredient().test(stack)
                        : recipe.secondary().map(second -> second.ingredient().test(stack)).orElse(false));
    }

    /**
     * Finds the recipe the station can run now: inputs match and both outputs fit.
     *
     * @param level the world
     * @return the recipe, empty if the smelter has to wait
     */
    private Optional<SmelterRecipe> runnable(Level level) {
        SmelterInput input = new SmelterInput(station(), inventory.getStackInSlot(PRIMARY_SLOT),
                inventory.getStackInSlot(SECONDARY_SLOT), hasStar());
        return recipeCheck.getRecipeFor(input, level).map(RecipeHolder::value)
                .filter(recipe -> SmelterOutputs.fits(inventory.getStackInSlot(RESULT_SLOT), recipe.result(hasStar()))
                        && SmelterOutputs.fits(inventory.getStackInSlot(BYPRODUCT_SLOT), recipe.byproduct()));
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
        Optional<SmelterRecipe> recipe = smelter.runnable(level);
        ItemStack fuel = smelter.inventory.getStackInSlot(FUEL_SLOT);
        boolean wasLit = smelter.cycle.isLit();
        PressCycle.Result result = smelter.cycle.tick(recipe.isPresent(), smelter.burnTicks(fuel),
                recipe.map(SmelterRecipe::time).orElse(1));
        if (result.burnFuel()) {
            ItemStack remainder = fuel.getCraftingRemainingItem();
            fuel.shrink(1);
            if (fuel.isEmpty()) {
                smelter.inventory.setStackInSlot(FUEL_SLOT, remainder);
            }
        }
        if (result.craft()) {
            recipe.ifPresent(smelter::craft);
        }
        boolean lit = smelter.cycle.isLit();
        if (wasLit != lit) {
            level.setBlockAndUpdate(pos, state.setValue(SmelterBlock.LIT, lit));
        }
        if (result.burnFuel() || result.craft() || wasLit != lit) {
            smelter.setChanged();
        }
        smelter.report(smelter.run(recipe).withStar(smelter.hasStar())
                .withPowered(smelter.station().holdsStar() && level.hasNeighborSignal(pos)));
    }

    /**
     * Describes the current run for clients.
     *
     * @param recipe the recipe the smelter can run, empty if it has to wait
     * @return the run
     */
    private MachineRun run(Optional<SmelterRecipe> recipe) {
        MachineRun.State state = MachineRun.state(recipe.isPresent(), cycle.isLit(), cycle.progress());
        if (state == MachineRun.State.IDLE) {
            return MachineRun.IDLE;
        }
        SmelterRecipe current = recipe.orElseThrow();
        return new MachineRun(state, cycle.progress(), cycle.total(), current.result(hasStar()).getItem(),
                current.byproduct().getItem(), Items.AIR, 0)
                .withInputs(inventory.getStackInSlot(PRIMARY_SLOT).getItem(), current.secondary().isPresent()
                        ? inventory.getStackInSlot(SECONDARY_SLOT).getItem() : Items.AIR);
    }

    /**
     * Finishes a run: consumes the inputs of the recipe and adds its outputs.
     *
     * @param recipe the recipe
     */
    private void craft(SmelterRecipe recipe) {
        inventory.getStackInSlot(PRIMARY_SLOT).shrink(recipe.primary().count());
        recipe.secondary().ifPresent(second -> inventory.getStackInSlot(SECONDARY_SLOT).shrink(second.count()));
        addOutput(RESULT_SLOT, recipe.result(hasStar()));
        addOutput(BYPRODUCT_SLOT, recipe.byproduct());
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

    /** Drops the contents of all slots and the nether star at the block position. */
    public void dropContents() {
        for (int slot = 0; slot < SLOTS; slot++) {
            Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(),
                    inventory.getStackInSlot(slot));
        }
        Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(),
                star.getStackInSlot(0));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Inventory", inventory.serializeNBT(registries));
        if (hasStar()) {
            tag.put(NETHER_STAR, star.getStackInSlot(0).save(registries));
        }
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
        cycle.restore(tag.getInt("LitTime"), tag.getInt("LitDuration"), tag.getInt("Progress"), tag.getInt("Total"));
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
