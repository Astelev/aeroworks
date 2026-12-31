package net.aste.aeroworks.compat.aviate;

import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

public final class AviatePropellerSize {
    public static final float BLADE_SCALE = 1.2f;
    public static final double THRUST_MULTIPLIER = 1.35;
    public static final double STRESS_MULTIPLIER = 1.3;
    public static final double AIRFLOW_MULTIPLIER = 0.7;
    public static final double ROOT_REACH = 1.5 / 16.0;
    public static final double BLADE_PLANE = 13.25 / 16.0;

    private AviatePropellerSize() {}

    public interface Hub {
        boolean large();
        boolean aeroworks$enlargedBlades();
        boolean aeroworks$toggleBladeSize();
    }

    public static int enlargedLimit(boolean large) {
        return large ? 6 : 4;
    }

    public static float enlargedReach(float nativeReach) {
        return (float) (ROOT_REACH + (nativeReach - ROOT_REACH) * BLADE_SCALE);
    }

    /** The root lies on the pitch axis, so it is fixed by both pitch rotation and model scaling. */
    public static Vec3 bladeRoot(Vec3 center, Direction facing, float angle, double noseShift, double rootShift) {
        Vec3 shaft = Vec3.atLowerCornerOf(facing.getOpposite().getNormal());
        Vec3 across = facing.getAxis().isVertical() ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0).cross(shaft);
        Vec3 up = shaft.cross(across);
        double radians = Math.toRadians(angle);
        Vec3 radial = across.scale(Math.cos(radians)).add(up.scale(Math.sin(radians)));
        return center.add(shaft.scale(BLADE_PLANE - 0.5 - noseShift)).subtract(radial.scale(ROOT_REACH + rootShift));
    }

    public static Vec3 scaleFromRoot(Vec3 point, Vec3 root, double scale) {
        return root.add(point.subtract(root).scale(scale));
    }
}
