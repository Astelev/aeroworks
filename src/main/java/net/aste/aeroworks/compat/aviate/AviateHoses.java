package net.aste.aeroworks.compat.aviate;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

/** Bridges Aviate's optional classes without adding Aviate to the build or the mod's dependencies. */
public final class AviateHoses {
    private static final String PACKAGE = "com.cappe.aviate.";
    private static final Class<?> CONNECTOR = type("content.HoseConnectorBlockEntity");
    private static final Class<?> LINK = type("content.HoseConnectorBlockEntity$HoseLink");
    private static final Class<?> INDEX = type("content.VirtualHoseConnectors");
    private static final Class<?> SABLE = type("compat.SableCompat");
    private static final Method LINK_AT = method(CONNECTOR, "link", int.class);
    private static final Method FIND_LINKED = method(INDEX, "findLinked", CONNECTOR, LINK);
    private static final Method LINK_SPACE = method(LINK, "space");
    private static final Method LINK_POS = method(LINK, "pos");
    private static final Method HOST_CHUNK_LOADED = method(SABLE, "hostChunkLoaded", Level.class, UUID.class, BlockPos.class);
    private static final Method EYE = method(SABLE, "eyeGlobal", Entity.class);
    private static final Method DISPLAY_EYE = method(SABLE, "eyeGlobalDisplay", Entity.class, float.class);
    private static final Method DIRECTION = method(SABLE, "displayedDirection", Entity.class, Vec3.class);
    // Both producers and consumers run on the server thread.
    private static final Set<ServerLevel> VIRTUAL_UPDATES = Collections.newSetFromMap(new WeakHashMap<>());

    private AviateHoses() {}

    public static BlockEntity peer(BlockEntity connector, int port) {
        Object link = invoke(LINK_AT, connector, port);
        return link == null ? null : (BlockEntity) invoke(FIND_LINKED, null, connector, link);
    }

    public static boolean peerChunkLoaded(Level level, Object link) {
        return (boolean) invoke(HOST_CHUNK_LOADED, null, level,
                invoke(LINK_SPACE, link), invoke(LINK_POS, link));
    }

    public static Vec3 eye(Entity player) {
        return (Vec3) invoke(EYE, null, player);
    }

    public static Vec3 displayEye(Entity player, float partialTick) {
        return (Vec3) invoke(DISPLAY_EYE, null, player, partialTick);
    }

    public static Vec3 direction(Entity player, float partialTick) {
        return (Vec3) invoke(DIRECTION, null, player, player.getViewVector(partialTick));
    }

    public static void queueVirtualUpdate(ServerLevel level) {
        VIRTUAL_UPDATES.add(level);
    }

    public static boolean hasVirtualUpdate(ServerLevel level) {
        return VIRTUAL_UPDATES.contains(level);
    }

    public static void completeVirtualUpdate(ServerLevel level) {
        VIRTUAL_UPDATES.remove(level);
    }

    private static Class<?> type(String name) {
        try {
            return Class.forName(PACKAGE + name, false, AviateHoses.class.getClassLoader());
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("Aviate hose class missing: " + name, e);
        }
    }

    private static Method method(Class<?> type, String name, Class<?>... parameters) {
        try {
            return type.getMethod(name, parameters);
        } catch (NoSuchMethodException e) {
            throw new IllegalStateException("Aviate hose method missing: " + name, e);
        }
    }

    private static Object invoke(Method method, Object receiver, Object... args) {
        try {
            return method.invoke(receiver, args);
        } catch (InvocationTargetException e) {
            if (e.getCause() instanceof RuntimeException runtime) throw runtime;
            if (e.getCause() instanceof Error error) throw error;
            throw new IllegalStateException("Aviate hose call failed: " + method.getName(), e.getCause());
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("Cannot access Aviate hose method: " + method.getName(), e);
        }
    }
}
