package com.sca.xenon.atlas;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.sca.xenon.Xenon;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;

public final class XenonAtlas {

    private static final int SLOT_SIZE = 64;
    private static final int GRID = 16;
    private static final int ATLAS_SIZE = SLOT_SIZE * GRID;
    private static final int MAX_SLOTS = GRID * GRID;

    private static final ResourceLocation LOCATION =
            ResourceLocation.fromNamespaceAndPath(Xenon.MOD_ID, "atlas/player_skins");

    private static final RenderType RENDER_TYPE = RenderType.entityTranslucent(LOCATION);

    private static final Map<ResourceLocation, Slot> SLOTS = new HashMap<>();

    private static NativeImage pixels;
    private static DynamicTexture texture;
    private static int nextSlot;
    private static boolean full;

    private XenonAtlas() {
    }

    public static RenderType renderType() {
        return RENDER_TYPE;
    }

    public static VertexConsumer wrap(VertexConsumer buffer, Slot slot) {
        return new AtlasVertexConsumer(buffer, slot);
    }

    public static Slot slotFor(ResourceLocation skin) {
        Slot existing = SLOTS.get(skin);
        if (existing != null) return existing;
        if (full) return null;

        NativeImage src = pixelsOf(skin);
        if (src == null || src.getWidth() != SLOT_SIZE || src.getHeight() != SLOT_SIZE) return null;

        ensureInitialised();
        int index = nextSlot++;
        int col = index % GRID;
        int row = index / GRID;
        int px = col * SLOT_SIZE;
        int py = row * SLOT_SIZE;
        src.copyRect(pixels, 0, 0, px, py, SLOT_SIZE, SLOT_SIZE, false, false);
        texture.upload();

        Slot slot = new Slot(
                px / (float) ATLAS_SIZE, (px + SLOT_SIZE) / (float) ATLAS_SIZE,
                py / (float) ATLAS_SIZE, (py + SLOT_SIZE) / (float) ATLAS_SIZE);
        SLOTS.put(skin, slot);
        if (nextSlot >= MAX_SLOTS) full = true;
        return slot;
    }

    public static void reset() {
        SLOTS.clear();
        nextSlot = 0;
        full = false;
        if (texture != null) {
            Minecraft.getInstance().getTextureManager().release(LOCATION);
            texture = null;
            pixels = null;
        }
    }

    private static void ensureInitialised() {
        if (texture != null) return;
        pixels = new NativeImage(ATLAS_SIZE, ATLAS_SIZE, false);
        texture = new DynamicTexture(() -> "xenon-atlas", pixels);
        Minecraft.getInstance().getTextureManager().register(LOCATION, texture);
    }

    private static NativeImage pixelsOf(ResourceLocation location) {
        AbstractTexture tex = Minecraft.getInstance().getTextureManager().getTexture(location);
        return tex instanceof DynamicTexture dynamic ? dynamic.getPixels() : null;
    }

    public record Slot(float u0, float u1, float v0, float v1) {
    }
}
