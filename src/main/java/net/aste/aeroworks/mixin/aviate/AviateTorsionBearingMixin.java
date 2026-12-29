package net.aste.aeroworks.mixin.aviate;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.aste.aeroworks.compat.aviate.AviateBearingTrace;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.cappe.aviate.content.CableEndpointBlockEntity", remap = false)
public abstract class AviateTorsionBearingMixin implements AviateBearingTrace.Endpoint {
    @Shadow private float torsionHeading;
    @Shadow public abstract void tickBearingControls();
    @Shadow public abstract boolean torsioned();
    @Shadow public abstract boolean simulatedBearing();
    @Shadow public abstract int linkStrength(int index);
    @Shadow public abstract float cableDriveSpeed();
    @Shadow public abstract int torsionAngle();
    @Shadow public abstract boolean bearingPaused();
    @Shadow public abstract boolean torsionServoOffsetKnown();
    @Shadow private void syncNumbers() { throw new AssertionError(); }

    @Unique private static final String TORSION_HEADING = "AeroWorksTorsionHeading";
    @Unique private float aeroworks$pendingHeading = Float.NaN;

    @WrapMethod(method = "stepTorsionHeading")
    private float aeroworks$syncSpringMovement(Operation<Float> original) {
        BlockEntity endpoint = (BlockEntity) (Object) this;
        Level level = endpoint.getLevel();
        if (level instanceof ServerLevel) {
            tickBearingControls();
            float previous = torsionHeading;
            float heading = original.call();
            if (heading != previous && !simulatedBearing()) syncNumbers();
            if (AviateBearingTrace.active(endpoint)) {
                AviateBearingTrace.springTarget(endpoint, previous, heading, torsionAngle());
            }
            return heading;
        }
        if (level != null && level.isClientSide && Float.isFinite(aeroworks$pendingHeading)) {
            // Apply this server step once, then resume native prediction between updates.
            torsionHeading = aeroworks$pendingHeading;
            aeroworks$pendingHeading = Float.NaN;
            return torsionHeading;
        }
        return original.call();
    }

    @Inject(method = "tickBearingControls", at = @At("TAIL"))
    private void aeroworks$traceLinks(CallbackInfo ci) {
        BlockEntity endpoint = (BlockEntity) (Object) this;
        if (torsioned() && AviateBearingTrace.active(endpoint)) {
            AviateBearingTrace.input(endpoint, simulatedBearing(), linkStrength(0), linkStrength(1), linkStrength(2),
                    cableDriveSpeed(), bearingPaused());
        }
    }

    @Inject(method = "setTorsioned", at = @At("RETURN"))
    private void aeroworks$traceSpring(boolean installed, CallbackInfo ci) {
        BlockEntity endpoint = (BlockEntity) (Object) this;
        if (AviateBearingTrace.active(endpoint)) {
            AviateBearingTrace.spring(endpoint, torsioned(), simulatedBearing());
        }
    }

    @Inject(method = "writeClientNumbers", at = @At("TAIL"))
    private void aeroworks$includeSpringHeading(CompoundTag tag, CallbackInfo ci) {
        if (torsioned() && !simulatedBearing()) tag.putFloat(TORSION_HEADING, torsionHeading);
    }

    @Inject(method = "applyClientNumbers", at = @At("TAIL"))
    private void aeroworks$receiveSpringHeading(CompoundTag tag, CallbackInfo ci) {
        if (tag.contains(TORSION_HEADING, CompoundTag.TAG_FLOAT)) {
            aeroworks$pendingHeading = tag.getFloat(TORSION_HEADING);
        }
    }

    @Inject(method = "read", at = @At("TAIL"))
    private void aeroworks$preferNewerSnapshot(CompoundTag tag, HolderLookup.Provider registries,
            boolean clientPacket, CallbackInfo ci) {
        // A full Aviate snapshot already contains the authoritative heading.
        aeroworks$pendingHeading = Float.NaN;
    }
}
