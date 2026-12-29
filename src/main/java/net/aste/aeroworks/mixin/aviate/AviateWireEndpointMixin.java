package net.aste.aeroworks.mixin.aviate;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.aste.aeroworks.compat.aviate.AviateWires;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

@Pseudo
@Mixin(targets = "com.cappe.aviate.content.CableEndpointBlockEntity", remap = false)
public abstract class AviateWireEndpointMixin {
    @WrapOperation(method = "partOneLink", at = @At(value = "INVOKE",
            target = "Lcom/cappe/aviate/content/CableDriveNetwork;settle(Lcom/cappe/aviate/content/CableEndpointBlockEntity;)V"), require = 2)
    private void aeroworks$settleAfterReset(@Coerce BlockEntity endpoint, Operation<Void> original) {
        if (!AviateWires.deferSettle(endpoint)) original.call(endpoint);
    }
}
