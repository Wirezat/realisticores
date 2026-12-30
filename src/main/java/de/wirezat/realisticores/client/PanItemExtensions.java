package de.wirezat.realisticores.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.block.model.ItemTransform;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;

/** How a pan is held. */
final class PanItemExtensions implements IClientItemExtensions {
    private static final double DIP_BLOCKS = 0.015;

    @Override
    public boolean applyForgeHandTransform(PoseStack pose, LocalPlayer player, HumanoidArm arm, ItemStack pan,
            float partialTick, float equipProcess, float swingProcess) {
        InteractionHand hand = arm == player.getMainArm() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        if (washes(player, hand)) {
            holdToWash(pose, arm, pan, PanMotions.angle(player, partialTick), equipProcess);
            return true;
        }
        PanMotions.of(player, pan).ifPresent(slosh -> pose.translate(0, -DIP_BLOCKS * slosh.dip(partialTick), 0));
        return false;
    }

    @Override
    public HumanoidModel.@Nullable ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack pan) {
        return washes(entity, hand) ? PanArmPose.WASH.getValue() : null;
    }

    /**
     * Tells whether an entity washes with the pan in a hand.
     *
     * @param entity the holder of the pan
     * @param hand hand with the pan
     * @return true while the pan is in use
     */
    private static boolean washes(LivingEntity entity, InteractionHand hand) {
        return entity.isUsingItem() && entity.getUsedItemHand() == hand && entity.getUseItemRemainingTicks() > 0;
    }

    /**
     * Holds the pan in front of the player, its front tilted up to them, and circles it.
     *
     * @param pose transform of the hand
     * @param arm the arm with the pan
     * @param pan the pan
     * @param angle angle of the circle in radians
     * @param equipProcess 0 for a raised hand, 1 for a lowered one
     */
    private static void holdToWash(PoseStack pose, HumanoidArm arm, ItemStack pan, double angle, float equipProcess) {
        boolean left = arm == HumanoidArm.LEFT;
        int side = left ? -1 : 1;
        pose.translate(side * 0.08 + 0.04 * Math.cos(angle), -0.22 - 0.025 * Math.sin(angle) - 0.6 * equipProcess,
                -0.75);
        pose.mulPose(Axis.XP.rotationDegrees(-25.0F));

        ItemTransform shown = Minecraft.getInstance().getItemRenderer().getItemModelShaper().getItemModel(pan)
                .getTransforms().getTransform(left ? ItemDisplayContext.FIRST_PERSON_LEFT_HAND
                        : ItemDisplayContext.FIRST_PERSON_RIGHT_HAND);
        float radians = (float) (Math.PI / 180.0);
        pose.mulPose(new Quaternionf().rotationXYZ(shown.rotation.x() * radians, side * shown.rotation.y() * radians,
                side * shown.rotation.z() * radians).conjugate());
        pose.translate(-side * shown.translation.x(), -shown.translation.y(), -shown.translation.z());
    }
}
