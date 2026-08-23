package com.sca.xenon.mixin;

import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.sca.xenon.atlas.XenonAtlas;
import net.minecraft.client.renderer.RenderBuffers;
import net.minecraft.client.renderer.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.SequencedMap;

@Mixin(RenderBuffers.class)
public abstract class RenderBuffersMixin {

    @ModifyArg(
            method = "<init>(I)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/MultiBufferSource;immediateWithBuffers("
                            + "Ljava/util/SequencedMap;Lcom/mojang/blaze3d/vertex/ByteBufferBuilder;)"
                            + "Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;",
                    ordinal = 0),
            index = 0)
    private SequencedMap<RenderType, ByteBufferBuilder> xenon$addAtlasFixedBuffer(
            SequencedMap<RenderType, ByteBufferBuilder> fixedBuffers) {
        RenderType atlasType = XenonAtlas.renderType();
        fixedBuffers.put(atlasType, new ByteBufferBuilder(atlasType.bufferSize()));
        return fixedBuffers;
    }
}
