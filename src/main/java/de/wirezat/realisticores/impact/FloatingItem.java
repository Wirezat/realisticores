package de.wirezat.realisticores.impact;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** An item that hovers in the air as an item entity instead of falling. */
public class FloatingItem extends Item {
    /**
     * Creates the item.
     *
     * @param properties item properties
     */
    public FloatingItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean hasCustomEntity(ItemStack stack) {
        return true;
    }

    @Nullable
    @Override
    public Entity createEntity(Level level, Entity location, ItemStack stack) {
        ItemEntity floating = new ItemEntity(level, location.getX(), location.getY(), location.getZ(), stack,
                location.getDeltaMovement().x, 0.0, location.getDeltaMovement().z);
        floating.setNoGravity(true);
        floating.setDefaultPickUpDelay();
        return floating;
    }
}
