package com.sca.xenon.mixin;

import net.minecraft.client.renderer.RenderBuffers;
//? if <1.21.9 {
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.sca.xenon.atlas.XenonAtlas;
import net.minecraft.client.renderer.RenderType;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.SequencedMap;
//?}
import org.spongepowered.asm.mixin.Mixin;

// The atlas needs its own fixed buffer alongside the vanilla ones. Nothing feeds it from
// 1.21.9 on, where the submit queue replaced the buffer source, so it is not reserved there.
@Mixin(RenderBuffers.class)
public abstract class RenderBuffersMixin {

    //? if <1.21.9 {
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
    //?}
}
