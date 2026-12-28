package net.aste.aeroworks.compat;

import dev.ryanhcode.sable.api.block.BlockSubLevelLiftProvider;
import dev.ryanhcode.sable.companion.math.Pose3d;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/** Native airfoils own their force model; ordinary sails retain the passive AeroWorks solver. */
public final class AirSurfaceDispatch {
    private AirSurfaceDispatch() {}
    public static boolean contribute(BlockSubLevelLiftProvider provider,
            BlockSubLevelLiftProvider.LiftProviderContext context,ServerSubLevel body,Pose3d nested,
            double timeStep,Vector3dc relativeVelocity,Vector3dc angularVelocity,
            Vector3d linearImpulse,Vector3d angularImpulse,BlockSubLevelLiftProvider.LiftProviderGroup group) {
        if(!(provider instanceof NativeAirSurface))return false;
        provider.sable$contributeLiftAndDrag(context,body,nested,timeStep,relativeVelocity,angularVelocity,
                linearImpulse,angularImpulse,group);
        return true;
    }
}
