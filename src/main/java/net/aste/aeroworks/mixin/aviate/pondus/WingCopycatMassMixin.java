package net.aste.aeroworks.mixin.aviate.pondus;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.aste.aeroworks.compat.aviate.PondusWingFuel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "org.fractalinteractive.ci.pondus_inventory_fi.mass.CopycatMassHelper", remap = false)
public abstract class WingCopycatMassMixin {
    @Inject(method = "isCopycatOrSimilar", at = @At("HEAD"), cancellable = true)
    private static void aeroworks$detectIndividualCopycat(Block block, BlockGetter level, BlockPos pos,
            CallbackInfoReturnable<Boolean> cir) {
        var entity = level.getBlockEntity(pos);
        if (!(entity instanceof PondusWingFuel.Wing)) return;
        var state = entity.getBlockState();
        // Aviate shares one block class between ordinary and copycat wings. A per-class answer is inaccurate.
        cir.setReturnValue(block == state.getBlock() && PondusWingFuel.isCopycatWing(entity)
                && PondusWingFuel.tracksCopycatBase(level, pos, state));
    }

    @ModifyReturnValue(method = "getCopycatMass", at = @At("RETURN"))
    private static double aeroworks$copycatBaseWithoutMaterial(double mass, BlockGetter level, BlockPos pos,
            BlockState state) {
        if (mass > 0) return mass;
        var entity = level.getBlockEntity(pos);
        if (!PondusWingFuel.isCopycatWing(entity) || state.getBlock() != entity.getBlockState().getBlock()) return mass;
        // Keep the same cache convention when a config-weighted copycat wing has no copied material.
        return PondusWingFuel.configuredBaseMass(state);
    }
}
