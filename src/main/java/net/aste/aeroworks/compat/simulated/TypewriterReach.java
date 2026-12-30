package net.aste.aeroworks.compat.simulated;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.SubLevel;
import java.util.UUID;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class TypewriterReach {
    private TypewriterReach() {}

    public interface Rider {
        MountedEye aeroworks$typewriterEye();
        void aeroworks$setTypewriterEye(MountedEye eye);
    }

    public record MountedEye(int vehicleId, UUID plotId, long tick, Vec3 eye) {}

    public static void recordMountedEye(Player player, Vec3 feet, SubLevel plot) {
        Entity vehicle = player.getVehicle();
        if (vehicle == null || Sable.HELPER.getVehicleSubLevel(player) != plot) return;
        // This is the plot-local eye Sable is about to project into the world.
        Vec3 eye = feet.add(player.getEyePosition().subtract(player.position()));
        ((Rider) player).aeroworks$setTypewriterEye(
                new MountedEye(vehicle.getId(), plot.getUniqueId(), player.level().getGameTime(), eye));
    }

    public static Vec3 mountedEye(Player player, SubLevel plot) {
        Entity vehicle = player.getVehicle();
        if (vehicle == null || vehicle.isRemoved() || Sable.HELPER.getVehicleSubLevel(player) != plot) return null;
        MountedEye sample = ((Rider) player).aeroworks$typewriterEye();
        if (sample == null || sample.vehicleId() != vehicle.getId() || !plot.getUniqueId().equals(sample.plotId())) {
            return null;
        }
        long age = player.level().getGameTime() - sample.tick();
        return age >= 0 && age <= 1 ? sample.eye() : null;
    }
}
