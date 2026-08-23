package com.sca.xenon.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

public final class FeatureOverride {

    private static final Logger LOG = LoggerFactory.getLogger("Xenon/Config");

    private FeatureOverride() {
    }

    public static void applyFromSystemProperty() {
        apply(System.getProperty("xenon.features"));
    }

    public static void apply(String spec) {
        if (spec == null || spec.isBlank()) return;

        XenonConfig cfg = ConfigManager.get();
        String normalised = spec.trim().toLowerCase(Locale.ROOT);

        if (normalised.equals("none")) {
            cfg.enabled = false;
            LOG.info("Feature override: everything off (vanilla behaviour).");
            return;
        }

        cfg.enabled = true;
        if (normalised.equals("all")) {
            setAll(cfg, true);
            LOG.info("Feature override: everything on.");
            return;
        }

        Set<String> wanted = new HashSet<>(Arrays.asList(normalised.split("\\s*,\\s*")));
        setAll(cfg, false);
        cfg.lodOuterLayer = wanted.remove("outer");
        cfg.lodArmorTrim = wanted.remove("trim");
        cfg.lodCape = wanted.remove("cape");
        cfg.lodHeldItem = wanted.remove("helditem");
        cfg.nametagCullEnabled = wanted.remove("nametag");
        cfg.atlasEnabled = wanted.remove("atlas");
        wanted.remove("");

        if (!wanted.isEmpty()) {
            LOG.warn("Feature override: unknown names {} ignored. Known names are "
                    + "outer, trim, cape, helditem, nametag, atlas.", wanted);
        }
        LOG.info("Feature override: {}", normalised);
    }

    private static void setAll(XenonConfig cfg, boolean value) {
        cfg.lodOuterLayer = value;
        cfg.lodArmorTrim = value;
        cfg.lodCape = value;
        cfg.lodHeldItem = value;
        cfg.nametagCullEnabled = value;
        cfg.atlasEnabled = value;
    }
}
