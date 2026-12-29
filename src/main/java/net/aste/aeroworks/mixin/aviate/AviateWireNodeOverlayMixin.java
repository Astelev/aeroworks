package net.aste.aeroworks.mixin.aviate;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShearsItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "com.cappe.aviate.client.CableOverlay", remap = false)
public abstract class AviateWireNodeOverlayMixin {
    @WrapOperation(method = "onInteraction", at = @At(value = "INVOKE", ordinal = 1,
            target = "Lcom/cappe/aviate/content/WireType;isWire(Lnet/minecraft/world/item/ItemStack;)Z"))
    private static boolean aeroworks$addressNodeWithShears(ItemStack held, Operation<Boolean> original) {
        return held.getItem() instanceof ShearsItem || original.call(held);
    }
}
