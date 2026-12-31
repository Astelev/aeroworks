package net.aste.aeroworks.mixin.aviate;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.ryanhcode.sable.api.block.BlockSubLevelLiftProvider;
import dev.ryanhcode.sable.api.block.BlockSubLevelLiftProvider.LiftProviderContext;
import dev.ryanhcode.sable.api.block.BlockSubLevelLiftProvider.LiftProviderGroup;
import dev.ryanhcode.sable.companion.math.Pose3d;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.aste.aeroworks.aerodynamics.AviateWingDrag;
import net.aste.aeroworks.compat.NativeAirSurface;
import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

/** Keep Aviate's profiles and let its Sable fallback use the shared passive solver. */
@Pseudo
@Mixin(targets="com.cappe.aviate.content.ReinforcedWingBlock",remap=false)
public abstract class AviateWingMixin implements NativeAirSurface {
    @Shadow @Final private boolean symmetric;

    @WrapOperation(method = {"airfoilLift", "bladeLift"}, at = @At(value = "INVOKE",
            target = "Lcom/cappe/aviate/content/WingAirfoil;liftAndDrag(DDDDDDDD)[D"), require = 2)
    private double[] aeroworks$tunePolarDrag(double angle, double incidence, double zeroLift, double slope,
            double maxLift, double minLift, double profileDrag, double inducedDrag, Operation<double[]> original) {
        double[] coefficients = original.call(angle, incidence, zeroLift, slope, maxLift, minLift, profileDrag, inducedDrag);
        coefficients[1] = AviateWingDrag.polar(coefficients[1], profileDrag);
        return coefficients;
    }

    @WrapOperation(method = {"airfoilLift", "bladeLift"}, at = @At(value = "INVOKE",
            target = "Lcom/cappe/aviate/content/ReinforcedWingBlock;sable$getDirectionlessDragScalar()F"), require = 2)
    private float aeroworks$tuneSkinDrag(@Coerce BlockSubLevelLiftProvider wing, Operation<Float> original) {
        return AviateWingDrag.skin(original.call(wing));
    }

    @WrapOperation(method = "sable$contributeLiftAndDrag", at = @At(value = "INVOKE",
            target = "Ldev/ryanhcode/sable/api/block/BlockSubLevelLiftProvider;sable$contributeLiftAndDrag("
                    + "Ldev/ryanhcode/sable/api/block/BlockSubLevelLiftProvider$LiftProviderContext;"
                    + "Ldev/ryanhcode/sable/sublevel/ServerSubLevel;Ldev/ryanhcode/sable/companion/math/Pose3d;"
                    + "DLorg/joml/Vector3dc;Lorg/joml/Vector3dc;Lorg/joml/Vector3d;Lorg/joml/Vector3d;"
                    + "Ldev/ryanhcode/sable/api/block/BlockSubLevelLiftProvider$LiftProviderGroup;)V"), require = 3)
    private void aeroworks$camberedFallback(@Coerce BlockSubLevelLiftProvider wing, LiftProviderContext context,
            ServerSubLevel body, Pose3d nested, double timeStep, Vector3dc velocity, Vector3dc spin,
            Vector3d linear, Vector3d angular, LiftProviderGroup group, Operation<Void> original,
            @Local(index = 13) double share) {
        // Aviate keeps the cambered share at slot 13, or the blade's share when blending the two paths.
        double weight = symmetric && spin.length() > 1.5 ? 1 - share : share >= 0.999 ? 1 : share;
        if (body instanceof NativeAirSurface.Body access && access.aeroworks$aerodynamicStep()
                .addNativeFallback(wing, context, body, nested, timeStep, velocity, spin, group, weight)) {
            // Aviate still weights the diagnostic group itself on the partial-planform path.
            return;
        }
        original.call(wing, context, body, nested, timeStep, velocity, spin, linear, angular, group);
    }
}
