package de.wirezat.realisticores.casting;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.FluidType;

/** Type of a molten metal, in which everything moves as in lava. */
final class MoltenFluidType extends FluidType {
    /**
     * Creates the type.
     *
     * @param descriptionId translation key of the liquid
     */
    MoltenFluidType(String descriptionId) {
        super(Properties.create().descriptionId(descriptionId).canSwim(false).canDrown(false)
                .pathType(PathType.LAVA).adjacentPathType(null)
                .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL_LAVA)
                .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY_LAVA)
                .lightLevel(15).density(3000).viscosity(6000).temperature(1300));
    }

    @Override
    public double motionScale(Entity entity) {
        return NeoForgeMod.LAVA_TYPE.value().motionScale(entity);
    }

    @Override
    public void setItemMovement(ItemEntity entity) {
        NeoForgeMod.LAVA_TYPE.value().setItemMovement(entity);
    }

    @Override
    public boolean move(FluidState state, LivingEntity entity, Vec3 movement, double gravity) {
        double before = entity.getY();
        entity.moveRelative(0.02F, movement);
        entity.move(MoverType.SELF, entity.getDeltaMovement());
        Vec3 speed = entity.getDeltaMovement().scale(0.5).add(0, -gravity / 4, 0);
        boolean climbs = entity.horizontalCollision
                && entity.isFree(speed.x, speed.y + 0.6 - entity.getY() + before, speed.z);
        entity.setDeltaMovement(climbs ? new Vec3(speed.x, 0.3, speed.z) : speed);
        return true;
    }
}
