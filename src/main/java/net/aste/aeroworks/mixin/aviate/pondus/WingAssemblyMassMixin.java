package net.aste.aeroworks.mixin.aviate.pondus;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.ryanhcode.sable.physics.config.block_properties.PhysicsBlockPropertyHelper;
import dev.ryanhcode.sable.util.LevelAccelerator;
import net.aste.aeroworks.compat.NativeAirSurface;
import net.aste.aeroworks.compat.aviate.PondusWingFuel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(value = PhysicsBlockPropertyHelper.class, remap = false)
public abstract class WingAssemblyMassMixin {
    @WrapMethod(method = "getMass(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;"
            + "Lnet/minecraft/world/level/block/state/BlockState;)D")
    private static double aeroworks$readWingInventoryDuringAssembly(BlockGetter reader, BlockPos pos, BlockState state,
            Operation<Double> original) {
        if (reader instanceof LevelAccelerator && state.getBlock() instanceof NativeAirSurface) {
            var wing = reader.getBlockEntity(pos);
            // Sable assembles through a BlockGetter wrapper. Pondus reads inventories only from a Level.
            if (wing instanceof PondusWingFuel.Wing && wing.getLevel() != null) {
                return original.call(wing.getLevel(), pos, state);
            }
        }
        return original.call(reader, pos, state);
    }
}
