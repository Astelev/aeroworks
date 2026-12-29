package net.aste.aeroworks.compat.aviate;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayDeque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

public final class AviateWires {
    private static final Class<?> ENDPOINT = type("content.CableEndpointBlockEntity");
    private static final Class<?> LINK = type("content.CableEndpointBlockEntity$CableLink");
    private static final Class<?> WIRE_TYPE = type("content.WireType");
    private static final Class<?> NETWORK = type("content.CableDriveNetwork");
    private static final Method WIRE_OF = method(WIRE_TYPE, "of", ItemStack.class);
    private static final Method WIRE_DRIVES = method(WIRE_TYPE, "drives");
    private static final Method LINKS = method(ENDPOINT, "links");
    private static final Method LINK_DRIVES = method(LINK, "drives");
    private static final Method REMOTE = method(ENDPOINT, "remote", LINK);
    private static final Method DISCONNECT = method(ENDPOINT, "disconnectTo", ENDPOINT, Player.class);
    private static final Method DISCONNECT_NODE = method(ENDPOINT, "disconnectTo", Player.class);
    private static final Method MATES = method(type("content.SpoolSize"), "mates", ENDPOINT);
    private static final Method SPACE = method(type("content.VirtualCableSpools"), "spaceId", ENDPOINT);
    private static final Method CHUNK_LOADED = method(type("compat.SableCompat"), "hostChunkLoaded",
            Level.class, UUID.class, BlockPos.class);
    private static final Method FORGET = method(NETWORK, "forget", Level.class);
    private static final Method RESOLVE = method(NETWORK, "resolveAndApply", ENDPOINT);
    private static final ThreadLocal<Set<BlockEntity>> PENDING_SETTLES = new ThreadLocal<>();

    private AviateWires() {}

    public static boolean isDriveWire(ItemStack stack) {
        return (boolean) invoke(WIRE_DRIVES, invoke(WIRE_OF, null, stack));
    }

    public static void replaceOldConnections(List<?> route, Player player) {
        // Aviate prices and skips already connected route segments before it removes the old ones.
        for (int index = 0; index < route.size(); index++) {
            BlockEntity endpoint = (BlockEntity) route.get(index);
            Object previous = route.get(Math.floorMod(index - 1, route.size()));
            Object next = route.get((index + 1) % route.size());
            for (Object link : List.copyOf(links(endpoint))) {
                if (!(boolean) invoke(LINK_DRIVES, link)) continue;
                BlockEntity other = remote(endpoint, link);
                if (other != null && other != previous && other != next) disconnect(endpoint, other, player);
            }
        }
    }

    public static boolean reset(BlockEntity from, BlockEntity to, Player player) {
        boolean driveSegment = links(from).stream().anyMatch(link ->
                (boolean) invoke(LINK_DRIVES, link) && remote(from, link) == to);
        return driveSegment && reset(from, player);
    }

    public static boolean cutNode(BlockEntity endpoint, Player player) {
        if (links(endpoint).isEmpty()) return false;
        invoke(DISCONNECT_NODE, endpoint, player);
        return true;
    }

    public static boolean reset(BlockEntity start, Player player) {
        Set<Connection> connections = connectedWires(start);
        if (connections == null) {
            player.displayClientMessage(Component.translatable("aste_aeroworks.aviate.wire_reset_unavailable"), true);
            return false;
        }

        var settles = new LinkedHashSet<BlockEntity>();
        int removed = 0;
        PENDING_SETTLES.set(settles);
        try {
            for (Connection connection : connections) {
                if (disconnect(connection.from(), connection.to(), player)) removed++;
            }
        } finally {
            PENDING_SETTLES.remove();
            // Recompute each remaining component once after every planned cut has been applied.
            if (!settles.isEmpty()) invoke(FORGET, null, start.getLevel());
            for (BlockEntity endpoint : settles) invoke(RESOLVE, null, endpoint);
        }
        if (removed > 0) {
            player.displayClientMessage(Component.translatable("aste_aeroworks.aviate.wire_reset", removed), true);
        }
        return removed > 0;
    }

    public static boolean deferSettle(BlockEntity endpoint) {
        Set<BlockEntity> settles = PENDING_SETTLES.get();
        if (settles == null) return false;
        settles.add(endpoint);
        return true;
    }

    private static Set<Connection> connectedWires(BlockEntity start) {
        Level level = start.getLevel();
        var visited = new LinkedHashSet<BlockEntity>();
        var pending = new ArrayDeque<BlockEntity>();
        var connections = new LinkedHashSet<Connection>();
        visited.add(start);
        pending.add(start);
        while (!pending.isEmpty()) {
            BlockEntity endpoint = pending.remove();
            if (endpoint.isRemoved() || endpoint.getLevel() != level || !(boolean) invoke(CHUNK_LOADED, null,
                    level, invoke(SPACE, null, endpoint), endpoint.getBlockPos())) return null;

            for (Object link : links(endpoint)) {
                if (!(boolean) invoke(LINK_DRIVES, link)) continue;
                BlockEntity other = remote(endpoint, link);
                if (other == null || other == endpoint) return null;
                if (!connections.contains(new Connection(other, endpoint))) {
                    connections.add(new Connection(endpoint, other));
                }
                if (visited.add(other)) pending.add(other);
            }
            for (Object mate : (List<?>) invoke(MATES, null, endpoint)) {
                if (mate instanceof BlockEntity spool && visited.add(spool)) pending.add(spool);
            }
        }
        return connections;
    }

    private static List<?> links(BlockEntity endpoint) {
        return (List<?>) invoke(LINKS, endpoint);
    }

    private static BlockEntity remote(BlockEntity endpoint, Object link) {
        return (BlockEntity) invoke(REMOTE, endpoint, link);
    }

    private static boolean disconnect(BlockEntity endpoint, BlockEntity other, Player player) {
        return (boolean) invoke(DISCONNECT, endpoint, other, player);
    }

    private static Class<?> type(String name) {
        try {
            return Class.forName("com.cappe.aviate." + name, false, AviateWires.class.getClassLoader());
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("Aviate wire class missing: " + name, e);
        }
    }

    private static Method method(Class<?> type, String name, Class<?>... parameters) {
        try {
            Method method = type.getDeclaredMethod(name, parameters);
            method.setAccessible(true);
            return method;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Aviate wire method missing: " + name, e);
        }
    }

    private static Object invoke(Method method, Object receiver, Object... args) {
        try {
            return method.invoke(receiver, args);
        } catch (InvocationTargetException e) {
            if (e.getCause() instanceof RuntimeException runtime) throw runtime;
            if (e.getCause() instanceof Error error) throw error;
            throw new IllegalStateException("Aviate wire call failed: " + method.getName(), e.getCause());
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("Cannot access Aviate wire method: " + method.getName(), e);
        }
    }

    private record Connection(BlockEntity from, BlockEntity to) {}
}
