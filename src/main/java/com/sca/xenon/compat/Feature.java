package com.sca.xenon.compat;

public enum Feature {
    OUTER_LAYER_LOD("outer skin layer LOD"),
    ARMOR_TRIM_LOD("armor trim LOD"),
    CAPE_LOD("cape/elytra LOD"),
    HELD_ITEM_LOD("held item LOD"),
    NAMETAG_CULL("nametag culling"),
    SKIN_ATLAS("skin atlasing");

    private final String description;

    Feature(String description) {
        this.description = description;
    }

    public String description() {
        return description;
    }
}
