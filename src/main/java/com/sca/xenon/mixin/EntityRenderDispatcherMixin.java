package com.sca.xenon.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.sca.xenon.profile.FrameProfiler;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderDispatcher.class)
public abstract class EntityRenderDispatcherMixin {

    private static final String RENDER = "render(Lnet/minecraft/world/entity/Entity;DDDF"
            + "Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V";

    @Inject(method = RENDER, at = @At("HEAD"))
    private void xenon$beginEntity(Entity entity, double d, double e, double f, float g,
                                   PoseStack poseStack, MultiBufferSource bufferSource, int light,
                                   CallbackInfo ci) {
        if (!FrameProfiler.isEnabled()) return;
        FrameProfiler.beginEntity(entity instanceof AbstractClientPlayer && !(entity instanceof LocalPlayer));
    }

    @Inject(method = RENDER, at = @At("RETURN"))
    private void xenon$endEntity(Entity entity, double d, double e, double f, float g,
                                 PoseStack poseStack, MultiBufferSource bufferSource, int light,
                                 CallbackInfo ci) {
        if (!FrameProfiler.isEnabled()) return;
        FrameProfiler.endEntity();
    }
}
