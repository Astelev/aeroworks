package net.aste.aeroworks.mixin.aviate;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.aste.aeroworks.compat.aviate.AviatePropellerSize;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

@Pseudo
@Mixin(targets = "com.cappe.aviate.client.PropellerSwing", remap = false)
public abstract class AviatePropellerSwingMixin {
    @WrapOperation(method = "nearestBlade", at = @At(value = "INVOKE",
            target = "Lcom/cappe/aviate/content/PropellerBlades;clipBlade(Lnet/minecraft/world/phys/Vec3;"
                    + "Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/core/Direction;FIFDD)D"))
    private static double aeroworks$clipEnlargedBlade(Vec3 from, Vec3 to, Vec3 center, Direction facing, float angle,
            int units, float pitch, double noseShift, double rootShift, Operation<Double> original, @Coerce BlockEntity mount) {
        if (!((AviatePropellerSize.Hub) mount).aeroworks$enlargedBlades()) {
            return original.call(from, to, center, facing, angle, units, pitch, noseShift, rootShift);
        }
        Vec3 root = AviatePropellerSize.bladeRoot(center, facing, angle, noseShift, rootShift);
        double inverse = 1.0 / AviatePropellerSize.BLADE_SCALE;
        Vec3 localFrom = AviatePropellerSize.scaleFromRoot(from, root, inverse);
        Vec3 localTo = AviatePropellerSize.scaleFromRoot(to, root, inverse);
        return original.call(localFrom, localTo, center, facing, angle, units, pitch, noseShift, rootShift)
                * AviatePropellerSize.BLADE_SCALE;
    }

    @WrapOperation(method = "worldCorners", at = @At(value = "INVOKE",
            target = "Lcom/cappe/aviate/content/PropellerBlades;bladeCorners(Lnet/minecraft/world/phys/Vec3;"
                    + "Lnet/minecraft/core/Direction;FIFDD)[Lnet/minecraft/world/phys/Vec3;"))
    private static Vec3[] aeroworks$enlargedOutline(Vec3 center, Direction facing, float angle, int units,
            float pitch, double noseShift, double rootShift, Operation<Vec3[]> original, @Coerce BlockEntity mount) {
        Vec3[] corners = original.call(center, facing, angle, units, pitch, noseShift, rootShift);
        if (!((AviatePropellerSize.Hub) mount).aeroworks$enlargedBlades()) return corners;
        Vec3 root = AviatePropellerSize.bladeRoot(center, facing, angle, noseShift, rootShift);
        for (int i = 0; i < corners.length; i++) {
            corners[i] = AviatePropellerSize.scaleFromRoot(corners[i], root, AviatePropellerSize.BLADE_SCALE);
        }
        return corners;
    }
}
