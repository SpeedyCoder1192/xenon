package com.sca.xenon.render;

import com.sca.xenon.compat.CompatPolicy;
import com.sca.xenon.compat.Feature;
import com.sca.xenon.config.ConfigManager;
import com.sca.xenon.config.XenonConfig;
import net.minecraft.client.renderer.entity.state.PlayerRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;

public final class PlayerLod {

    private static int outerLayerDropped;
    private static int trimDropped;
    private static int capeDropped;
    private static int heldItemDropped;
    private static int nameTagDropped;

    private static int outerLayerLast;
    private static int trimLast;
    private static int capeLast;
    private static int heldItemLast;
    private static int nameTagLast;

    private PlayerLod() {
    }

    public static void apply(PlayerRenderState state) {
        XenonConfig cfg = ConfigManager.get();
        if (!cfg.enabled) return;

        double distSq = state.distanceToCameraSq;
        if (distSq <= XenonConfig.MIN_SAFE_DISTANCE * XenonConfig.MIN_SAFE_DISTANCE) return;

        if (beyond(distSq, cfg.lodOuterLayerDistance) && CompatPolicy.isActive(Feature.OUTER_LAYER_LOD)) {
            state.showHat = false;
            state.showJacket = false;
            state.showLeftPants = false;
            state.showRightPants = false;
            state.showLeftSleeve = false;
            state.showRightSleeve = false;
            outerLayerDropped++;
        }

        if (beyond(distSq, cfg.lodArmorTrimDistance) && CompatPolicy.isActive(Feature.ARMOR_TRIM_LOD)) {
            boolean any = stripTrim(state.headEquipment);
            any |= stripTrim(state.chestEquipment);
            any |= stripTrim(state.legsEquipment);
            any |= stripTrim(state.feetEquipment);
            if (any) trimDropped++;
        }

        if (beyond(distSq, cfg.lodCapeDistance) && CompatPolicy.isActive(Feature.CAPE_LOD)) {
            state.showCape = false;
            capeDropped++;
        }

        if (beyond(distSq, cfg.lodHeldItemDistance) && CompatPolicy.isActive(Feature.HELD_ITEM_LOD)) {
            state.headItem.clear();
            state.heldOnHead.clear();
        }

        if (state.nameTag != null
                && beyond(distSq, cfg.nametagDistance)
                && CompatPolicy.isActive(Feature.NAMETAG_CULL)) {
            state.nameTag = null;
            nameTagDropped++;
        }
    }

    public static boolean shouldSkipHeldItems(double distSq) {
        XenonConfig cfg = ConfigManager.get();
        if (!cfg.enabled) return false;
        if (distSq <= XenonConfig.MIN_SAFE_DISTANCE * XenonConfig.MIN_SAFE_DISTANCE) return false;
        if (!beyond(distSq, cfg.lodHeldItemDistance)) return false;
        return CompatPolicy.isActive(Feature.HELD_ITEM_LOD);
    }

    public static void countHeldItemSkip() {
        heldItemDropped++;
    }

    public static boolean shouldSkipWings(double distSq) {
        XenonConfig cfg = ConfigManager.get();
        if (!cfg.enabled) return false;
        if (distSq <= XenonConfig.MIN_SAFE_DISTANCE * XenonConfig.MIN_SAFE_DISTANCE) return false;
        if (!beyond(distSq, cfg.lodCapeDistance)) return false;
        return CompatPolicy.isActive(Feature.CAPE_LOD);
    }

    private static boolean stripTrim(ItemStack stack) {
        if (stack.isEmpty() || stack.get(DataComponents.TRIM) == null) return false;
        stack.remove(DataComponents.TRIM);
        return true;
    }

    private static boolean beyond(double distSq, double distance) {
        return distSq > distance * distance;
    }

    public static void endFrame() {
        outerLayerLast = outerLayerDropped;
        trimLast = trimDropped;
        capeLast = capeDropped;
        heldItemLast = heldItemDropped;
        nameTagLast = nameTagDropped;
        outerLayerDropped = 0;
        trimDropped = 0;
        capeDropped = 0;
        heldItemDropped = 0;
        nameTagDropped = 0;
    }

    public static int outerLayerDroppedLastFrame() {
        return outerLayerLast;
    }

    public static int trimDroppedLastFrame() {
        return trimLast;
    }

    public static int capeDroppedLastFrame() {
        return capeLast;
    }

    public static int heldItemDroppedLastFrame() {
        return heldItemLast;
    }

    public static int nameTagDroppedLastFrame() {
        return nameTagLast;
    }
}
