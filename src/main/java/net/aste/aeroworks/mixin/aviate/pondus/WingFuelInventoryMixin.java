package net.aste.aeroworks.mixin.aviate.pondus;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.aste.aeroworks.compat.aviate.PondusWingFuel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.BlockCapability;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "org.fractalinteractive.ci.pondus_inventory_fi.mass.InventoryMassCalculator", remap = false)
public abstract class WingFuelInventoryMixin {
    @Inject(method = "hasInventory", at = @At("HEAD"), cancellable = true)
    private static void aeroworks$trackWingTank(BlockEntity entity, CallbackInfoReturnable<Boolean> cir) {
        // Keep tracking an emptied or removed tank long enough for Pondus to subtract its previous mass.
        if (entity instanceof PondusWingFuel.Wing) cir.setReturnValue(true);
    }

    @WrapOperation(method = "calculateFluidMass", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;getCapability(Lnet/neoforged/neoforge/capabilities/BlockCapability;"
                    + "Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;"
                    + "Lnet/minecraft/world/level/block/entity/BlockEntity;Ljava/lang/Object;)Ljava/lang/Object;"))
    private static Object aeroworks$readOnlyThisWing(Level level, BlockCapability<?, ?> capability, BlockPos pos,
            BlockState state, BlockEntity entity, Object side, Operation<Object> original) {
        if (entity instanceof PondusWingFuel.Wing wing) return wing.isFuelTank() ? wing.aeroworks$localFuelTank() : null;
        return original.call(level, capability, pos, state, entity, side);
    }
}
