package de.wirezat.realisticores.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.block.model.ItemTransform;
import net.minecraft.util.Mth;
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
    private static final double WASH_HEIGHT = -0.10;

    @Override
    public boolean applyForgeHandTransform(PoseStack pose, LocalPlayer player, HumanoidArm arm, ItemStack pan,
            float partialTick, float equipProcess, float swingProcess) {
        InteractionHand hand = arm == player.getMainArm() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        float raise = PanMotions.raise(hand, partialTick);
        PanMotions.of(player, pan).ifPresent(slosh ->
                pose.translate(0, -DIP_BLOCKS * slosh.dip(partialTick) * (1 - raise), 0));
        if (raise == 0) {
            return false;
        }
        holdToWash(pose, arm, pan, PanMotions.raisedAngle(player, partialTick), equipProcess, raise);
        return true;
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
     * Moves the pan from the usual hold to the front of the player, its front tilted up to them, and circles it.
     *
     * @param pose transform of the hand
     * @param arm the arm with the pan
     * @param pan the pan
     * @param angle angle of the circle in radians
     * @param equipProcess 0 for a raised hand, 1 for a lowered one
     * @param raise 0 for the usual hold, 1 for the washing pose
     */
    private static void holdToWash(PoseStack pose, HumanoidArm arm, ItemStack pan, double angle, float equipProcess,
            float raise) {
        boolean left = arm == HumanoidArm.LEFT;
        int side = left ? -1 : 1;
        pose.translate(Mth.lerp(raise, side * 0.56, side * 0.08 + 0.04 * raise * Math.cos(angle)),
                Mth.lerp(raise, -0.52, WASH_HEIGHT - 0.025 * raise * Math.sin(angle)) - 0.6 * equipProcess,
                Mth.lerp(raise, -0.72, -0.75));

        ItemTransform shown = Minecraft.getInstance().getItemRenderer().getItemModelShaper().getItemModel(pan)
                .getTransforms().getTransform(left ? ItemDisplayContext.FIRST_PERSON_LEFT_HAND
                        : ItemDisplayContext.FIRST_PERSON_RIGHT_HAND);
        float radians = (float) (Math.PI / 180.0);
        Quaternionf facing = Axis.XP.rotationDegrees(-25.0F).mul(new Quaternionf().rotationXYZ(
                shown.rotation.x() * radians, side * shown.rotation.y() * radians,
                side * shown.rotation.z() * radians).conjugate());
        pose.mulPose(new Quaternionf().slerp(facing, raise));
        pose.translate(-side * shown.translation.x() * raise, -shown.translation.y() * raise,
                -shown.translation.z() * raise);
    }
}
