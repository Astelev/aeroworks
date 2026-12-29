package net.aste.aeroworks.mixin.aviate;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.aste.aeroworks.compat.aviate.AviateHoses;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.cappe.aviate.content.VirtualHoseConnectors", remap = false)
public abstract class AviateVirtualHosesMixin {
    @Shadow
    private static void sync(ServerLevel level) {
        throw new AssertionError();
    }

    @Inject(method = "onLevelTick", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lcom/cappe/aviate/content/VirtualHoseConnectors$Index;"
                    + "remove(Lcom/cappe/aviate/content/VirtualHoseConnectors$Key;)V"))
    private static void aeroworks$syncRemovedHost(LevelTickEvent.Post event, CallbackInfo ci) {
        // An empty hosted connector has no link whose removal would trigger a client update.
        AviateHoses.queueVirtualUpdate((ServerLevel) event.getLevel());
    }

    @Inject(method = "onLevelTick", at = @At("RETURN"))
    private static void aeroworks$flushVirtualLinks(LevelTickEvent.Post event, CallbackInfo ci) {
        if (event.getLevel() instanceof ServerLevel server && AviateHoses.hasVirtualUpdate(server)) {
            sync(server);
        }
    }

    @Inject(method = "sync", at = @At("TAIL"))
    private static void aeroworks$completeVirtualLinks(ServerLevel level, CallbackInfo ci) {
        AviateHoses.completeVirtualUpdate(level);
    }

    @WrapOperation(method = "snapshot", at = @At(value = "INVOKE",
            target = "Lcom/cappe/aviate/content/VirtualHoseConnectors$Data;"
                    + "save(Lnet/minecraft/nbt/CompoundTag;Lnet/minecraft/core/HolderLookup$Provider;)Lnet/minecraft/nbt/CompoundTag;"))
    private static CompoundTag aeroworks$persistSyncedConnectors(@Coerce SavedData data, CompoundTag tag,
            HolderLookup.Provider registries, Operation<CompoundTag> original, ServerLevel level) {
        CompoundTag snapshot = original.call(data, tag, registries);
        if (AviateHoses.hasVirtualUpdate(level)) data.setDirty();
        return snapshot;
    }

    @WrapOperation(method = "restore", at = @At(value = "INVOKE",
            target = "Lcom/cappe/aviate/content/HoseConnectorBlockEntity;"
                    + "importVirtual(Lnet/minecraft/nbt/CompoundTag;Lnet/minecraft/core/HolderLookup$Provider;)V"))
    private static void aeroworks$publishRestoredLinks(@Coerce BlockEntity connector, CompoundTag tag,
            HolderLookup.Provider registries, Operation<Void> original) {
        original.call(connector, tag, registries);
        connector.setChanged();
        var state = connector.getBlockState();
        connector.getLevel().sendBlockUpdated(connector.getBlockPos(), state, state, 3);
    }
}
