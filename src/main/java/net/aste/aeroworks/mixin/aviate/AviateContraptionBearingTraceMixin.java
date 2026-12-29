package net.aste.aeroworks.mixin.aviate;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.aste.aeroworks.compat.aviate.AviateBearingTrace;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

@Pseudo
@Mixin(targets = "com.cappe.aviate.content.VirtualCableBearingRuntime", remap = false)
public abstract class AviateContraptionBearingTraceMixin {
    @WrapOperation(method = "driveEntity", at = @At(value = "INVOKE",
            target = "Lcom/cappe/aviate/content/CableEndpointBlockEntity;stepTorsionHeading()F"))
    private static float aeroworks$associateContraption(@Coerce BlockEntity endpoint, Operation<Float> original,
            @Coerce Entity contraption, BlockPos controllerPos) {
        AviateBearingTrace.attachContraption(endpoint, contraption);
        return original.call(endpoint);
    }

    @WrapOperation(method = "driveEntity", at = @At(value = "INVOKE",
            target = "Lcom/simibubi/create/content/contraptions/ControlledContraptionEntity;setAngle(F)V"))
    private static void aeroworks$traceContraptionAngle(@Coerce Entity contraption, float angle,
            Operation<Void> original) {
        original.call(contraption, angle);
        AviateBearingTrace.contraptionAngle(contraption, angle);
    }
}
