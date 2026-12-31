package net.aste.aeroworks.mixin.aviate.pondus;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.aste.aeroworks.compat.aviate.PondusWingFuel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "org.fractalinteractive.ci.pondus_inventory_fi.listener.InventoryChangeListener", remap = false)
public abstract class WingCopycatUpdateMixin {
    @WrapOperation(method = "onInventoryChanged", at = @At(value = "INVOKE",
            target = "Lorg/fractalinteractive/ci/pondus_inventory_fi/mass/CopycatMassHelper;getCopycatMass("
                    + "Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;"
                    + "Lnet/minecraft/world/level/block/state/BlockState;)D"))
    private static double aeroworks$updateWingMass(BlockGetter level, BlockPos pos, BlockState state,
            Operation<Double> original, ServerSubLevel body, BlockPos changedPos, BlockEntity entity) {
        double mass = original.call(level, pos, state);
        return PondusWingFuel.isCopycatWing(entity) ? mass + PondusWingFuel.inventoryMass(entity, state) : mass;
    }
}
