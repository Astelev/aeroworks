package net.aste.aeroworks.mixin.aviate;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.ArrayList;
import net.aste.aeroworks.compat.aviate.AviateWires;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.cappe.aviate.content.WireItem", remap = false)
public abstract class AviateWireRouteMixin {
    @WrapOperation(method = "complete", at = @At(value = "INVOKE",
            target = "Lcom/cappe/aviate/content/CableEndpointBlockEntity;yieldConnections(Lnet/minecraft/world/entity/player/Player;)V"), require = 2)
    private static void aeroworks$skipBlanketRemoval(@Coerce BlockEntity endpoint, Player player,
            Operation<Void> original, Level level, Player routePlayer, ItemStack wire) {
        if (!AviateWires.isDriveWire(wire)) original.call(endpoint, player);
    }

    @Inject(method = "complete", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/world/item/ItemStack;copyWithCount(I)Lnet/minecraft/world/item/ItemStack;"))
    private static void aeroworks$retainRouteSegments(Level level, Player player, ItemStack wire,
            CallbackInfoReturnable<Boolean> cir,
            @Local(index = 4) ArrayList<?> endpoints) {
        if (AviateWires.isDriveWire(wire)) AviateWires.replaceOldConnections(endpoints, player);
    }
}
