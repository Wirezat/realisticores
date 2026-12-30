package de.wirezat.realisticores.smelter;

import de.wirezat.realisticores.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.cauldron.CauldronInteraction;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;

/** Quenches slag into sand in a water cauldron. */
public final class SlagQuenching {
    private SlagQuenching() {
    }

    /** Lets water cauldrons accept slag. */
    public static void register() {
        CauldronInteraction.WATER.map().put(ModItems.SLAG.get(), SlagQuenching::quench);
    }

    /**
     * Turns one slag in the hand into one sand and leaves the water as it is.
     *
     * @param state the water cauldron
     * @param level the world
     * @param pos position of the cauldron
     * @param player the player who quenches
     * @param hand hand with the slag
     * @param slag the held slag
     * @return success on both sides
     */
    private static ItemInteractionResult quench(BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, ItemStack slag) {
        if (!level.isClientSide) {
            player.awardStat(Stats.ITEM_USED.get(slag.getItem()));
            player.setItemInHand(hand, ItemUtils.createFilledResult(slag, player, new ItemStack(Items.SAND), false));
            level.levelEvent(LevelEvent.LAVA_FIZZ, pos, 0);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }
}
