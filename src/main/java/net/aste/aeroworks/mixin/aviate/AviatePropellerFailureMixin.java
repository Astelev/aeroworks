package net.aste.aeroworks.mixin.aviate;

import net.aste.aeroworks.failure.FailureSystem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Aviate overrides the Sable default, so inherited failure suppression cannot intercept its thrust. */
@Pseudo
@Mixin(targets="com.cappe.aviate.content.PropellerMountBlockEntity",remap=false)
public abstract class AviatePropellerFailureMixin {
    @Inject(method="getScaledThrust",at=@At("HEAD"),cancellable=true,require=1)
    private void aste_aeroworks$failedThrust(CallbackInfoReturnable<Double> cir) {
        if(FailureSystem.stopped(this))cir.setReturnValue(0d);
    }
}
