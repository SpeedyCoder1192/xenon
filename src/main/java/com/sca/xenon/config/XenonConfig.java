package com.sca.xenon.config;

public class XenonConfig {

    public boolean enabled = true;

    public boolean lodOuterLayer = true;

    public double lodOuterLayerDistance = 24.0;

    public boolean lodArmorTrim = true;

    public double lodArmorTrimDistance = 32.0;

    public boolean lodCape = true;

    public double lodCapeDistance = 40.0;

    public boolean lodHeldItem = true;

    public double lodHeldItemDistance = 48.0;

    public boolean nametagCullEnabled = true;

    public double nametagDistance = 32.0;

    public boolean atlasEnabled = false;

    public boolean debugHud = false;

    public boolean logCompat = true;

    public static final double MIN_SAFE_DISTANCE = 16.0;

    public void sanitise() {
        lodOuterLayerDistance = clampDistance(lodOuterLayerDistance, 24.0);
        lodArmorTrimDistance = clampDistance(lodArmorTrimDistance, 32.0);
        lodCapeDistance = clampDistance(lodCapeDistance, 40.0);
        lodHeldItemDistance = clampDistance(lodHeldItemDistance, 48.0);
        nametagDistance = clampDistance(nametagDistance, 32.0);
    }

    private static double clampDistance(double value, double fallback) {
        if (Double.isNaN(value) || Double.isInfinite(value)) return fallback;
        if (value < MIN_SAFE_DISTANCE) return MIN_SAFE_DISTANCE;
        if (value > 512.0) return 512.0;
        return value;
    }
}
