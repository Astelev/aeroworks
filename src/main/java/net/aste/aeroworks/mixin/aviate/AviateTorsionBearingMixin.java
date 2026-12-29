package net.aste.aeroworks.mixin.aviate;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.cappe.aviate.content.CableEndpointBlockEntity", remap = false)
public abstract class AviateTorsionBearingMixin {
    @Unique private static final float MINIMUM_TORSION_RPM = 16.0f;
    @Unique private int aeroworks$lastPoweredCommand;

    @Shadow public abstract void tickBearingControls();
    @Shadow public abstract boolean torsioned();
    @Shadow public abstract boolean bearingPaused();
    @Shadow public abstract int torsionAngle();
    @Shadow public abstract int linkStrength(int index);

    @Inject(method = "stepTorsionHeading", at = @At("HEAD"))
    private void aeroworks$readLinkBeforeMoving(CallbackInfoReturnable<Float> cir) {
        if (((BlockEntity) (Object) this).getLevel() instanceof ServerLevel) tickBearingControls();
    }

    @ModifyExpressionValue(method = "stepTorsionHeading", at = @At(value = "INVOKE", ordinal = 0,
            target = "Ljava/lang/Math;abs(F)F"))
    private float aeroworks$minimumTorsionRate(float driveRpm) {
        // The native angle/range clamp still applies. An unpowered or stalled drive stays stopped.
        return driveRpm > 0.001f ? Math.max(MINIMUM_TORSION_RPM, driveRpm) : driveRpm;
    }

    @Inject(method = "feedRose", at = @At("RETURN"), cancellable = true)
    private void aeroworks$startOnLinkCommand(boolean moving, CallbackInfoReturnable<Boolean> cir) {
        int command = moving && torsioned() && torsionAngle() > 0
                ? Integer.compare(linkStrength(1), linkStrength(0)) : 0;
        // A newly available bearing can receive a Link command while its cable is already moving.
        // Consume each direction once so holding a signal cannot undo a manual disassembly.
        if (command != 0 && command != aeroworks$lastPoweredCommand && !bearingPaused()) {
            cir.setReturnValue(true);
        }
        aeroworks$lastPoweredCommand = command;
    }
}
