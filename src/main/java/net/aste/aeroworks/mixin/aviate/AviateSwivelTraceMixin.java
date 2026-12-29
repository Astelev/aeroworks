package net.aste.aeroworks.mixin.aviate;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.ryanhcode.sable.api.physics.constraint.ConstraintJointAxis;
import dev.ryanhcode.sable.api.physics.constraint.RotaryConstraintHandle;
import dev.ryanhcode.sable.sublevel.SubLevel;
import java.util.UUID;
import net.aste.aeroworks.compat.aviate.AviateBearingTrace;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "dev.simulated_team.simulated.content.blocks.swivel_bearing.SwivelBearingBlockEntity", remap = false)
public abstract class AviateSwivelTraceMixin implements AviateBearingTrace.Swivel {
    @Shadow private RotaryConstraintHandle handle;
    @Shadow public abstract UUID getSubLevelID();
    @Shadow public abstract boolean isAssembled();
    @Shadow public abstract double getTargetAngleDegrees();
    @Invoker("getContainingSubLevel") protected abstract SubLevel aeroworks$traceParent();
    @Invoker("getAttachedSubLevel") protected abstract SubLevel aeroworks$traceChild();

    @WrapOperation(method = "updateServoCoefficients", at = @At(value = "INVOKE",
            target = "Ldev/ryanhcode/sable/api/physics/constraint/RotaryConstraintHandle;"
                    + "setMotor(Ldev/ryanhcode/sable/api/physics/constraint/ConstraintJointAxis;DDDZD)V"))
    private void aeroworks$traceMotor(RotaryConstraintHandle constraint, ConstraintJointAxis axis, double goal,
            double stiffness, double damping, boolean limited, double maxForce, Operation<Void> original) {
        original.call(constraint, axis, goal, stiffness, damping, limited, maxForce);
        AviateBearingTrace.motor((BlockEntity) (Object) this, goal, stiffness, damping);
    }

    @Override
    public void aeroworks$tracePose(BlockEntity endpoint, boolean offsetKnown) {
        BlockEntity swivel = (BlockEntity) (Object) this;
        AviateBearingTrace.pose(endpoint, swivel.getBlockState().getValue(BlockStateProperties.FACING),
                aeroworks$traceParent(), getSubLevelID() == null ? null : aeroworks$traceChild(), getTargetAngleDegrees(),
                isAssembled(), handle != null && handle.isValid(), offsetKnown);
    }
}
