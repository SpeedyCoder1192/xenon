package com.sca.xenon;

import com.sca.xenon.bench.AutoBench;
import com.sca.xenon.bench.BenchmarkRunner;
import com.sca.xenon.command.XenonCommand;
import com.sca.xenon.compat.CompatPolicy;
import com.sca.xenon.config.ConfigManager;
import com.sca.xenon.config.FeatureOverride;
import com.sca.xenon.hud.XenonHud;
import com.sca.xenon.profile.FrameProfiler;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Xenon implements ClientModInitializer {

    public static final String MOD_ID = "xenon";
    public static final Logger LOG = LoggerFactory.getLogger("Xenon");

    @Override
    public void onInitializeClient() {
        ConfigManager.load();
        FeatureOverride.applyFromSystemProperty();
        CompatPolicy.evaluate();

        XenonCommand.register();
        XenonHud.register();
        if (BuildFlags.INCLUDE_BENCH) {
            AutoBench.init();
        }

        FrameProfiler.setEnabled(ConfigManager.get().debugHud);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (BuildFlags.INCLUDE_BENCH) {
                BenchmarkRunner.tick();
                AutoBench.tick();
            }
        });

        LOG.info("Xenon ready.");
    }
}
