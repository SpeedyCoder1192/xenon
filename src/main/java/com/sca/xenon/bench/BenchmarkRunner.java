package com.sca.xenon.bench;

import com.sca.xenon.compat.CompatPolicy;
import com.sca.xenon.compat.Feature;
import com.sca.xenon.config.ConfigManager;
import com.sca.xenon.config.FeatureOverride;
import com.sca.xenon.profile.FrameProfiler;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

public final class BenchmarkRunner {

    private static final Logger LOG = LoggerFactory.getLogger("Xenon/Bench");

    private static final int[] DEFAULT_SWEEP = {0, 10, 25, 50, 100};
    private static final int SETTLE_TICKS = 20;
    private static final int WARMUP_TICKS = 60;
    private static final int RECORD_TICKS = 200;
    private static final int MAX_FRAMES = 60_000;
    private static final int UNLIMITED_FPS = 260;
    private static final int FREEZE_TICKS = 20;

    private static final boolean SCREENSHOTS =
            Boolean.parseBoolean(System.getProperty("xenon.bench.screenshot", "false"));

    private enum Phase {IDLE, SETTLE, WARMUP, RECORD, SHOT}

    private static Phase phase = Phase.IDLE;
    private static int[] sweep = DEFAULT_SWEEP;
    private static int index;
    private static int ticks;
    private static String label = "baseline";
    private static boolean quitWhenDone;
    private static FrameStats stats;
    private static boolean stepThrottled;

    private static String[] variants = {""};
    private static int variantIndex;
    private static final List<Row> ROWS = new ArrayList<>();
    private static Consumer<String> chat = message -> {
    };

    private BenchmarkRunner() {
    }

    public static boolean isRunning() {
        return phase != Phase.IDLE;
    }

    public static void setVariants(String[] specs) {
        variants = specs != null && specs.length > 0 ? specs : new String[]{""};
    }

    public static void setChatSink(Consumer<String> sink) {
        chat = sink;
    }

    public static void start(int[] counts, String runLabel, boolean quitAfter) {
        if (phase != Phase.IDLE) {
            say("A benchmark is already running.");
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            say("Join a world first.");
            return;
        }
        sweep = counts != null && counts.length > 0 ? counts : DEFAULT_SWEEP;
        label = runLabel;
        quitWhenDone = quitAfter;
        index = 0;
        ticks = 0;
        ROWS.clear();
        FakeCrowd.anchor();
        FrameProfiler.setEnabled(true);
        phase = Phase.SETTLE;
        say("Benchmark " + label + " started: " + sweep.length + " steps, about "
                + estimateSeconds() + "s.");
        LOG.info("Benchmark {} started; sweep = {}", label, Arrays.toString(sweep));
    }

    public static void abort() {
        if (phase == Phase.IDLE) return;
        FrameProfiler.setListener(null);
        FakeCrowd.clear();
        phase = Phase.IDLE;
        FrameProfiler.setEnabled(ConfigManager.get().debugHud);
        say("Benchmark aborted.");
    }

    public static void tick() {
        if (phase == Phase.IDLE) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            abort();
            return;
        }

        mc.getFramerateLimitTracker().onInputReceived();

        FakeCrowd.tick();
        ticks++;

