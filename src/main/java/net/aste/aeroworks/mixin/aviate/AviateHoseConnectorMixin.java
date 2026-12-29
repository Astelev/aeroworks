package net.aste.aeroworks.mixin.aviate;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import java.util.Optional;
import java.util.UUID;
import net.aste.aeroworks.compat.aviate.AviateHoses;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.cappe.aviate.content.HoseConnectorBlockEntity", remap = false)
public abstract class AviateHoseConnectorMixin {
    @Unique private static final String FIND_END = "Lcom/cappe/aviate/content/VirtualHoseConnectors;"
            + "findEnd(Lnet/minecraft/world/level/Level;Ljava/util/UUID;Lnet/minecraft/core/BlockPos;)"
            + "Lcom/cappe/aviate/content/HoseConnectorBlockEntity;";
    @Unique private static final String FIND_LINKED = "Lcom/cappe/aviate/content/VirtualHoseConnectors;"
            + "findLinked(Lcom/cappe/aviate/content/HoseConnectorBlockEntity;"
            + "Lcom/cappe/aviate/content/HoseConnectorBlockEntity$HoseLink;)"
            + "Lcom/cappe/aviate/content/HoseConnectorBlockEntity;";
    @Unique private static final int MISSING_PEER_GRACE_TICKS = 40;
    @Unique private Object[] aeroworks$missingLinks;
    @Unique private long[] aeroworks$missingSince;
    @Unique private long[] aeroworks$lastMissingTick;

    @Shadow public abstract ItemStack detach(int port);
    @Shadow public abstract boolean isVirtualAttachment();

    @Inject(method = "syncLink", at = @At("TAIL"))
    private void aeroworks$queueVirtualLinkUpdate(CallbackInfo ci) {
        BlockEntity connector = (BlockEntity) (Object) this;
        if (isVirtualAttachment() && connector.getLevel() instanceof ServerLevel server) {
            AviateHoses.queueVirtualUpdate(server);
        }
    }

    @Inject(method = "detach", at = @At("HEAD"))
    private void aeroworks$findPeerBeforeClearingLink(int port, CallbackInfoReturnable<ItemStack> cir,
            @Share("hosePeer") LocalRef<BlockEntity> peer) {
        // Aviate verifies reciprocity by looking at both ends, so resolve the peer while both links still exist.
        peer.set(AviateHoses.peer((BlockEntity) (Object) this, port));
    }

    @Coerce
    @WrapOperation(method = "detach", at = @At(value = "INVOKE", target = FIND_END))
    private BlockEntity aeroworks$detachResolvedPeer(Level level, UUID space, BlockPos pos,
            Operation<BlockEntity> original, @Share("hosePeer") LocalRef<BlockEntity> peer) {
        return peer.get();
    }

    @Coerce
    @WrapOperation(method = {"rayHitsHose", "brushHose"}, at = @At(value = "INVOKE", target = FIND_END))
    private BlockEntity aeroworks$findPeerForTool(Level level, UUID space, BlockPos pos,
            Operation<BlockEntity> original, Player player, int port) {
        return AviateHoses.peer((BlockEntity) (Object) this, port);
    }

    @WrapOperation(method = "rayHitsHose", at = @At(value = "INVOKE",
            target = "Lcom/cappe/aviate/content/HoseGeometry;worldPort(Lcom/cappe/aviate/content/HoseConnectorBlockEntity;"
                    + "ILjava/util/UUID;)Ljava/util/Optional;"), require = 2)
    private Optional<Vec3> aeroworks$projectResolvedPort(@Coerce BlockEntity connector, int port, UUID storedSpace,
            Operation<Optional<Vec3>> original) {
        // A reciprocal peer has been resolved. Let Aviate project it from its current space.
        return original.call(connector, port, null);
    }

    @WrapOperation(method = "rayHitsHose", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;getEyePosition()Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 aeroworks$worldEye(Player player, Operation<Vec3> original) {
        return AviateHoses.eye(player);
    }

    @WrapOperation(method = "rayHitsHose", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;getViewVector(F)Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 aeroworks$worldLook(Player player, float partialTick, Operation<Vec3> original) {
        return AviateHoses.direction(player, partialTick);
    }

    @Coerce
    @WrapOperation(method = "tickLink", at = @At(value = "INVOKE", target = FIND_LINKED))
    private BlockEntity aeroworks$clearOrphanedLink(@Coerce BlockEntity connector, @Coerce Object link,
            Operation<BlockEntity> original, int port) {
        BlockEntity peer = original.call(connector, link);
        Level level = connector.getLevel();
        if (peer != null || level == null || !AviateHoses.peerChunkLoaded(level, link)) {
            if (aeroworks$missingLinks != null) aeroworks$missingLinks[port] = null;
            return peer;
        }
        if (aeroworks$missingLinks == null) {
            aeroworks$missingLinks = new Object[8];
            aeroworks$missingSince = new long[8];
            aeroworks$lastMissingTick = new long[8];
        }
        long now = level.getGameTime();
        if (aeroworks$missingLinks[port] != link || now - aeroworks$lastMissingTick[port] > 1) {
            aeroworks$missingLinks[port] = link;
            aeroworks$missingSince[port] = now;
        } else if (now - aeroworks$missingSince[port] >= MISSING_PEER_GRACE_TICKS) {
            aeroworks$missingLinks[port] = null;
            // A one-sided record may survive an earlier cut. Clear it without paying out a second item.
            detach(port);
        }
        aeroworks$lastMissingTick[port] = now;
        return null;
    }
}
