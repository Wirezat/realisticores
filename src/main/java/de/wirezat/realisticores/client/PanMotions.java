package de.wirezat.realisticores.client;

import de.wirezat.realisticores.ClientConfig;
import de.wirezat.realisticores.RealisticOres;
import de.wirezat.realisticores.indicator.PanItem;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.jetbrains.annotations.Nullable;

/** Follows the players who carry a pan, moves the water in it and tells what they wash. */
@EventBusSubscriber(modid = RealisticOres.MOD_ID, value = Dist.CLIENT)
public final class PanMotions {
    private static final Predicate<ItemStack> PAN = stack -> stack.getItem() instanceof PanItem;

    private static final Predicate<ItemStack> LOUD_PAN = PAN.and(stack ->
            PanFrame.level(PanItem.water(stack)) >= 2);
    private static final ResourceLocation SLOSH_SOUND =
            ResourceLocation.fromNamespaceAndPath(RealisticOres.MOD_ID, "pan_slosh");
    private static final Map<BlockState, Integer> COLORS = new HashMap<>();

    private static final float RAISE_PER_TICK = 1.0F / 6.0F;

    private static Map<Player, Motion> motions = Map.of();
    private static InteractionHand washingHand = InteractionHand.MAIN_HAND;
    private static float raise;
    private static float lastRaise;
    private static double lastAngle;

    private PanMotions() {
    }

    /**
     * A carrier at the end of a tick.
     *
     * @param slosh water of the pan
     * @param position position of the carrier
     * @param delta movement in this tick
     * @param yaw view direction in degrees
     * @param airborne whether the carrier jumps or falls
     */
    private record Motion(PanSlosh slosh, Vec3 position, Vec3 delta, float yaw, boolean airborne) {
    }

    /**
     * Gives the moving water of a pan.
     *
     * @param entity who the pan is drawn for, null without a carrier
     * @param pan the drawn pan
     * @return the water, empty if the pan is not in the inventory of a followed player
     */
    static Optional<PanSlosh> of(@Nullable LivingEntity entity, ItemStack pan) {
        return entity instanceof Player player && motions.containsKey(player)
                && player.getInventory().contains((ItemStack stack) -> stack == pan)
                ? Optional.of(motions.get(player).slosh()) : Optional.empty();
    }

    /**
     * Gives what is being washed in a pan.
     *
     * @param entity who the pan is drawn for, null without a carrier
     * @param pan the drawn pan
     * @return the wash, empty if the pan is not in use, the player looks away or the animation is off
     */
    static Optional<PanWash> wash(@Nullable LivingEntity entity, ItemStack pan) {
        if (!(entity instanceof Player player) || !player.isUsingItem() || player.getUseItem() != pan
                || !ClientConfig.PAN_ANIMATION.get()) {
            return Optional.empty();
        }
        return PanItem.washed(player.level(), player).map(pos -> {
            BlockState state = player.level().getBlockState(pos);
            return new PanWash(PanWash.grain(state), COLORS.computeIfAbsent(PanWash.sediment(state),
                    PanMotions::color), PanWash.mineral(state), player.getTicksUsingItem(),
                    pan.getUseDuration(player));
        });
    }

    /**
     * Gives how far a washing player has circled the pan.
     *
     * @param entity the washing player
     * @param partialTick progress into the next tick, 0 to 1
     * @return angle in radians, 0 while the animation is off
     */
    static double angle(LivingEntity entity, float partialTick) {
        return ClientConfig.PAN_ANIMATION.get() ? PanWash.angle(entity.getTicksUsingItem(), partialTick) : 0;
    }

    /**
     * Gives how far the own player has moved a pan from the usual hold to the washing pose.
     *
     * @param hand hand with the pan
     * @param partialTick progress into the next tick, 0 to 1
     * @return 0 for the usual hold, 1 for the washing pose
     */
    static float raise(InteractionHand hand, float partialTick) {
        return hand == washingHand ? (float) Mth.smoothstep(Mth.lerp(partialTick, lastRaise, raise)) : 0;
    }

    /**
     * Gives how far the own player has circled the pan, also while lowering it after a wash.
     *
     * @param player the own player
     * @param partialTick progress into the next tick, 0 to 1
     * @return angle in radians
     */
    static double raisedAngle(Player player, float partialTick) {
        return PAN.test(player.getUseItem()) ? angle(player, partialTick) : lastAngle;
    }

