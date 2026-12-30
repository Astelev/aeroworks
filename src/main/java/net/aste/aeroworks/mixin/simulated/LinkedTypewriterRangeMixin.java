package net.aste.aeroworks.mixin.simulated;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ryanhcode.sable.ActiveSableCompanion;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.aste.aeroworks.compat.simulated.TypewriterReach;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Position;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "dev.simulated_team.simulated.content.blocks.redstone.linked_typewriter.LinkedTypewriterBlockEntity",
        remap = false)
public abstract class LinkedTypewriterRangeMixin {
    @Inject(method = "playerInRange", at = @At("HEAD"), cancellable = true)
    private static void aeroworks$validatePlayer(Player player, Level level, BlockPos pos,
            CallbackInfoReturnable<Boolean> cir) {
        if (player == null || level == null || player.level() != level) cir.setReturnValue(false);
    }

    @WrapOperation(method = "playerInRange", at = @At(value = "INVOKE",
            target = "Ldev/ryanhcode/sable/ActiveSableCompanion;"
                    + "distanceSquaredWithSubLevels(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/Position;DDD)D"))
    private static double aeroworks$distanceInPlot(ActiveSableCompanion helper, Level level, Position eye,
            double x, double y, double z, Operation<Double> original, Player player, Level interactionLevel,
            BlockPos pos) {
        SubLevel plot = helper.getContaining(level, pos);
        if (plot == null || plot.isRemoved()) return original.call(helper, level, eye, x, y, z);
        Vec3 target = new Vec3(x, y, z);
        Vec3 mountedEye = TypewriterReach.mountedEye(player, plot);
        if (mountedEye != null) {
            var pose = plot.logicalPose();
            return pose.transformPosition(mountedEye).distanceToSqr(pose.transformPosition(target));
        }

        double current = original.call(helper, level, eye, x, y, z);
        if (helper.getTrackingOrVehicleSubLevel(player) != plot || helper.getContaining(level, eye) != null) {
            return current;
        }
        // A rider or player on deck may still be positioned against the preceding physics pose.
        Vec3 previous = plot.lastPose().transformPosition(target);
        return Math.min(current, previous.distanceToSqr(eye.x(), eye.y(), eye.z()));
    }
}
