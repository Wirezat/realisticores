package de.wirezat.realisticores.impact;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** A stellarite ore that explodes when mined without silk touch. */
public class StellariteOreBlock extends DropExperienceBlock {
    private static final float EXPLOSION_RADIUS = 3.0F;

    /**
     * Creates the block.
     *
     * @param xp experience dropped when mined without silk touch
     * @param properties block properties
     */
    public StellariteOreBlock(IntProvider xp, Properties properties) {
        super(xp, properties);
    }

    /**
     * Tells whether mining with a tool sets the ore off.
     *
     * @param tool the mining tool
     * @param registries registries that hold the silk touch enchantment
     * @return true if the tool has no silk touch
     */
    public static boolean explodes(ItemStack tool, HolderLookup.Provider registries) {
        return tool.getEnchantmentLevel(registries.lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(Enchantments.SILK_TOUCH)) == 0;
    }

    @Override
    public void playerDestroy(Level level, Player player, BlockPos pos, BlockState state,
            @Nullable BlockEntity blockEntity, ItemStack tool) {
        if (!level.isClientSide() && explodes(tool, level.registryAccess())) {
            level.explode(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, EXPLOSION_RADIUS,
                    Level.ExplosionInteraction.NONE);
        }
        super.playerDestroy(level, player, pos, state, blockEntity, tool);
    }
}
