package net.aste.aeroworks.mixin.aviate;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShearsItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "com.cappe.aviate.network.InteractCableModulePacket", remap = false)
public abstract class AviateWireNodePacketMixin {
    @WrapOperation(method = "lambda$handle$2", at = @At(value = "INVOKE",
            target = "Lcom/cappe/aviate/content/FuelHoseItem;isWireCutter(Lnet/minecraft/world/item/ItemStack;)Z"))
    private boolean aeroworks$keepEmptyNodes(ItemStack held, Operation<Boolean> original) {
        // Let the endpoint handle shears even after its last wire has been removed.
        return !(held.getItem() instanceof ShearsItem) && original.call(held);
    }
}
