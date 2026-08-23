package com.sca.xenon.mixin;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.sca.xenon.atlas.XenonAtlas;
import com.sca.xenon.compat.CompatPolicy;
import com.sca.xenon.compat.Feature;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.entity.state.PlayerRenderState;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererAtlasMixin {

    @Redirect(
            method = "render(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;"
                    + "Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/MultiBufferSource;getBuffer("
                            + "Lnet/minecraft/client/renderer/RenderType;)"
                            + "Lcom/mojang/blaze3d/vertex/VertexConsumer;"))
    private VertexConsumer xenon$atlasBuffer(MultiBufferSource bufferSource, RenderType renderType,
                                              LivingEntityRenderState state) {
        if (state instanceof PlayerRenderState playerState && CompatPolicy.isActive(Feature.SKIN_ATLAS)) {
            ResourceLocation skin = playerState.skin.texture();
            if (renderType.equals(RenderType.entityTranslucent(skin))) {
                XenonAtlas.Slot slot = XenonAtlas.slotFor(skin);
                if (slot != null) {
                    return XenonAtlas.wrap(bufferSource.getBuffer(XenonAtlas.renderType()), slot);
                }
            }
        }
        return bufferSource.getBuffer(renderType);
    }
}
