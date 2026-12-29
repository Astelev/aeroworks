package net.aste.aeroworks.compat.aviate;

import com.google.common.collect.Iterables;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.BoundingBox3d;
import dev.ryanhcode.sable.companion.math.BoundingBox3ic;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class AviateRadiatorSearch {
    private AviateRadiatorSearch() {}

    public static Iterable<BlockPos> includingSubLevels(Iterable<BlockPos> worldPositions, ClientLevel level,
            Vec3 eye, Vec3 rayEnd) {
        if (level == null) return worldPositions;
        var container = SubLevelContainer.getContainer(level);
        if (container == null) return worldPositions;

        var searches = new ArrayList<Iterable<BlockPos>>();
        searches.add(worldPositions);
        // A one-block margin in plot coordinates can span more than one world block after rotation.
        var nearby = new BoundingBox3d(new AABB(eye, rayEnd).inflate(2.0));
        for (var body : container.queryIntersecting(nearby)) {
            if (body instanceof ClientSubLevel subLevel && !subLevel.isRemoved()) {
                searches.add(inPlot(eye, rayEnd, subLevel.renderPose(), subLevel.getPlot().getBoundingBox()));
            }
        }
        return Iterables.concat(searches);
    }

    static Iterable<BlockPos> inPlot(Vec3 eye, Vec3 rayEnd, Pose3dc pose, BoundingBox3ic plot) {
        var search = new AABB(pose.transformPositionInverse(eye), pose.transformPositionInverse(rayEnd)).inflate(1.0);
        int minX = Math.max(plot.minX(), Mth.floor(search.minX));
        int minY = Math.max(plot.minY(), Mth.floor(search.minY));
        int minZ = Math.max(plot.minZ(), Mth.floor(search.minZ));
        int maxX = Math.min(plot.maxX(), Mth.floor(search.maxX));
        int maxY = Math.min(plot.maxY(), Mth.floor(search.maxY));
        int maxZ = Math.min(plot.maxZ(), Mth.floor(search.maxZ));
        if (minX > maxX || minY > maxY || minZ > maxZ) return List.of();
        return BlockPos.betweenClosed(minX, minY, minZ, maxX, maxY, maxZ);
    }
}
