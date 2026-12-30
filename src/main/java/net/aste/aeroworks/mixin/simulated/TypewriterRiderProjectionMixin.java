package net.aste.aeroworks.mixin.simulated;

import dev.ryanhcode.sable.mixinhelpers.entity.entity_riding_sub_level_vehicle.EntityRidingSubLevelVehicleHelper;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.aste.aeroworks.compat.simulated.TypewriterReach;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = EntityRidingSubLevelVehicleHelper.class, remap = false)
public abstract class TypewriterRiderProjectionMixin {
    @Inject(method = "kickRidingEntity(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;"
            + "Ldev/ryanhcode/sable/sublevel/SubLevel;)Lnet/minecraft/world/phys/Vec3;", at = @At("HEAD"))
    private static void aeroworks$recordMountedEye(Entity entity, Vec3 feet, SubLevel plot,
            CallbackInfoReturnable<Vec3> cir) {
        if (entity instanceof Player player) TypewriterReach.recordMountedEye(player, feet, plot);
    }
}
