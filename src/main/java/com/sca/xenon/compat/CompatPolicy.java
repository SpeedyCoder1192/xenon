package com.sca.xenon.compat;

import com.sca.xenon.config.ConfigManager;
import com.sca.xenon.config.XenonConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.EnumMap;
import java.util.Map;

public final class CompatPolicy {

    private static final Logger LOG = LoggerFactory.getLogger("Xenon/Compat");

    private static final Map<Feature, String> blocked = new EnumMap<>(Feature.class);

    private static String lastReported;

    private CompatPolicy() {
    }

    public static void evaluate() {
        blocked.clear();
        XenonConfig cfg = ConfigManager.get();

        String skinLayers = KnownMod.SKIN_LAYERS_3D.presentAs();
        if (skinLayers != null) {
            block(Feature.OUTER_LAYER_LOD, KnownMod.SKIN_LAYERS_3D.displayName()
                    + " (" + skinLayers + ") renders the outer layer itself");
        }

        //? if >=1.21.9 {
        /*block(Feature.SKIN_ATLAS, "Minecraft moved entity rendering to the submit queue in 1.21.9, "
                + "so there is no buffer source left to reroute");
        *///?}

        String etf = KnownMod.ETF.presentAs();
        if (etf != null) {
            block(Feature.SKIN_ATLAS, KnownMod.ETF.displayName()
                    + " (" + etf + ") substitutes entity textures at bind time");
        }
        String emf = KnownMod.EMF.presentAs();
        if (emf != null) {
            block(Feature.SKIN_ATLAS, KnownMod.EMF.displayName()
                    + " (" + emf + ") replaces entity models");
        }

        String iris = KnownMod.IRIS.presentAs();
        if (iris != null) {
            block(Feature.SKIN_ATLAS, KnownMod.IRIS.displayName()
                    + " (" + iris + ") re-binds textures during shadow passes");
        }

        String summary = blocked.toString();
        if (cfg.logCompat && !summary.equals(lastReported)) {
            lastReported = summary;
            report();
        }
    }

    private static void block(Feature feature, String reason) {
        blocked.putIfAbsent(feature, reason);
    }

    public static boolean isActive(Feature feature) {
        XenonConfig cfg = ConfigManager.get();
        if (!cfg.enabled) return false;
        if (blocked.containsKey(feature)) return false;
        return switch (feature) {
            case OUTER_LAYER_LOD -> cfg.lodOuterLayer;
            case ARMOR_TRIM_LOD -> cfg.lodArmorTrim;
            case CAPE_LOD -> cfg.lodCape;
            case HELD_ITEM_LOD -> cfg.lodHeldItem;
            case NAMETAG_CULL -> cfg.nametagCullEnabled;
            case SKIN_ATLAS -> cfg.atlasEnabled;
        };
    }

    public static String blockReason(Feature feature) {
        return blocked.get(feature);
    }

    private static void report() {
        StringBuilder present = new StringBuilder();
        for (KnownMod mod : KnownMod.values()) {
            String id = mod.presentAs();
            if (id != null) {
                if (present.length() > 0) present.append(", ");
                present.append(mod.displayName());
            }
        }
        LOG.info("Detected: {}", present.length() > 0 ? present : "no known optimization or skin mods");

        if (blocked.isEmpty()) {
            LOG.info("No feature conflicts; all user-enabled optimizations are active.");
            return;
        }
        for (Map.Entry<Feature, String> e : blocked.entrySet()) {
            LOG.info("Auto-disabled {} because {}. Everything else stays on.",
                    e.getKey().description(), e.getValue());
        }
    }
}
