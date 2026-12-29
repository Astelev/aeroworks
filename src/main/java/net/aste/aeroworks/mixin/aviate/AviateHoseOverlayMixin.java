package net.aste.aeroworks.mixin.aviate;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.aste.aeroworks.compat.aviate.AviateHoses;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "com.cappe.aviate.client.HosePortOverlay", remap = false)
public abstract class AviateHoseOverlayMixin {
    @WrapOperation(method = "onRenderLevel", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;getEyePosition(F)Lnet/minecraft/world/phys/Vec3;"), require = 2)
    private static Vec3 aeroworks$displayEye(LocalPlayer player, float partialTick, Operation<Vec3> original) {
        return AviateHoses.displayEye(player, partialTick);
    }

    @WrapOperation(method = "onRenderLevel", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;getViewVector(F)Lnet/minecraft/world/phys/Vec3;"), require = 3)
    private static Vec3 aeroworks$displayLook(LocalPlayer player, float partialTick, Operation<Vec3> original) {
        return AviateHoses.direction(player, partialTick);
    }
}
