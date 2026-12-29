package net.aste.aeroworks.mixin.aviate;

import net.aste.aeroworks.compat.aviate.AviateBearingTrace;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.cappe.aviate.content.SimulatedCableBearingRuntime", remap = false)
public abstract class AviateSimulatedBearingTraceMixin {
    @Inject(method = "drive", at = @At("HEAD"))
    private static void aeroworks$traceDrive(ServerLevel level, @Coerce BlockEntity endpoint, @Coerce BlockEntity swivel,
            CallbackInfo ci) {
        if (AviateBearingTrace.active(endpoint) && ((AviateBearingTrace.Endpoint) endpoint).torsioned()) {
            AviateBearingTrace.attachSwivel(endpoint, swivel);
        }
    }

    @Inject(method = "drive", at = @At("RETURN"))
    private static void aeroworks$tracePose(ServerLevel level, @Coerce BlockEntity endpoint, @Coerce BlockEntity swivel,
            CallbackInfo ci) {
        if (!AviateBearingTrace.active(endpoint)) return;
        var spring = (AviateBearingTrace.Endpoint) endpoint;
        if (spring.torsioned()) {
            ((AviateBearingTrace.Swivel) swivel).aeroworks$tracePose(endpoint, spring.torsionServoOffsetKnown());
        }
        AviateBearingTrace.detachSwivel(endpoint, swivel);
    }
}
