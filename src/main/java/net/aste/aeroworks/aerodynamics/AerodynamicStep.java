package net.aste.aeroworks.aerodynamics;

import dev.ryanhcode.sable.api.block.BlockSubLevelLiftProvider;
import dev.ryanhcode.sable.companion.math.Pose3d;
import dev.ryanhcode.sable.physics.config.dimension_physics.DimensionPhysicsData;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.aste.aeroworks.Config;
import net.neoforged.fml.ModList;
import org.joml.Vector3d;
import org.joml.Vector3dc;

/** Per-body scratch: two ordinary/nested call sites share one passive impulse and one midpoint integration. */
public final class AerodynamicStep {
    private final SurfaceAerodynamics.Result force=new SurfaceAerodynamics.Result();
    private final PassiveImpulse passivity=new PassiveImpulse();
    private final Vector3d impulse=new Vector3d(),torque=new Vector3d();
    private final Vector3d normal=new Vector3d(),point=new Vector3d(),worldPoint=new Vector3d();
    private final Vector3d lever=new Vector3d(),worldLever=new Vector3d(),velocity=new Vector3d();
    private final Vector3d airVelocity=new Vector3d(),spin=new Vector3d();
    private boolean enabled,prepared,nativeSurface;
    private long lastVisualTick=Long.MIN_VALUE;
    private int visualCount;
    private boolean visualStep;
    private double liftTuning,normalTuning,baseTuning,liftCap,normalCap;
    private double attachedAngle,separatedAngle,attachedDrag;
    private double stallTransition,stalledLift,particleMinSpeedSquared;
    public void begin() {
        enabled=Config.CONSERVATIVE_AERODYNAMICS.get();prepared=false;visualCount=0;visualStep=false;impulse.zero();torque.zero();passivity.begin();
    }
    public boolean enabled() {return enabled;}
    public boolean setNativeSurface(boolean active) {
        boolean previous = nativeSurface;
        nativeSurface = active;
        return previous;
    }
    public boolean addNativeFallback(BlockSubLevelLiftProvider provider, BlockSubLevelLiftProvider.LiftProviderContext context,
            ServerSubLevel body, Pose3d nested, double timeStep, Vector3dc relativeVelocity, Vector3dc angularVelocity,
            BlockSubLevelLiftProvider.LiftProviderGroup group, double impulseWeight) {
        if (!enabled || !nativeSurface) return false;
        add(provider, context, body, nested, timeStep, relativeVelocity, angularVelocity, group, impulseWeight);
        return true;
    }
    public void add(BlockSubLevelLiftProvider provider,BlockSubLevelLiftProvider.LiftProviderContext context,
            ServerSubLevel body,Pose3d nested,double timeStep,Vector3dc relativeVelocity,Vector3dc angularVelocity,
            BlockSubLevelLiftProvider.LiftProviderGroup group) {
        add(provider, context, body, nested, timeStep, relativeVelocity, angularVelocity, group, 1);
    }
    private void add(BlockSubLevelLiftProvider provider,BlockSubLevelLiftProvider.LiftProviderContext context,
            ServerSubLevel body,Pose3d nested,double timeStep,Vector3dc relativeVelocity,Vector3dc angularVelocity,
            BlockSubLevelLiftProvider.LiftProviderGroup group,double impulseWeight) {
        if(!Double.isFinite(timeStep)||timeStep<=0)return;
        var pose=body.logicalPose();
        if(!prepared) {
            airVelocity.set(relativeVelocity);pose.transformNormalInverse(airVelocity);
            spin.set(angularVelocity);pose.transformNormalInverse(spin);
            boolean patch=ModList.get().isLoaded("ldfix");
            liftTuning=patch?LiftPatchTuning.lift():1;
            normalTuning=patch?LiftPatchTuning.normalDrag():1;
            baseTuning=patch?LiftPatchTuning.baseDrag():1;
            // Keep Lift Patch's limits unconditionally, including configs written by the previous build.
            liftCap=patch?LiftPatchTuning.liftCap():40;
            normalCap=patch?LiftPatchTuning.normalCap():50;
            attachedAngle=Config.ATTACHED_FLOW_ANGLE.get();
            separatedAngle=Math.max(attachedAngle+.1,Config.SEPARATED_FLOW_ANGLE.get());
            attachedDrag=Config.ATTACHED_FLOW_DRAG_FRACTION.get();
            stallTransition=Config.STALL_LIFT_TRANSITION.get();
            stalledLift=Config.STALLED_LIFT_FRACTION.get();
            double particleMinSpeed=Config.STALL_PARTICLE_MIN_SPEED.get();
            particleMinSpeedSquared=particleMinSpeed*particleMinSpeed;
            long tick=body.getLevel().getGameTime();
            visualStep=Config.STALL_PARTICLES.get() && (lastVisualTick==Long.MIN_VALUE || tick-lastVisualTick>=5);
            if(visualStep)lastVisualTick=tick;
            prepared=true;
        }
        var pos=context.pos();var direction=context.dir();
        point.set(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5);
        normal.set(direction.x,direction.y,direction.z);
        if(nested!=null) {nested.transformPosition(point);nested.transformNormal(normal);}
        // Velocity and torque use the same lever from the actual center of mass, not the plot origin.
        lever.set(point).sub(body.getMassTracker().getCenterOfMass());
        pose.transformNormal(lever,worldLever);
        angularVelocity.cross(worldLever,velocity).add(relativeVelocity);
        pose.transformNormalInverse(velocity);
        pose.transformPosition(point,worldPoint);
        double density=DimensionPhysicsData.getAirPressure(body.getLevel(),worldPoint);
        SurfaceAerodynamics.calculate(velocity,normal,density,provider.sable$getLiftScalar()*liftTuning,
                provider.sable$getParallelDragScalar()*normalTuning,provider.sable$getDirectionlessDragScalar()*baseTuning,
                liftCap,normalCap,attachedAngle,separatedAngle,attachedDrag,stallTransition,stalledLift,force);
        if(visualStep && visualCount<3 && density>0 && velocity.lengthSquared()>=particleMinSpeedSquared
                && provider.sable$getParallelDragScalar()*normalTuning>0
                && Math.abs(velocity.dot(normal))>velocity.length()*normal.length()*Math.sin(Math.toRadians(attachedAngle))
                && body.getLevel() instanceof net.minecraft.server.level.ServerLevel level) {
            // Physics thread only enqueues bounded samples; packets are emitted on the server tick.
            pose.transformNormal(velocity,worldLever);
            if(StallVisuals.offer(level,worldPoint.x,worldPoint.y,worldPoint.z,
                    -worldLever.x*.01,-worldLever.y*.01,-worldLever.z*.01))visualCount++;
        }
        passivity.addSurface(lever,velocity,normal,force.lift,force.normalDamping,force.baseDamping,timeStep*impulseWeight);
        force.lift.mul(timeStep);force.drag.mul(timeStep);
        if(group!=null) {
            double lift=force.lift.length(),drag=force.drag.length();
            group.totalLift().add(force.lift);group.totalDrag().add(force.drag);
            group.liftCenter().fma(lift,point);group.dragCenter().fma(drag,point);
            group.totalLiftStrength+=lift;group.totalDragStrength+=drag;
        }
    }
    public void finish(ServerSubLevel body,Vector3d linearImpulse,Vector3d angularImpulse) {
        if(!enabled||!prepared)return;
        var mass=body.getMassTracker();
        passivity.integrate(mass.getMass(),mass.getInertiaTensor(),airVelocity,spin,impulse,torque);
        linearImpulse.add(impulse);angularImpulse.add(torque);
    }
}
