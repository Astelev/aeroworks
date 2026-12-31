package net.aste.aeroworks.compat.aviate;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

/** Bridges Pondus's optional API without bundling it or changing Aviate's fluid network. */
public final class PondusWingFuel {
    private static final ResourceLocation COPYCAT = ResourceLocation.fromNamespaceAndPath("create_aviate", "copycat_reinforced_wing");
    private static final ResourceLocation SYMMETRIC_COPYCAT = ResourceLocation.fromNamespaceAndPath("create_aviate", "copycat_symmetric_wing");

    private PondusWingFuel() {}

    public interface Wing {
        FluidTank aeroworks$localFuelTank();
        boolean isFuelTank();
    }

    public static boolean isCopycatWing(BlockEntity entity) {
        if (!(entity instanceof Wing)) return false;
        var id = BuiltInRegistries.BLOCK.getKey(entity.getBlockState().getBlock());
        return COPYCAT.equals(id) || SYMMETRIC_COPYCAT.equals(id);
    }

    public static double configuredBaseMass(BlockState state) {
        Object entry = entry(state);
        return entry == null ? 0 : (double) call(Api.BASE_MASS, entry);
    }

    public static double inventoryMass(BlockEntity wing, BlockState state) {
        Object entry = entry(state);
        if (entry == null || !(boolean) call(Api.INCLUDE_INVENTORY, entry)) return 0;
        return (double) call(Api.INVENTORY_MASS, null, wing, entry);
    }

    public static boolean tracksCopycatBase(BlockGetter level, BlockPos pos, BlockState state) {
        return configuredBaseMass(state) > 0 || (double) call(Api.COPYCAT_MASS, null, level, pos, state) > 0;
    }

    private static Object entry(BlockState state) {
        return call(Api.BLOCK_ENTRY, null, state.getBlock(), state);
    }

    private static Object call(Method method, Object owner, Object... args) {
        try {
            return method.invoke(owner, args);
        } catch (InvocationTargetException e) {
            if (e.getCause() instanceof RuntimeException runtime) throw runtime;
            if (e.getCause() instanceof Error error) throw error;
            throw new IllegalStateException(method.toString(), e.getCause());
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(method.toString(), e);
        }
    }

    private static final class Api {
        private static final String PACKAGE = "org.fractalinteractive.ci.pondus_inventory_fi.";
        private static final Class<?> ENTRY = type("config.BlockMassEntry");
        static final Method BLOCK_ENTRY = method(type("mass.MassRegistry"), "getBlockMass", Block.class, BlockState.class);
        static final Method BASE_MASS = method(ENTRY, "getBaseMass");
        static final Method INCLUDE_INVENTORY = method(ENTRY, "includeContainerMass");
        static final Method INVENTORY_MASS = method(type("mass.InventoryMassCalculator"), "calculateInventoryMassOnly",
                BlockEntity.class, ENTRY);
        static final Method COPYCAT_MASS = method(type("mass.CopycatMassHelper"), "getCopycatMass",
                BlockGetter.class, BlockPos.class, BlockState.class);

        private static Class<?> type(String name) {
            try {
                return Class.forName(PACKAGE + name, false, Api.class.getClassLoader());
            } catch (ClassNotFoundException e) {
                throw new IllegalStateException("Missing Pondus class " + name, e);
            }
        }

        private static Method method(Class<?> owner, String name, Class<?>... args) {
            try {
                return owner.getMethod(name, args);
            } catch (NoSuchMethodException e) {
                throw new IllegalStateException("Missing Pondus method " + name, e);
            }
        }
    }
}
