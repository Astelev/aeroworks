package net.aste.aeroworks;

import dev.ryanhcode.sable.api.block.BlockSubLevelLiftProvider;
import dev.ryanhcode.sable.companion.math.Pose3d;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.aste.aeroworks.compat.*;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3d;
import org.joml.Vector3dc;

public final class AviateCompatTest {
    private static void check(boolean b,String why){if(!b)throw new AssertionError(why);}
    private static class Ordinary implements BlockSubLevelLiftProvider {
        int calls;
        @Override public Direction sable$getNormal(BlockState s){return Direction.UP;}
        @Override public void sable$contributeLiftAndDrag(LiftProviderContext c,ServerSubLevel b,Pose3d p,
                double dt,Vector3dc v,Vector3dc w,Vector3d j,Vector3d t,LiftProviderGroup g){calls++;}
    }
    private static final class Airfoil extends Ordinary implements NativeAirSurface {
        double dt;Vector3dc velocity,spin;Pose3d nested;LiftProviderGroup group;
        @Override public void sable$contributeLiftAndDrag(LiftProviderContext c,ServerSubLevel b,Pose3d p,
                double dt,Vector3dc v,Vector3dc w,Vector3d j,Vector3d t,LiftProviderGroup g){
            super.sable$contributeLiftAndDrag(c,b,p,dt,v,w,j,t,g);
            this.dt=dt;velocity=v;spin=w;nested=p;group=g;j.add(1,2,3);t.add(4,5,6);
        }
    }
    public static void main(String[] args){
        for(boolean clouds:new boolean[]{false,true})for(boolean sea:new boolean[]{false,true}){
            check(!CompatibilityPolicy.apply("net.aste.aeroworks.mixin.aviate.AviateWingMixin",clouds,sea,false),"No Aviate target without the mod");
            check(CompatibilityPolicy.apply("net.aste.aeroworks.mixin.aviate.AviateWingMixin",clouds,sea,true),"Aviate works independently of weather mods");
            check(CompatibilityPolicy.apply("net.aste.aeroworks.mixin.aviate.AviatePropellerFailureMixin",clouds,sea,true),"Overridden propeller method enabled with Aviate");
            check(CompatibilityPolicy.apply("net.aste.aeroworks.mixin.wind.ServerSubLevelWindMixin",clouds,sea,false),"Shared flight hook remains available without Aviate");
        }
        var foil=new Airfoil();var velocity=new Vector3d(20,-1,3);var spin=new Vector3d(.1,.2,.3);
        var j=new Vector3d();var t=new Vector3d();var pose=new Pose3d();
        check(AirSurfaceDispatch.contribute(foil,null,null,pose,.025,velocity,spin,j,t,null),"Native airfoil handles contribution");
        check(foil.calls==1&&foil.dt==.025&&foil.velocity==velocity&&foil.spin==spin&&foil.nested==pose,"Cached relative wind, scaled timestep, spin and nested pose forwarded unchanged once");
        check(j.equals(new Vector3d(1,2,3))&&t.equals(new Vector3d(4,5,6)),"Native force and torque retained");
        check(AirSurfaceDispatch.contribute(foil,null,null,null,0,velocity,spin,j,t,null)&&foil.calls==2&&foil.dt==0,"Zero pressure coefficient is forwarded without a second force model");
        var ordinary=new Ordinary();
        check(!AirSurfaceDispatch.contribute(ordinary,null,null,null,.05,velocity,spin,j,t,null)&&ordinary.calls==0,"Ordinary sails keep the conservative solver");
        check(!j.equals(new Vector3d())&&!t.equals(new Vector3d()),"Dispatch does not clear other providers' accumulated impulses");
        System.out.println("Aviate routing: optional loading, weather combinations, relative wind, nested poses, native impulses and no double contribution passed");
    }
}
