package net.aste.aeroworks.mixin.aviate;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.aste.aeroworks.compat.aviate.AviateWires;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

@Pseudo
@Mixin(targets = "com.cappe.aviate.network.DisconnectCablePacket", remap = false)
public abstract class AviateWireDisconnectMixin {
    @WrapOperation(method = "lambda$handle$2", at = @At(value = "INVOKE",
            target = "Lcom/cappe/aviate/content/CableEndpointBlockEntity;disconnectTo(Lcom/cappe/aviate/content/CableEndpointBlockEntity;Lnet/minecraft/world/entity/player/Player;)Z"))
    private boolean aeroworks$resetDriveNetwork(@Coerce BlockEntity from, @Coerce BlockEntity to,
            Player player, Operation<Boolean> original) {
        if (player.isShiftKeyDown() && player.getMainHandItem().getItem() instanceof ShearsItem) {
            return AviateWires.reset(from, to, player);
        }
        return original.call(from, to, player);
    }
}
