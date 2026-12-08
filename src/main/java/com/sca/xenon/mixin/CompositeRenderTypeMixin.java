package com.sca.xenon.mixin;

import com.mojang.blaze3d.vertex.MeshData;
import com.sca.xenon.profile.FrameProfiler;
import net.minecraft.client.renderer.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//? if >=1.21.11 {
/*@Mixin(RenderType.class)
*///?} else
@Mixin(RenderType.CompositeRenderType.class)
public abstract class CompositeRenderTypeMixin {

    @Inject(method = "draw(Lcom/mojang/blaze3d/vertex/MeshData;)V", at = @At("HEAD"))
    private void xenon$countDraw(MeshData meshData, CallbackInfo ci) {
        if (!FrameProfiler.isEnabled()) return;
        FrameProfiler.onDrawCall();
    }
}
