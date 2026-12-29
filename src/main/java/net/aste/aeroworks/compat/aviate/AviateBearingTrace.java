package net.aste.aeroworks.compat.aviate;

import dev.ryanhcode.sable.sublevel.SubLevel;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Locale;
import java.util.Map;
import net.aste.aeroworks.Aeroworks;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.joml.Quaterniond;

@EventBusSubscriber(modid = Aeroworks.MODID)
public final class AviateBearingTrace {
    private static final Duration WINDOW = Duration.ofSeconds(45);
    private static final int MAX_SAMPLES = 12_000;
    private static final int HEARTBEAT_TICKS = 5;
    private static volatile Capture running;

    private AviateBearingTrace() {}

    public interface Endpoint {
        boolean torsioned();
        boolean torsionServoOffsetKnown();
    }

    public interface Swivel {
        void aeroworks$tracePose(BlockEntity endpoint, boolean offsetKnown);
    }

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        if (!ModList.get().isLoaded("create_aviate")) return;
        event.getDispatcher().register(Commands.literal("aeroworks")
                .then(Commands.literal("bearingtrace").requires(source -> source.hasPermission(2)
                                || source.getEntity() instanceof ServerPlayer player
                                && source.getServer().isSingleplayerOwner(player.getGameProfile()))
                        .then(Commands.literal("start").executes(context -> start(context.getSource())))
                        .then(Commands.literal("stop").executes(context -> stop(context.getSource())))));
    }

    private static int start(CommandSourceStack source) {
        if (running != null) {
            source.sendFailure(Component.translatable("aeroworks.bearingtrace.active"));
            return 0;
        }
        running = new Capture(source.getLevel(), source);
        source.sendSuccess(() -> Component.translatable("aeroworks.bearingtrace.started", WINDOW.toSeconds()), false);
        return 1;
    }

    private static int stop(CommandSourceStack source) {
        Capture capture = running;
        if (capture == null) {
            source.sendFailure(Component.translatable("aeroworks.bearingtrace.inactive"));
            return 0;
        }
        return finish(capture, source, "command") ? 1 : 0;
    }

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post event) {
        Capture capture = running;
        if (capture == null || capture.level.getServer() != event.getServer()) return;
        if (capture.samples.size() >= MAX_SAMPLES) {
            finish(capture, capture.source, "sample_limit");
        } else if (System.nanoTime() - capture.started >= WINDOW.toNanos()) {
            finish(capture, capture.source, "timeout");
        }
    }

    @SubscribeEvent
    public static void onStop(ServerStoppingEvent event) {
        Capture capture = running;
        if (capture != null && capture.level.getServer() == event.getServer()) {
            finish(capture, capture.source, "server_stop");
        }
    }

    private static boolean finish(Capture capture, CommandSourceStack recipient, String reason) {
        running = null;
        capture.samples.add("# end=" + reason + " tick=" + capture.level.getGameTime());
        try {
            Path logs = Files.createDirectories(FMLPaths.GAMEDIR.get().resolve("logs"));
            Path file = Files.createTempFile(logs, "aeroworks-bearing-trace-", ".log");
            Files.write(file, capture.samples);
            String relativePath = "logs/" + file.getFileName();
            Aeroworks.LOGGER.info("Saved Aviate bearing trace to {}", relativePath);
            recipient.sendSuccess(() -> Component.translatable("aeroworks.bearingtrace.saved", relativePath), false);
            return true;
        } catch (IOException e) {
            Aeroworks.LOGGER.error("Could not save Aviate bearing trace", e);
            recipient.sendFailure(Component.translatable("aeroworks.bearingtrace.failed"));
            return false;
        }
    }

    public static boolean active(BlockEntity block) {
        return capture(block) != null;
    }

    private static Capture capture(BlockEntity block) {
        Capture capture = running;
        return capture != null && block.getLevel() == capture.level && capture.level.getServer().isSameThread()
                && capture.samples.size() < MAX_SAMPLES ? capture : null;
    }

    public static void key(BlockEntity typewriter, boolean pressed, boolean published) {
        Capture capture = capture(typewriter);
        if (capture != null) {
            capture.record(typewriter, published ? "key_published" : "key_received",
                    pressed ? "action=press" : "action=release", true);
        }
    }

    public static void input(BlockEntity endpoint, boolean simulated, int left, int right, int power, float rpm,
            boolean paused) {
        Capture capture = capture(endpoint);
        if (capture == null) return;
        capture.record(endpoint, "bearing_input", format(
                "mode=%s left=%d right=%d power=%d rpm=%.2f paused=%s",
                simulated ? "simulated_swivel" : "contraption", left, right, power, rpm, paused), false);
    }

    public static void spring(BlockEntity endpoint, boolean installed, boolean simulated) {
        Capture capture = capture(endpoint);
        if (capture == null) return;
        capture.record(endpoint, "spring", "installed=" + installed
                + " mode=" + (simulated ? "simulated_swivel" : "contraption"), true);
    }

    public static void springTarget(BlockEntity endpoint, float oldAngle, float angle, int limit) {
        Capture capture = capture(endpoint);
        if (capture != null) {
            capture.record(endpoint, "spring_step", format("previous_deg=%.2f heading_deg=%.2f limit_deg=%d",
                    oldAngle, angle, limit), false);
        }
    }

    public static void attachSwivel(BlockEntity endpoint, BlockEntity swivel) {
        Capture capture = capture(endpoint);
        if (capture != null) capture.swivels.put(swivel, endpoint);
    }

    public static void detachSwivel(BlockEntity endpoint, BlockEntity swivel) {
        Capture capture = capture(endpoint);
        if (capture != null) capture.swivels.remove(swivel);
    }

    public static void motor(BlockEntity swivel, double goal, double stiffness, double damping) {
        Capture capture = running;
        if (capture == null || !capture.level.getServer().isSameThread()) return;
        BlockEntity endpoint = capture.swivels.get(swivel);
        if (endpoint != null && capture(endpoint) != null) {
            capture.record(endpoint, "hinge_motor", format("goal_deg=%.2f kp=%.2f kd=%.2f",
                    Math.toDegrees(goal), stiffness, damping), false);
        }
    }

    public static void pose(BlockEntity endpoint, Direction axis, SubLevel parent, SubLevel child, double target,
            boolean assembled, boolean validHandle, boolean offsetKnown) {
        Capture capture = capture(endpoint);
        if (capture == null) return;
        double actual = child == null ? Double.NaN : axisAngle(axis, parent, child);
        capture.record(endpoint, "hinge_pose", format(
                "parent=%s child=%s assembled=%s constraint_valid=%s offset_known=%s target_deg=%.2f pose_deg=%.2f",
                parent == null ? "world" : parent.getUniqueId(), child == null ? "missing" : child.getUniqueId(),
                assembled, validHandle, offsetKnown, target, actual), false);
    }

    private static double axisAngle(Direction axis, SubLevel parent, SubLevel child) {
        Quaterniond relative = new Quaterniond();
        if (parent != null) relative.set(parent.logicalPose().orientation()).conjugate();
        relative.mul(child.logicalPose().orientation());
        double signedAxis = relative.x * axis.getStepX() + relative.y * axis.getStepY() + relative.z * axis.getStepZ();
        if (Math.hypot(signedAxis, relative.w) < 1e-8) return Double.NaN;
        return Math.IEEEremainder(Math.toDegrees(2 * Math.atan2(signedAxis, relative.w)), 360.0);
    }

    public static void attachContraption(BlockEntity endpoint, Entity contraption) {
        Capture capture = capture(endpoint);
        if (capture != null) capture.contraptions.put(contraption, endpoint);
    }

    public static void contraptionAngle(Entity entity, float angle) {
        Capture capture = running;
        if (capture == null || entity.level() != capture.level) return;
        BlockEntity endpoint = capture.contraptions.get(entity);
        if (endpoint != null && ((Endpoint) endpoint).torsioned() && capture(endpoint) != null) {
            capture.record(endpoint, "contraption_angle", format("entity=%d angle_deg=%.2f", entity.getId(), angle), false);
        }
    }

    private static String format(String line, Object... args) {
        return String.format(Locale.ROOT, line, args);
    }

    private record Stage(int node, String name) {}
    private record Sample(long tick, String value) {}

    private static final class Capture {
        final ServerLevel level;
        final CommandSourceStack source;
        final long started = System.nanoTime();
        final ArrayList<String> samples = new ArrayList<>();
        final Map<BlockEntity, Integer> nodes = new IdentityHashMap<>();
        final Map<BlockEntity, BlockEntity> swivels = new IdentityHashMap<>();
        final Map<Entity, BlockEntity> contraptions = new IdentityHashMap<>();
        final Map<Stage, Sample> previous = new HashMap<>();

        Capture(ServerLevel level, CommandSourceStack source) {
            this.level = level;
            this.source = source;
            samples.add("# AeroWorks Aviate bearing trace v1 dimension=" + level.dimension().location());
            samples.add("# ms=elapsed real time; tick=server game time; pos=block position in world or plot storage");
            samples.add("# hinge_pose is sampled after the drive call and uses the latest Sable pose relative to the parent.");
            samples.add("# pose_deg is a relative twist with an arbitrary zero. Compare changes, not absolute motor angles.");
        }

        void record(BlockEntity block, String name, String values, boolean event) {
            long tick = level.getGameTime();
            int node = nodes.computeIfAbsent(block, key -> {
                int id = nodes.size() + 1;
                samples.add("# node=" + id + " block=" + BuiltInRegistries.BLOCK.getKey(key.getBlockState().getBlock())
                        + " pos=" + key.getBlockPos().toShortString().replace(", ", ","));
                return id;
            });
            Stage stage = new Stage(node, name);
            Sample last = previous.get(stage);
            if (!event && last != null && last.value.equals(values) && tick - last.tick < HEARTBEAT_TICKS) return;
            previous.put(stage, new Sample(tick, values));
            samples.add(format("t=%d ms=%d node=%d stage=%s %s",
                    tick, (System.nanoTime() - started) / 1_000_000, node, name, values));
        }
    }
}
