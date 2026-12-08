package com.sca.xenon.bench;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
//? if >=1.21.9 {
/*import net.minecraft.core.ClientAsset;
import net.minecraft.world.entity.player.PlayerModelType;
*///?}

import java.util.ArrayList;
import java.util.List;

public final class SyntheticSkins {

    private static final List<PlayerSkin> CACHE = new ArrayList<>();

    private SyntheticSkins() {
    }

    public static PlayerSkin get(int index) {
        while (CACHE.size() <= index) {
            CACHE.add(create(CACHE.size()));
        }
        return CACHE.get(index);
    }

    private static PlayerSkin create(int index) {
        NativeImage image = new NativeImage(64, 64, false);
        int seed = mix(index + 1);
        for (int y = 0; y < 64; y++) {
            for (int x = 0; x < 64; x++) {
                int h = mix(seed ^ (x * 374761393) ^ (y * 668265263));
                int r = 40 + ((h) & 0x7F);
                int g = 40 + ((h >>> 8) & 0x7F);
                int b = 40 + ((h >>> 16) & 0x7F);
                image.setPixel(x, y, 0xFF000000 | (r << 16) | (g << 8) | b);
            }
        }

        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("xenon", "bench/skin_" + index);
        DynamicTexture texture = new DynamicTexture(() -> "xenon-bench-skin-" + index, image);
        Minecraft.getInstance().getTextureManager().register(id, texture);

        //? if >=1.21.9 {
        /*ClientAsset.Texture body = new ClientAsset.ResourceTexture(id, id);
        return new PlayerSkin(body, null, null, PlayerModelType.WIDE, false);
        *///?} else
        return new PlayerSkin(id, null, null, null, PlayerSkin.Model.WIDE, false);
    }

    private static int mix(int x) {
        x ^= x >>> 16;
        x *= 0x7feb352d;
        x ^= x >>> 15;
        x *= 0x846ca68b;
        x ^= x >>> 16;
        return x;
    }
}
