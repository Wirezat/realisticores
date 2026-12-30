package de.wirezat.realisticores.client;

import de.wirezat.realisticores.ClientConfig;
import de.wirezat.realisticores.RealisticOres;
import de.wirezat.realisticores.indicator.PanItem;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.jetbrains.annotations.Nullable;

/** Follows the players who carry a pan and moves the water in it. */
@EventBusSubscriber(modid = RealisticOres.MOD_ID, value = Dist.CLIENT)
public final class PanMotions {
    private static final Predicate<ItemStack> PAN = stack -> stack.getItem() instanceof PanItem;

    private static Map<Player, Motion> motions = Map.of();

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
        Map<Player, Motion> next = new HashMap<>();
        if (minecraft.level != null && ClientConfig.PAN_ANIMATION.get()) {
            for (Player player : minecraft.level.players()) {
                if (player == minecraft.player ? player.getInventory().contains(PAN) : player.isHolding(PAN)) {
                    next.put(player, follow(player, motions.get(player)));
                }
            }
        }
        motions = next;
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
