package com.sca.xenon.hud;

import com.sca.xenon.BuildFlags;
import com.sca.xenon.bench.BenchmarkRunner;
import com.sca.xenon.compat.CompatPolicy;
import com.sca.xenon.compat.Feature;
import com.sca.xenon.config.ConfigManager;
import com.sca.xenon.profile.FrameProfiler;
import com.sca.xenon.render.PlayerLod;
//? if >=1.21.6 {
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
//?} else
/*import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;*/
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class XenonHud {

    private static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("xenon", "debug_hud");
    private static final int TEXT = 0xFFE0E0E0;
    private static final int HEADER = 0xFF7FD4FF;
    private static final int BACKDROP = 0x90000000;

    private XenonHud() {
    }

    public static void register() {
        //? if >=1.21.6 {
        HudElementRegistry.addLast(ID, XenonHud::render);
        //?} else
        /*HudRenderCallback.EVENT.register(XenonHud::render);*/
    }

    private static void render(GuiGraphics graphics, DeltaTracker delta) {
        if (!ConfigManager.get().debugHud) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.getDebugOverlay().showDebugScreen()) return;

        FrameProfiler.Frame frame = FrameProfiler.last();
        List<String> lines = new ArrayList<>();
        lines.add("Xenon " + (ConfigManager.get().enabled ? "on" : "off"));
        lines.add(String.format(Locale.ROOT, "players rendered  %d", frame.playersRendered()));
        //? if >=26.2 {
        /*lines.add("immediate draws   not counted on this version");
        *///?} else {
        lines.add(String.format(Locale.ROOT, "immediate draws   %d  (players %d)",
                frame.drawCalls(), frame.drawCallsInPlayers()));
        //?}
        lines.add(String.format(Locale.ROOT, "frame             %.2f ms", frame.frameMs()));
        lines.add(String.format(Locale.ROOT, "player render     %.2f ms  (%.1f%%)",
                frame.playerMs(), frame.playerSharePercent()));
        lines.add(String.format(Locale.ROOT, "dropped: outer %d  trim %d  cape %d  item %d  tag %d",
                PlayerLod.outerLayerDroppedLastFrame(), PlayerLod.trimDroppedLastFrame(),
                PlayerLod.capeDroppedLastFrame(), PlayerLod.heldItemDroppedLastFrame(),
                PlayerLod.nameTagDroppedLastFrame()));
        lines.add("");
        for (Feature feature : Feature.values()) {
            String reason = CompatPolicy.blockReason(feature);
            String state = CompatPolicy.isActive(feature) ? "on" : (reason != null ? "blocked" : "off");
            lines.add(String.format(Locale.ROOT, "%-18s %s", feature.name().toLowerCase(Locale.ROOT), state));
        }
        if (BuildFlags.INCLUDE_BENCH && BenchmarkRunner.isRunning()) {
            lines.add("");
            lines.add("bench: " + BenchmarkRunner.status());
        }

        int width = 0;
        for (String line : lines) {
            width = Math.max(width, mc.font.width(line));
        }
        int x = 4;
        int y = 4;
        int lineHeight = mc.font.lineHeight + 1;
        graphics.fill(x - 2, y - 2, x + width + 2, y + lines.size() * lineHeight, BACKDROP);
        for (int i = 0; i < lines.size(); i++) {
            graphics.drawString(mc.font, lines.get(i), x, y + i * lineHeight, i == 0 ? HEADER : TEXT);
        }
    }
}
