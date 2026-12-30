package de.wirezat.realisticores.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

/** How a pan is held. */
final class PanItemExtensions implements IClientItemExtensions {
    private static final double DIP_BLOCKS = 0.015;

    @Override
    public boolean applyForgeHandTransform(PoseStack pose, LocalPlayer player, HumanoidArm arm, ItemStack pan,
            float partialTick, float equipProcess, float swingProcess) {
        PanMotions.of(player, pan).ifPresent(slosh -> pose.translate(0, -DIP_BLOCKS * slosh.dip(partialTick), 0));
        return false;
    }
}
