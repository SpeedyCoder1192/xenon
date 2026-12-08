package com.sca.xenon.mixin;

import net.minecraft.client.renderer.RenderType;
//? if <26.2 {
import com.mojang.blaze3d.vertex.MeshData;
import com.sca.xenon.profile.FrameProfiler;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//?}
import org.spongepowered.asm.mixin.Mixin;

//? if >=1.21.11 {
/*@Mixin(RenderType.class)
*///?} else
@Mixin(RenderType.CompositeRenderType.class)
public abstract class CompositeRenderTypeMixin {

    // 26.2 took immediate draws out of RenderType: geometry goes into a staged buffer and is
    // replayed into a render pass later, after the entity it belongs to is long out of scope.
    // There is nothing here to count per player any more, so the counter stops at 26.1.
    //? if <26.2 {
    @Inject(method = "draw(Lcom/mojang/blaze3d/vertex/MeshData;)V", at = @At("HEAD"))
    private void xenon$countDraw(MeshData meshData, CallbackInfo ci) {
        if (!FrameProfiler.isEnabled()) return;
        FrameProfiler.onDrawCall();
    }
    //?}
}
