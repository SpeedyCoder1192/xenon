package com.sca.xenon.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.sca.xenon.profile.FrameProfiler;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
//? if >=1.21.9 {
/*import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.PlayerRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.CameraRenderState;
import org.spongepowered.asm.mixin.Unique;
*///?} else {
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.Entity;
//?}
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderDispatcher.class)
public abstract class EntityRenderDispatcherMixin {

    //? if >=1.21.9 {
    /*private static final String RENDER =
            "submit(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;"
                    + "Lnet/minecraft/client/renderer/state/CameraRenderState;DDD"
                    + "Lcom/mojang/blaze3d/vertex/PoseStack;"
                    + "Lnet/minecraft/client/renderer/SubmitNodeCollector;)V";

    // From 1.21.9 on this measures how long an entity takes to build its submit nodes, not how
    // long its draws take. The two aren't the same number, so don't read them across versions.
    @Inject(method = RENDER, at = @At("HEAD"))
    private void xenon$beginEntity(EntityRenderState state, CameraRenderState camera,
                                   double x, double y, double z, PoseStack poseStack,
                                   SubmitNodeCollector collector, CallbackInfo ci) {
        if (!FrameProfiler.isEnabled()) return;
        FrameProfiler.beginEntity(xenon$isOtherPlayer(state));
    }

    @Inject(method = RENDER, at = @At("RETURN"))
    private void xenon$endEntity(EntityRenderState state, CameraRenderState camera,
                                 double x, double y, double z, PoseStack poseStack,
                                 SubmitNodeCollector collector, CallbackInfo ci) {
        if (!FrameProfiler.isEnabled()) return;
        FrameProfiler.endEntity();
    }

    // The render state no longer carries the entity, so the local player is told apart by id.
    @Unique
    private static boolean xenon$isOtherPlayer(EntityRenderState state) {
        if (!(state instanceof PlayerRenderState avatar)) return false;
        LocalPlayer local = Minecraft.getInstance().player;
        return local == null || avatar.id != local.getId();
    }
    *///?} else {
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
    //?}
}
