package de.wirezat.realisticores.indicator;

import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.advancement.ModTriggers;
import de.wirezat.realisticores.beachplacer.BeachPlacer;
import de.wirezat.realisticores.beachplacer.BeachPlacerConfig;
import de.wirezat.realisticores.beachplacer.BeachYield;
import de.wirezat.realisticores.book.BookEvents;
import de.wirezat.realisticores.client.PanScreen;
import de.wirezat.realisticores.ore.Indicator;
import de.wirezat.realisticores.placer.PlacerYield;
import de.wirezat.realisticores.placer.Placers;
import de.wirezat.realisticores.worldgen.Surveys;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.SimpleFluidContent;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;

/** The pan: washes sediment, measures its indicator grains and collects them. */
public class PanItem extends TieredItem {
    public static final int CAPACITY = 1000;
    static final int WASH_COST = 100;

    private static final double WASH_WORK = 360.0;
    private static final double EFFICIENCY_SHARE = 1.0 / 6.0;
    private static final int MIN_WASH_TICKS = 10;
    private static final double TRAIL_SPACING = 2.5;
    private static final int SPLASH_INTERVAL = 6;
    private static final int CHIME_DELAY_MILLIS = 400;
    private static final int CHIME_LAYERS = 4;
    private static final float CHIME_VOLUME = 5.0F;

    /**
     * Creates a pan.
     *
     * @param tier tool tier that sets durability, washing speed, enchantability and repair material
     * @param properties item properties
     */
    public PanItem(Tier tier, Properties properties) {
        super(tier, properties);
    }

    /**
     * Gives how long one wash takes.
     *
     * @param tier tool tier of the pan
     * @param efficiency efficiency level, 0 without it
     * @return duration in ticks, at least half a second
     */
    static int washTicks(Tier tier, int efficiency) {
        double ticks = WASH_WORK / tier.getSpeed() * (1.0 - EFFICIENCY_SHARE * efficiency);
        return Math.max(MIN_WASH_TICKS, (int) Math.round(ticks));
    }

    /**
     * Tells whether a block can be panned.
     *
     * @param level the world
     * @param pos the block
     * @return true for sand, gravel and dirt
     */
    static boolean canPan(Level level, BlockPos pos) {
        return level.getBlockState(pos).is(ModPan.PANNABLE);
    }

    /**
     * Gives how much water a pan holds.
     *
     * @param pan the pan
     * @return water in millibuckets, at most one bucket
     */
    public static int water(ItemStack pan) {
        return pan.getOrDefault(ModPan.WATER, SimpleFluidContent.EMPTY).getAmount();
    }

    /**
     * Sets the water of a pan.
     *
     * @param pan the pan
     * @param amount water in millibuckets
     */
    private static void setWater(ItemStack pan, int amount) {
        pan.set(ModPan.WATER, SimpleFluidContent.copyOf(new FluidStack(Fluids.WATER, amount)));
    }

    /**
     * Tells whether a pan holds water for one wash.
     *
     * @param pan the pan
     * @return true from one wash worth of water
     */
    private static boolean hasWater(ItemStack pan) {
        return water(pan) >= WASH_COST;
    }

    /**
     * Tells whether a player can fill a pan from the water source they look at.
     *
     * @param level the world
     * @param player the player
     * @param pan the pan
     * @return true if the pan is not full and the player looks at reachable water
     */
    private static boolean canDip(Level level, Player player, ItemStack pan) {
        if (water(pan) >= CAPACITY) {
            return false;
        }
        BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
        return hit.getType() == HitResult.Type.BLOCK
                && level.getFluidState(hit.getBlockPos()).isSourceOfType(Fluids.WATER)
                && level.mayInteract(player, hit.getBlockPos());
    }

    /**
     * Plays the sound of filling a pan.
     *
     * @param player the player who fills it
     */
    private static void playFill(Player player) {
        player.playSound(SoundEvents.BUCKET_FILL, 1.0F, 1.0F);
    }

    /**
     * Pours water from a container into a pan. A container that only gives its whole content loses the surplus.
     * Another pan gives nothing.
     *
     * @param pan the pan to fill
     * @param source a single fluid container, for example a water bucket
     * @return the container after pouring, or empty if nothing was poured
     */
    static ItemStack pour(ItemStack pan, ItemStack source) {
        IFluidHandlerItem handler = source.getCapability(Capabilities.FluidHandler.ITEM);
        int missing = CAPACITY - water(pan);
        if (handler == null || source.getItem() instanceof PanItem || source.getCount() != 1 || missing == 0) {
            return ItemStack.EMPTY;
        }
        FluidStack poured = handler.drain(new FluidStack(Fluids.WATER, missing), FluidAction.EXECUTE);
        if (poured.isEmpty()) {
            poured = handler.drain(new FluidStack(Fluids.WATER, CAPACITY), FluidAction.EXECUTE);
        }
        if (poured.isEmpty()) {
            return ItemStack.EMPTY;
        }
        setWater(pan, Math.min(CAPACITY, water(pan) + poured.getAmount()));
        return handler.getContainer();
    }

