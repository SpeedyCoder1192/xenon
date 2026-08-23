package com.sca.xenon.bench;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Arrays;
import java.util.Locale;

public final class AutoBench {

    private static final Logger LOG = LoggerFactory.getLogger("Xenon/AutoBench");

    private static final int SETTLE_TICKS = 200;
    private static final int COMMAND_TICK = 40;

    private static final String[] SETUP_COMMANDS = {
            "gamerule doDaylightCycle false",
            "gamerule doWeatherCycle false",
            "gamerule doMobSpawning false",
            "gamerule randomTickSpeed 0",
            "gamerule sendCommandFeedback false",
            "time set noon",
            "weather clear",
            "kill @e[type=!minecraft:player]",
            "gamemode creative",
    };

    private enum Phase {OFF, WAIT_TITLE, WAIT_WORLD, SETTLE, DONE}

    private static Phase phase = Phase.OFF;
    private static int[] sweep;
    private static String label = "auto";
    private static boolean quit;
    private static String[] variants = {""};
    private static int ticks;

    private AutoBench() {
    }

    public static void init() {
        String spec = System.getProperty("xenon.autobench");
        if (spec == null || spec.isBlank()) return;

        if (spec.equalsIgnoreCase("sweep")) {
            sweep = null;
        } else {
            try {
                sweep = Arrays.stream(spec.split(",")).map(String::trim)
                        .filter(s -> !s.isEmpty()).mapToInt(Integer::parseInt).toArray();
            } catch (NumberFormatException e) {
                LOG.warn("Bad xenon.autobench value '{}'; expected 'sweep' or a comma-separated "
                        + "list of player counts. Auto-benchmark disabled.", spec);
                return;
            }
        }
        label = System.getProperty("xenon.autobench.label", "auto")
                .replaceAll("[^A-Za-z0-9_.-]", "_").toLowerCase(Locale.ROOT);
        quit = Boolean.parseBoolean(System.getProperty("xenon.autobench.quit", "false"));

        String variantSpec = System.getProperty("xenon.autobench.variants", "");
        if (!variantSpec.isBlank()) {
            variants = Arrays.stream(variantSpec.split(";")).map(String::trim)
                    .filter(s -> !s.isEmpty()).toArray(String[]::new);
        }

        phase = Phase.WAIT_TITLE;
        LOG.info("Auto-benchmark armed: spec={} label={} variants={} quit={}",
                spec, label, Arrays.toString(variants), quit);
    }

    public static void tick() {
        if (phase == Phase.OFF || phase == Phase.DONE) return;
        Minecraft mc = Minecraft.getInstance();

        switch (phase) {
            case WAIT_TITLE -> {
                if (mc.getOverlay() != null || !(mc.screen instanceof TitleScreen)) return;
                if (BenchWorld.exists()) {
                    BenchWorld.open();
                } else {
                    BenchWorld.create();
                }
                phase = Phase.WAIT_WORLD;
                ticks = 0;
            }
            case WAIT_WORLD -> {
                if (mc.level == null || mc.player == null || mc.screen != null) return;
                phase = Phase.SETTLE;
                ticks = 0;
            }
            case SETTLE -> {
                ticks++;
                if (ticks == COMMAND_TICK && mc.player != null) {
                    for (String command : SETUP_COMMANDS) {
                        mc.player.connection.sendCommand(command);
                    }
                    LOG.info("Benchmark environment normalised.");
                }
                if (ticks >= SETTLE_TICKS) {
                    phase = Phase.DONE;
                    BenchmarkRunner.setChatSink(message -> LOG.info("{}", message));
                    BenchmarkRunner.setVariants(variants);
                    BenchmarkRunner.start(sweep, label, quit);
                }
            }
            default -> {
            }
        }
    }
}
