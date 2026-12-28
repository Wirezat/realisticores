package de.wirezat.realisticores.mixin;

import de.wirezat.realisticores.ModItems;
import de.wirezat.realisticores.forge.Forging;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Lets the natural diamond repair like the synthetic one and forged items be taken without experience. */
@Mixin(AnvilMenu.class)
public abstract class AnvilMenuMixin {
    /**
     * Presents a natural diamond as a synthetic one to the repair check.
     *
     * @param repair stack in the repair slot
     * @return a synthetic diamond for a natural one, else the stack itself
     */
    @ModifyArg(method = "createResult", index = 1, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/Item;isValidRepairItem(Lnet/minecraft/world/item/ItemStack;"
                    + "Lnet/minecraft/world/item/ItemStack;)Z"))
    private ItemStack realisticores$repairWithNaturalDiamond(ItemStack repair) {
        return repair.is(ModItems.NATURAL_DIAMOND.get()) ? new ItemStack(Items.DIAMOND) : repair;
    }

    /**
     * Lets the player take a forged stack although it costs no levels.
     *
     * @param player the player at the anvil
     * @param hasStack true if the result slot holds a stack
     * @param result whether the result may be taken
     */
    @Inject(method = "mayPickup", at = @At("HEAD"), cancellable = true)
    private void realisticores$takeForgedItems(Player player, boolean hasStack,
            CallbackInfoReturnable<Boolean> result) {
        AnvilMenu menu = (AnvilMenu) (Object) this;
        if (hasStack && menu.getCost() == 0
                && !Forging.resultFor(menu.getSlot(0).getItem(), menu.getSlot(1).getItem()).isEmpty()) {
            result.setReturnValue(true);
        }
    }
}
