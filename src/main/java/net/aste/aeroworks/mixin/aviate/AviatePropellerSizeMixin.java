package net.aste.aeroworks.mixin.aviate;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import java.util.List;
import net.aste.aeroworks.compat.aviate.AviatePropellerSize;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.cappe.aviate.content.PropellerMountBlockEntity", remap = false)
public abstract class AviatePropellerSizeMixin implements AviatePropellerSize.Hub {
    @Unique private static final String BLADE_SIZE = "AeroWorksEnlargedBlades";
    @Unique private boolean aeroworks$enlargedBlades;

    @Shadow public abstract boolean large();
    @Shadow public abstract int bladeCount();
    @Shadow public abstract int frontBladeCount();
    @Shadow public abstract int maxBlades();
    @Shadow public abstract float getRadius();
    @Shadow private void refreshKinetics() { throw new AssertionError(); }

    @Override
    public boolean aeroworks$enlargedBlades() {
        return aeroworks$enlargedBlades;
    }

    @Override
    public boolean aeroworks$toggleBladeSize() {
        if (!aeroworks$enlargedBlades && !aeroworks$fitsEnlarged()) return false;
        aeroworks$enlargedBlades = !aeroworks$enlargedBlades;
        refreshKinetics();
        return true;
    }

    @Unique
    private boolean aeroworks$fitsEnlarged() {
        int max = AviatePropellerSize.enlargedLimit(large());
        return bladeCount() <= max && frontBladeCount() <= max;
    }

    @ModifyReturnValue(method = "maxBlades", at = @At("RETURN"))
    private int aeroworks$capBlades(int nativeLimit) {
        return aeroworks$enlargedBlades ? Math.min(nativeLimit, AviatePropellerSize.enlargedLimit(large())) : nativeLimit;
    }

    @ModifyReturnValue(method = "totalThrust", at = @At("RETURN"))
    private double aeroworks$enlargedThrust(double thrust) {
        return aeroworks$enlargedBlades ? thrust * AviatePropellerSize.THRUST_MULTIPLIER : thrust;
    }

    @ModifyReturnValue(method = "getConfigAirflow", at = @At("RETURN"))
    private double aeroworks$slowerAirflow(double airflow) {
        return aeroworks$enlargedBlades ? airflow * AviatePropellerSize.AIRFLOW_MULTIPLIER : airflow;
    }

    @ModifyExpressionValue(method = "calculateStressApplied", at = @At(value = "INVOKE",
            target = "Lcom/cappe/aviate/content/PropellerAerodynamics;stressPerBlade(ID)D"), require = 2)
    private double aeroworks$enlargedStress(double stress) {
        return aeroworks$enlargedBlades ? stress * AviatePropellerSize.STRESS_MULTIPLIER : stress;
    }

    @ModifyExpressionValue(method = "getRadius", at = @At(value = "INVOKE",
            target = "Lcom/cappe/aviate/content/PropellerGeometry;tipReach(I)F"))
    private float aeroworks$enlargedRadius(float radius) {
        return aeroworks$enlargedBlades ? AviatePropellerSize.enlargedReach(radius) : radius;
    }

    @ModifyExpressionValue(method = "singleBladeOffset", at = @At(value = "INVOKE",
            target = "Lcom/cappe/aviate/content/PropellerGeometry;midReach(I)F"))
    private float aeroworks$enlargedLever(float arm) {
        return aeroworks$enlargedBlades ? AviatePropellerSize.enlargedReach(arm) : arm;
    }

    @ModifyReturnValue(method = "createRenderBoundingBox", at = @At("RETURN"))
    private AABB aeroworks$enlargedBounds(AABB bounds) {
        if (!aeroworks$enlargedBlades) return bounds;
        var pos = ((BlockEntity) (Object) this).getBlockPos();
        return bounds.minmax(new AABB(pos).inflate(getRadius()));
    }

    @Inject(method = "writeBlades", at = @At("TAIL"))
    private void aeroworks$saveSize(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        tag.putBoolean(BLADE_SIZE, aeroworks$enlargedBlades);
    }

    @Inject(method = "read", at = @At(value = "INVOKE",
            target = "Lcom/cappe/aviate/content/PropellerMountBlockEntity;refreshParticleDisc()V"))
    private void aeroworks$loadSize(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket, CallbackInfo ci) {
        aeroworks$enlargedBlades = tag.getBoolean(BLADE_SIZE) && aeroworks$fitsEnlarged();
    }

    @Inject(method = "addToGoggleTooltip", at = @At("RETURN"))
    private void aeroworks$showBladeSize(List<Component> tooltip, boolean sneaking, CallbackInfoReturnable<Boolean> cir) {
        tooltip.add(aeroworks$enlargedBlades
                ? Component.translatable("aste_aeroworks.aviate.blades.enlarged", maxBlades())
                : Component.translatable("aste_aeroworks.aviate.blades.standard"));
        if (sneaking) tooltip.add(Component.translatable("aste_aeroworks.aviate.blades.hint"));
    }
}
