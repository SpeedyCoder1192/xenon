package com.sca.xenon.compat;

import net.fabricmc.loader.api.FabricLoader;

public enum KnownMod {
    SODIUM("Sodium", "sodium"),
    IRIS("Iris", "iris", "oculus", "irisshaders"),
    ENTITY_CULLING("Entity Culling", "entityculling"),
    IMMEDIATELY_FAST("ImmediatelyFast", "immediatelyfast"),
    SKIN_LAYERS_3D("3D Skin Layers", "skinlayers3d", "3dskinlayers"),
    ETF("Entity Texture Features", "entity_texture_features", "entitytexturefeatures"),
    EMF("Entity Model Features", "entity_model_features", "entitymodelfeatures"),
    MODERNFIX("ModernFix", "modernfix"),
    FERRITECORE("FerriteCore", "ferritecore"),
    LITHIUM("Lithium", "lithium");

    private final String displayName;
    private final String[] ids;

    KnownMod(String displayName, String... ids) {
        this.displayName = displayName;
        this.ids = ids;
    }

    public String displayName() {
        return displayName;
    }

    public String presentAs() {
        for (String id : ids) {
            if (FabricLoader.getInstance().isModLoaded(id)) return id;
        }
        return null;
    }

    public boolean isPresent() {
        return presentAs() != null;
    }
}