    /**
     * Raises or lowers the pan of the own player by one tick.
     *
     * @param player the own player, null outside a world
     */
    private static void moveHand(@Nullable Player player) {
        boolean washing = player != null && PAN.test(player.getUseItem());
        if (washing) {
            washingHand = player.getUsedItemHand();
            lastAngle = angle(player, 1.0F);
        }
        lastRaise = raise;
        raise = Mth.approach(raise, washing ? 1.0F : 0.0F, RAISE_PER_TICK);
    }

    /** Drops the colours of the blocks, which come from the loaded textures. */
    static void forgetColors() {
        COLORS.clear();
    }

    /**
     * Gives the sediment colour of a block.
     *
     * @param state the block
     * @return ARGB colour from the average of the visible pixels of its particle texture
     */
    private static int color(BlockState state) {
        TextureAtlasSprite sprite = Minecraft.getInstance().getBlockRenderer().getBlockModelShaper()
                .getParticleIcon(state);
        int red = 0;
        int green = 0;
        int blue = 0;
        int count = 0;
        for (int x = 0; x < sprite.contents().width(); x++) {
            for (int y = 0; y < sprite.contents().height(); y++) {
                int pixel = sprite.getPixelRGBA(0, x, y);
                if (FastColor.ABGR32.alpha(pixel) > 0) {
                    red += FastColor.ABGR32.red(pixel);
                    green += FastColor.ABGR32.green(pixel);
                    blue += FastColor.ABGR32.blue(pixel);
                    count++;
                }
            }
        }
        return count == 0 ? 0xFFFFFFFF : PanWash.tint(red / count, green / count, blue / count);
    }

    /**
     * Moves the water of every carried pan by one tick.
     *
     * @param event the end of a client tick
     */
    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.isPaused()) {
            return;
        }
        moveHand(minecraft.player);
        Map<Player, Motion> next = new HashMap<>();
        if (minecraft.level != null && ClientConfig.PAN_ANIMATION.get()) {
            for (Player player : minecraft.level.players()) {
                if (player == minecraft.player ? player.getInventory().contains(PAN) : player.isHolding(PAN)) {
                    next.put(player, follow(player, motions.get(player)));
                }
            }
        }
        motions = next;
        if (motions.containsKey(minecraft.player) && minecraft.player.isHolding(LOUD_PAN)
                && !minecraft.player.isUsingItem()) {
            playSlosh(minecraft, motions.get(minecraft.player).slosh().sound(minecraft.player.isSprinting()));
        }
    }

    /**
     * Plays the sloshing water to the player who carries the pan.
     *
     * @param minecraft the client
     * @param volume volume, nothing is played for 0
     */
    private static void playSlosh(Minecraft minecraft, float volume) {
        if (volume > 0) {
            RandomSource random = RandomSource.create();
            minecraft.getSoundManager().play(new SimpleSoundInstance(SLOSH_SOUND, SoundSource.PLAYERS, volume,
                    Mth.randomBetween(random, 1.3F, 1.6F), random, false, 0, SoundInstance.Attenuation.NONE,
                    0, 0, 0, true));
        }
    }

    /**
     * Follows a carrier through one tick.
     *
     * @param player the carrier
     * @param last the carrier one tick ago, null if not followed then
     * @return the carrier now, with water at rest for a new carrier or after a teleport
     */
    private static Motion follow(Player player, @Nullable Motion last) {
        Vec3 position = player.position();
        boolean airborne = airborne(player);
        if (last == null || PanSlosh.teleported(last.position(), position)) {
            return new Motion(new PanSlosh(), position, Vec3.ZERO, player.getYRot(), airborne);
        }
        last.slosh().step(PanSlosh.movement(last.position(), position, last.yaw(), player.getYRot(), airborne,
                last.delta(), last.airborne()));
        return new Motion(last.slosh(), position, position.subtract(last.position()), player.getYRot(), airborne);
    }

    /**
     * Tells whether a player jumps or falls.
     *
     * @param player the player
     * @return false on the ground, in water, on a ladder, on a mount and in flight
     */
    private static boolean airborne(Player player) {
        return !player.onGround() && !player.isInWater() && !player.onClimbable() && !player.isPassenger()
                && !player.getAbilities().flying && !player.isFallFlying();
    }
}