    /**
     * Pours a container into a pan in an inventory slot on right click.
     *
     * @param pan the pan
     * @param source the container
     * @param slot slot of the click
     * @param action kind of click
     * @param player the clicking player
     * @param replaceSource puts the emptied container back, false if it could not
     * @return true if water was poured
     */
    private static boolean pour(ItemStack pan, ItemStack source, Slot slot, ClickAction action, Player player,
            Predicate<ItemStack> replaceSource) {
        if (action != ClickAction.SECONDARY || !slot.allowModification(player)) {
            return false;
        }
        ItemStack container = pour(pan, source.copy());
        if (container.isEmpty() || !replaceSource.test(container)) {
            return false;
        }
        playFill(player);
        return true;
    }

    @Override
    public boolean overrideOtherStackedOnMe(ItemStack pan, ItemStack other, Slot slot, ClickAction action,
            Player player, SlotAccess access) {
        return pour(pan, other, slot, action, player, access::set);
    }

    @Override
    public boolean overrideStackedOnOther(ItemStack pan, Slot slot, ClickAction action, Player player) {
        return pour(pan, slot.getItem(), slot, action, player, container -> {
            slot.set(container);
            return true;
        });
    }

    /**
     * Finds where a player looks at a block that can be panned.
     *
     * @param level the world
     * @param player the player
     * @return the hit, ignoring fluids, empty for any other block or none
     */
    private static Optional<BlockHitResult> target(Level level, Player player) {
        BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.NONE);
        return hit.getType() == HitResult.Type.BLOCK && canPan(level, hit.getBlockPos()) ? Optional.of(hit)
                : Optional.empty();
    }

    /**
     * Finds the block a player washes.
     *
     * @param level the world
     * @param player the player
     * @return the block the player looks at, empty if it cannot be panned
     */
    public static Optional<BlockPos> washed(Level level, Player player) {
        return target(level, player).map(BlockHitResult::getBlockPos);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || canDip(context.getLevel(), player, context.getItemInHand())
                || !canPan(context.getLevel(), context.getClickedPos())) {
            return InteractionResult.PASS;
        }
        if (!hasWater(context.getItemInHand())) {
            context.getLevel().playSound(player, player.blockPosition(), SoundEvents.COPPER_HIT, SoundSource.PLAYERS,
                    0.7F, 0.6F);
            return InteractionResult.FAIL;
        }
        if (context.getLevel() instanceof ServerLevel server
                && Placers.mineral(context.getLevel().getBlockState(context.getClickedPos()).getBlock()).isEmpty()) {
            PanYield.measure(server, context.getClickedPos()).whenComplete(Surveys::logFailure);
        }
        player.startUsingItem(context.getHand());
        return InteractionResult.CONSUME;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack pan = player.getItemInHand(hand);
        if (!canDip(level, player, pan)) {
            if (level.isClientSide) {
                PanScreen.open(pan, hand);
            }
            return InteractionResultHolder.sidedSuccess(pan, level.isClientSide);
        }
        setWater(pan, CAPACITY);
        playFill(player);
        return InteractionResultHolder.sidedSuccess(pan, level.isClientSide);
    }

    @Override
    public Optional<TooltipComponent> getTooltipImage(ItemStack stack) {
        return Optional.of(new PanTooltip(water(stack) * 100 / CAPACITY, 0));
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return washTicks(getTier(), PanEnchantments.level(entity.level(), Enchantments.EFFICIENCY, stack));
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remainingTicks) {
        if (!(entity instanceof Player player) || remainingTicks % SPLASH_INTERVAL != 0) {
            return;
        }
        Optional<BlockHitResult> target = target(level, player);
        if (target.isEmpty()) {
            player.stopUsingItem();
            return;
        }
        BlockHitResult hit = target.get();
        if (level instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.SPLASH, hit.getLocation().x, hit.getBlockPos().getY() + 1.0,
                    hit.getLocation().z, 6, 0.2, 0.05, 0.2, 0.05);
        }
        BlockState washed = level.getBlockState(hit.getBlockPos());
        boolean sand = washed.is(Tags.Blocks.SANDS) || Placers.host(washed.getBlock()).orElse(null) == Blocks.SAND;
        level.playSound(null, hit.getBlockPos(), sand ? SoundEvents.BRUSH_SAND : SoundEvents.BRUSH_GRAVEL,
                SoundSource.PLAYERS, 1.2F, 1.0F);
        level.playSound(null, hit.getBlockPos(), SoundEvents.PLAYER_SPLASH, SoundSource.PLAYERS, 0.4F, 1.4F);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel server) || !(entity instanceof ServerPlayer player)) {
            return stack;
        }
        Optional<BlockPos> target = washed(level, player);
        if (target.isEmpty() || !hasWater(stack)) {
            return stack;
        }
        BlockPos pos = target.get();
        BlockState washed = level.getBlockState(pos);
        boolean keepBlock = keepsBlock(washed, PanEnchantments.level(level, Enchantments.SILK_TOUCH, stack) > 0);
        if (!keepBlock && !level.mayInteract(player, pos)) {
            return stack;
        }
        int fortune = PanEnchantments.level(level, Enchantments.FORTUNE, stack);
        double reach = PanEnchantments.trailReach(PanEnchantments.level(level, PanEnchantments.TRAIL_SENSE, stack));
        UUID id = stack.getOrDefault(ModPan.ID, UUID.randomUUID());
        stack.set(ModPan.ID, id);
        stack.remove(ModPan.LAST);
        stack.remove(ModPan.LOOK);
        setWater(stack, water(stack) - WASH_COST);
        if (washed.is(ModBlocks.HEAVY_MINERAL_SAND.get())) {
            washHeavyMineralSand(server, player, pos, washed, stack);
            return stack;
        }
        Optional<Indicator> placer = PlacerYield.of(washed);
        if (placer.isPresent()) {
            washPlacer(server, player, pos, washed, placer.get(), stack);
            return stack;
        }
        PanYield.measure(server, pos)
                .thenAcceptAsync(result -> collect(server, player, pos, id, result, keepBlock, fortune, reach),
                        server.getServer())
                .whenComplete(Surveys::logFailure);
        return stack;
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !newStack.is(oldStack.getItem());
    }

    /**
     * Tells whether washing leaves the block in place.
     *
     * @param state the washed block
     * @param silkTouch whether the pan has Silk Touch
     * @return true with Silk Touch, except for placer blocks, which are always used up
     */
    public static boolean keepsBlock(BlockState state, boolean silkTouch) {
        return silkTouch && Placers.mineral(state.getBlock()).isEmpty();
    }

    /**
     * Tells whether a finished wash breaks the block.
     *
     * @param found grains measured in the wash
     * @param keepBlock whether the pan leaves the block in place, see {@link #keepsBlock}
     * @return true for a find, unless the pan keeps the block
     */
    static boolean breaksBlock(Grains found, boolean keepBlock) {
        return !keepBlock && !found.isEmpty();
    }

    /**
     * Washes a placer block: breaks it and gives its heavy mineral and one block of its host.
     *
     * @param level the world
     * @param player the washing player
     * @param pos the placer block
     * @param state the placer block state
     * @param mineral indicator of the heavy mineral with its placer data
     * @param pan the used pan
     */
    private static void washPlacer(ServerLevel level, ServerPlayer player, BlockPos pos, BlockState state,
            Indicator mineral, ItemStack pan) {
        if (CommonHooks.fireBlockBreak(level, player.gameMode.getGameModeForPlayer(), player, pos, state)
                .isCanceled()) {
            return;
        }
        int count = PlacerYield.roll(mineral.placer().orElseThrow(), level.getRandom());
        level.destroyBlock(pos, false, player);
        give(player, Indicators.item(mineral), count);
        give(player, Placers.host(state.getBlock()).orElseThrow().asItem(), 1);
        playChime(player, mineral.pitch());
        if (count > 0) {
            BookEvents.sawGrains(player, Set.of(mineral.id()));
            ModTriggers.WASHED_GRAINS.get().trigger(player);
        }
        wear(level, player, pan);
    }

    /**
     * Washes heavy mineral sand: breaks it and gives the drawn minerals and one block of sand.
     *
     * @param level the world
     * @param player the washing player
     * @param pos the heavy mineral sand
     * @param state its block state
     * @param pan the used pan
     */
    private static void washHeavyMineralSand(ServerLevel level, ServerPlayer player, BlockPos pos, BlockState state,
            ItemStack pan) {
        if (CommonHooks.fireBlockBreak(level, player.gameMode.getGameModeForPlayer(), player, pos, state)
                .isCanceled()) {
            return;
        }
        Map<String, Integer> found = BeachYield.roll(OreConfig.resolved().minerals(BeachPlacer.ID),
                BeachPlacerConfig.params().draws(), level.getRandom());
        level.destroyBlock(pos, false, player);
        found.forEach((id, count) -> give(player, BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)), count));
        give(player, Blocks.SAND.asItem(), 1);
        if (!found.isEmpty()) {
            playChime(player, 1.0F);
            BookEvents.sawGrains(player, Indicators.all().stream()
                    .filter(indicator -> found.containsKey(indicator.item())).map(Indicator::id)
                    .collect(Collectors.toSet()));
            ModTriggers.WASHED_GRAINS.get().trigger(player);
        }
        wear(level, player, pan);
    }

    /**
     * Finishes a wash on the server thread: breaks the block, adds the grains to the pan, hands out full items and
     * plays the feedback. The pan wears last. A wash without grains leaves the block and the pan as they are.
     *
     * @param level the world
     * @param player the player
     * @param pos the washed block
     * @param id id of the pan
     * @param result the measurement
     * @param keepBlock true with silk touch, which keeps the block
     * @param fortune fortune level
     * @param reach length of the trail sense guide in blocks, 0 without it
     */
    private static void collect(ServerLevel level, ServerPlayer player, BlockPos pos, UUID id,
            Measurement result, boolean keepBlock, int fortune, double reach) {
        if (!level.getServer().isSameThread()) {
            return;
        }
        ItemStack pan = findPan(player, id);
        if (pan.isEmpty() || player.isRemoved() || player.serverLevel() != level || !level.isLoaded(pos)
                || !canPan(level, pos)) {
            return;
        }
        Grains grains = result.grains();
        boolean breaksBlock = breaksBlock(grains, keepBlock);
        if (breaksBlock && CommonHooks.fireBlockBreak(level, player.gameMode.getGameModeForPlayer(), player, pos,
                level.getBlockState(pos)).isCanceled()) {
            return;
        }
        BookEvents.washed(player, pos, result);
        Grains sum = pan.getOrDefault(ModPan.CONTENT, Grains.NONE).plus(grains.gain(fortune, keepBlock));
        pan.set(ModPan.LAST, grains);
        pan.set(ModPan.LOOK, result.look());
        pan.set(ModPan.CONTENT, sum.rest());
        if (breaksBlock) {
            level.destroyBlock(pos, false, player);
        }
        Grains items = sum.whole();
        for (Indicator indicator : Indicators.all()) {
            give(player, Indicators.item(indicator), items.get(indicator.id()));
        }
        if (grains.isEmpty()) {
            level.playSound(null, player.blockPosition(), SoundEvents.MUD_PLACE, SoundSource.PLAYERS, 1.6F, 0.7F);
        } else {
            chime(player, grains);
            ModTriggers.WASHED_GRAINS.get().trigger(player);
        }
        if (reach > 0.0 && result.source() != null) {
            TrailEffects.start(player, level, result.source().guide(pos.getX() + 0.5, pos.getZ() + 0.5, reach,
                    TRAIL_SPACING));
        }
        if (!grains.isEmpty()) {
            wear(level, player, pan);
        }
    }

    /**
     * Takes one point of durability from a pan and plays the break sound if that was the last one.
     *
     * @param level the world
     * @param player the washing player
     * @param pan the used pan
     */
    private static void wear(ServerLevel level, ServerPlayer player, ItemStack pan) {
        pan.hurtAndBreak(1, level, player, broken -> level.playSound(null, player.blockPosition(),
                SoundEvents.ITEM_BREAK, SoundSource.PLAYERS, 0.8F, 1.0F));
    }

    /**
     * Plays one chime per indicator mineral in a wash, one after the other.
     *
     * @param player the player
     * @param grains grains of the wash
     */
    private static void chime(ServerPlayer player, Grains grains) {
        int delay = 0;
        for (Indicator indicator : Indicators.all()) {
            if (grains.get(indicator.id()) > 0) {
                float pitch = indicator.pitch();
                CompletableFuture.runAsync(() -> playChime(player, pitch),
                        CompletableFuture.delayedExecutor(delay, TimeUnit.MILLISECONDS, player.getServer()));
                delay += CHIME_DELAY_MILLIS;
            }
        }
    }

    /**
     * Plays one loud chime to a player.
     *
     * @param player the player
     * @param pitch pitch of the mineral
     */
    private static void playChime(ServerPlayer player, float pitch) {
        for (int layer = 0; layer < CHIME_LAYERS; layer++) {
            player.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, CHIME_VOLUME, pitch);
        }
    }

    /**
     * Finds a pan by its id in the cursor or the inventory of a player.
     *
     * @param player the player
     * @param id id of the pan
     * @return the pan, empty if the player no longer holds it
     */
    private static ItemStack findPan(ServerPlayer player, UUID id) {
        ItemStack carried = player.containerMenu.getCarried();
        if (id.equals(carried.get(ModPan.ID))) {
            return carried;
        }
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (id.equals(stack.get(ModPan.ID))) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    /**
     * Gives items to a player, dropping what does not fit.
     *
     * @param player the player
     * @param mineral the item
     * @param count number of items, nothing for 0
     */
    private static void give(ServerPlayer player, Item mineral, int count) {
        if (count > 0) {
            ItemStack stack = new ItemStack(mineral, count);
            if (!player.getInventory().add(stack)) {
                player.drop(stack, false);
            }
        }
    }
}