        switch (phase) {
            case SETTLE -> {
                if (ticks == 1) {
                    FakeCrowd.spawn(sweep[index]);
                    variantIndex = 0;
                }
                if (ticks >= SETTLE_TICKS) {
                    applyVariant();
                    phase = Phase.WARMUP;
                    ticks = 0;
                }
            }
            case WARMUP -> {
                if (ticks >= WARMUP_TICKS) {
                    stats = new FrameStats(MAX_FRAMES);
                    FrameProfiler.setListener(stats::record);
                    stepThrottled = false;
                    phase = Phase.RECORD;
                    ticks = 0;
                }
            }
            case RECORD -> {
                if (mc.getFramerateLimitTracker().getFramerateLimit() < UNLIMITED_FPS
                        || mc.getWindow().isIconified()) {
                    stepThrottled = true;
                }
                if (ticks >= RECORD_TICKS) {
                    FrameProfiler.setListener(null);
                    if (stepThrottled) {
                        LOG.warn("Step with {} players ran while the frame rate was capped or the "
                                + "window was minimised. That row is not a valid measurement.",
                                sweep[index]);
                    }
                    ROWS.add(new Row(sweep[index], variants[variantIndex],
                            stats.summarise(), stepThrottled));
                    stats = null;
                    if (SCREENSHOTS) {
                        FakeCrowd.setFrozen(true);
                        phase = Phase.SHOT;
                        ticks = 0;
                    } else {
                        nextVariant();
                    }
                }
            }
            case SHOT -> {
                if (ticks >= FREEZE_TICKS) {
                    grabScreenshot(sweep[index], variants[variantIndex]);
                    FakeCrowd.setFrozen(false);
                    nextVariant();
                }
            }
            default -> {
            }
        }
    }

    private static void nextVariant() {
        variantIndex++;
        if (variantIndex < variants.length) {
            applyVariant();
            phase = Phase.WARMUP;
            ticks = 0;
            return;
        }
        variantIndex = 0;
        index++;
        if (index >= sweep.length) {
            finish();
        } else {
            phase = Phase.SETTLE;
            ticks = 0;
        }
    }

    private static void applyVariant() {
        FakeCrowd.resetPhase();
        FeatureOverride.apply(variants[variantIndex]);
        CompatPolicy.evaluate();
    }

    private static void grabScreenshot(int players, String variant) {
        Minecraft mc = Minecraft.getInstance();
        String name = label + "-" + safe(variant) + "-" + players + ".png";
        //? if >=1.21.6 {
        Screenshot.grab(mc.gameDirectory, name, mc.getMainRenderTarget(), 1,
                message -> LOG.info("Screenshot {}", name));
        //?} else {
        /*Screenshot.grab(mc.gameDirectory, name, mc.getMainRenderTarget(),
                message -> LOG.info("Screenshot {}", name));
        *///?}
    }

    private static String safe(String variant) {
        return variant.replaceAll("[^A-Za-z0-9]+", "_");
    }

    private static void finish() {
        FakeCrowd.clear();
        phase = Phase.IDLE;
        FrameProfiler.setEnabled(ConfigManager.get().debugHud);
        Path out = writeResults();
        LOG.info("--- Xenon benchmark results: {} ---", label);
        for (Row row : ROWS) {
            LOG.info("{}", row.toLogLine());
        }
        say("Benchmark " + label + " done, " + ROWS.size() + " steps written to "
                + (out == null ? "(write failed)" : out.getFileName().toString()));
        if (quitWhenDone) {
            LOG.info("Auto-quit requested; shutting the client down.");
            Minecraft.getInstance().stop();
        }
    }

    private static Path writeResults() {
        Path dir = FabricLoader.getInstance().getGameDir().resolve("xenon-bench");
        String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
        Path file = dir.resolve(label + "-" + stamp + ".csv");
        StringBuilder sb = new StringBuilder();
        sb.append("# label=").append(label)
                .append(" mc=").append(minecraftVersion())
                .append(" xenon_enabled=").append(ConfigManager.get().enabled)
                .append(" lod=").append(CompatPolicy.isActive(Feature.OUTER_LAYER_LOD))
                .append(" nametag_cull=").append(CompatPolicy.isActive(Feature.NAMETAG_CULL))
                .append(" atlas=").append(CompatPolicy.isActive(Feature.SKIN_ATLAS))
                .append('\n');
        sb.append("players,variant,frames,mean_fps,low1pct_fps,mean_frame_ms,p95_frame_ms,p99_frame_ms,")
                .append("mean_render_ms,mean_player_render_ms,mean_other_entity_ms,player_share_pct,immediate_draws_per_frame,")
                .append("player_draws_per_frame,players_per_frame,min_players,max_players,throttled\n");
        for (Row row : ROWS) {
            sb.append(row.toCsv()).append('\n');
        }
        try {
            Files.createDirectories(dir);
            Files.writeString(file, sb.toString(), StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
            return file;
        } catch (IOException e) {
            LOG.warn("Could not write {}: {}", file, e.toString());
            return null;
        }
    }

    /**
     * The Minecraft version this run measured. Recorded in the CSV header so a result
     * file is self-describing; the same source tree builds against 1.21.5 through
     * 1.21.8, so this must not be hardcoded.
     */
    private static String minecraftVersion() {
        return FabricLoader.getInstance().getModContainer("minecraft")
                .map(container -> container.getMetadata().getVersion().getFriendlyString())
                .orElse("unknown");
    }

    private static int estimateSeconds() {
        int perVariant = WARMUP_TICKS + RECORD_TICKS + (SCREENSHOTS ? FREEZE_TICKS : 0);
        return sweep.length * (SETTLE_TICKS + variants.length * perVariant) / 20;
    }

    private static void say(String message) {
        chat.accept(message);
    }

    public static String status() {
        if (phase == Phase.IDLE) return "idle";
        return String.format(Locale.ROOT, "%s step %d/%d (%d players) t=%d",
                phase.name().toLowerCase(Locale.ROOT), index + 1, sweep.length, sweep[index], ticks);
    }

    private record Row(int players, String variant, FrameStats.Summary s, boolean throttled) {

        String toCsv() {
            return String.format(Locale.ROOT,
                    "%d,%s,%d,%.2f,%.2f,%.3f,%.3f,%.3f,%.3f,%.3f,%.3f,%.1f,%.1f,%.1f,%.1f,%d,%d,%b",
                    players, variant.isEmpty() ? "config" : variant, s.frames(), s.meanFps(), s.onePercentLowFps(), s.meanFrameMs(),
                    s.p95FrameMs(), s.p99FrameMs(), s.meanRenderMs(), s.meanPlayerRenderMs(),
                    s.meanOtherEntityRenderMs(),
                    s.playerSharePercent(), s.drawCallsPerFrame(), s.playerDrawCallsPerFrame(),
                    s.playersPerFrame(), s.minPlayersRendered(), s.maxPlayersRendered(), throttled);
        }

        String toLogLine() {
            return String.format(Locale.ROOT,
                    "%3d players %-28s | %6.1f fps (1%% low %5.1f) | frame %6.2f ms | render %6.2f ms | "
                            + "player render %6.2f ms (%4.1f%%) | other entities %5.2f ms | immediate draws %6.1f (in players %5.1f) | rendered %d-%d%s",
                    players, variant.isEmpty() ? "(config)" : variant, s.meanFps(), s.onePercentLowFps(), s.meanFrameMs(), s.meanRenderMs(),
                    s.meanPlayerRenderMs(), s.playerSharePercent(), s.meanOtherEntityRenderMs(),
                    s.drawCallsPerFrame(),
                    s.playerDrawCallsPerFrame(), s.minPlayersRendered(), s.maxPlayersRendered(),
                    throttled ? "  << THROTTLED, INVALID" : "");
        }
    }
}
