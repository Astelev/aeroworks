package net.aste.aeroworks.mixin.aviate.pondus;

import net.aste.aeroworks.compat.aviate.PondusWingFuel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.joml.Vector3dc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Pseudo
@Mixin(targets = "org.fractalinteractive.ci.pondus_inventory_fi.mass.InventoryMassCache", remap = false)
public abstract class WingCopycatCacheMixin {
    @ModifyVariable(method = "setCachedIfAbsent", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private static double aeroworks$cacheLoadedWingMass(double mass, Level level, BlockPos pos,
            double originalMass, Vector3dc center) {
        var entity = level.getBlockEntity(pos);
        if (!PondusWingFuel.isCopycatWing(entity) || !((PondusWingFuel.Wing) entity).isFuelTank()) return mass;
        var state = entity.getBlockState();
        // Pondus's copycat branch already adds inventory to physics. Its initial cache must include that amount too.
        if (!PondusWingFuel.tracksCopycatBase(level, pos, state)) return mass;
        return mass + PondusWingFuel.inventoryMass(entity, state);
    }
}
