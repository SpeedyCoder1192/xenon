package com.sca.xenon.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.sca.xenon.render.PlayerLod;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.WingsLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.entity.state.PlayerRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WingsLayer.class)
public abstract class WingsLayerMixin {

    @Inject(
            method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;"
                    + "Lnet/minecraft/client/renderer/MultiBufferSource;I"
                    + "Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;FF)V",
            at = @At("HEAD"), cancellable = true)
    private void xenon$skipDistantWings(PoseStack poseStack, MultiBufferSource bufferSource, int light,
                                        HumanoidRenderState state, float f, float g, CallbackInfo ci) {
        if (state instanceof PlayerRenderState && PlayerLod.shouldSkipWings(state.distanceToCameraSq)) {
            ci.cancel();
        }
    }
}
