package com.sca.xenon.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.sca.xenon.BuildFlags;
import com.sca.xenon.atlas.XenonAtlas;
import com.sca.xenon.bench.BenchmarkRunner;
import com.sca.xenon.compat.CompatPolicy;
import com.sca.xenon.compat.Feature;
import com.sca.xenon.config.ConfigManager;
import com.sca.xenon.config.XenonConfig;
import com.sca.xenon.profile.FrameProfiler;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.network.chat.Component;

import java.util.Locale;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;

public final class XenonCommand {

    private XenonCommand() {
    }

    public static void register() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> {
            LiteralArgumentBuilder<FabricClientCommandSource> root = literal("xenon")
                    .executes(ctx -> status(ctx.getSource()))
                    .then(literal("status").executes(ctx -> status(ctx.getSource())))
                    .then(literal("reload").executes(ctx -> {
                        ConfigManager.load();
                        CompatPolicy.evaluate();
                        XenonAtlas.reset();
                        reply(ctx.getSource(), "Config reloaded.");
                        return 1;
                    }))
                    .then(literal("hud").executes(ctx -> {
                        XenonConfig cfg = ConfigManager.get();
                        cfg.debugHud = !cfg.debugHud;
                        ConfigManager.save();
                        boolean benchRunning = BuildFlags.INCLUDE_BENCH && BenchmarkRunner.isRunning();
                        FrameProfiler.setEnabled(cfg.debugHud || benchRunning);
                        reply(ctx.getSource(), "Debug HUD " + (cfg.debugHud ? "on" : "off"));
                        return 1;
                    }))
                    .then(literal("toggle").executes(ctx -> {
                        XenonConfig cfg = ConfigManager.get();
                        cfg.enabled = !cfg.enabled;
                        ConfigManager.save();
                        reply(ctx.getSource(), "Xenon " + (cfg.enabled ? "enabled" : "disabled"));
                        return 1;
                    }));
            if (BuildFlags.INCLUDE_BENCH) {
                root.then(literal("bench")
                        .then(literal("stop").executes(ctx -> {
                            BenchmarkRunner.abort();
                            return 1;
                        }))
                        .then(literal("sweep")
                                .executes(ctx -> startSweep(ctx.getSource(), "run"))
                                .then(argument("label", StringArgumentType.word())
                                        .executes(ctx -> startSweep(ctx.getSource(),
                                                StringArgumentType.getString(ctx, "label")))))
                        .then(argument("players", IntegerArgumentType.integer(0, 500))
                                .executes(ctx -> {
                                    int n = IntegerArgumentType.getInteger(ctx, "players");
                                    bindSink(ctx.getSource());
                                    BenchmarkRunner.start(new int[]{n}, "n" + n, false);
                                    return 1;
                                })));
            }
            dispatcher.register(root);
        });
    }

    private static int startSweep(FabricClientCommandSource source, String label) {
        if (BuildFlags.INCLUDE_BENCH) {
            bindSink(source);
            BenchmarkRunner.start(null, label, false);
        }
        return 1;
    }

    private static void bindSink(FabricClientCommandSource source) {
        if (BuildFlags.INCLUDE_BENCH) {
            BenchmarkRunner.setChatSink(message -> reply(source, message));
        }
    }

    private static int status(FabricClientCommandSource source) {
        XenonConfig cfg = ConfigManager.get();
        reply(source, "Xenon " + (cfg.enabled ? "enabled" : "disabled") + ", MC 1.21.8");
        for (Feature feature : Feature.values()) {
            String reason = CompatPolicy.blockReason(feature);
            String state = CompatPolicy.isActive(feature)
                    ? "on"
                    : reason != null ? "blocked by " + reason : "off";
            reply(source, "  " + feature.name().toLowerCase(Locale.ROOT) + ": " + state);
        }
        FrameProfiler.Frame frame = FrameProfiler.last();
        if (FrameProfiler.isEnabled()) {
            reply(source, String.format(Locale.ROOT,
                    "  last frame: %d players, %d draws, %.2f ms player render",
                    frame.playersRendered(), frame.drawCalls(), frame.playerMs()));
        } else {
            reply(source, "  profiler idle (enable with /xenon hud)");
        }
        return 1;
    }

    private static void reply(FabricClientCommandSource source, String message) {
        source.sendFeedback(Component.literal("[Xenon] " + message));
    }
}
