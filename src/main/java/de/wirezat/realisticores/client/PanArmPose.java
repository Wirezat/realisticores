package de.wirezat.realisticores.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.fml.common.asm.enumextension.EnumProxy;
import net.neoforged.neoforge.client.IArmPoseTransformer;

/** Arm of a player who washes with a pan, as others see it. */
public final class PanArmPose {
    /** The pose added by {@code META-INF/enumextensions.json}. */
    public static final EnumProxy<HumanoidModel.ArmPose> WASH = new EnumProxy<>(HumanoidModel.ArmPose.class, false,
            (IArmPoseTransformer) PanArmPose::apply);

    private PanArmPose() {
    }

    /**
     * Holds the arm to the front and circles it.
     *
     * @param model the player model
     * @param entity the washing player
     * @param arm the arm with the pan
     */
    private static void apply(HumanoidModel<?> model, LivingEntity entity, HumanoidArm arm) {
        boolean right = arm == HumanoidArm.RIGHT;
        double angle = PanMotions.angle(entity,
                Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true));
        ModelPart part = right ? model.rightArm : model.leftArm;
        part.xRot = (float) (-1.2 + 0.08 * Math.sin(angle));
        part.yRot = (float) ((right ? -0.25 : 0.25) + 0.08 * Math.cos(angle));
    }
}
