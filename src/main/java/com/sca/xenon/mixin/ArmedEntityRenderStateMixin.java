package com.sca.xenon.mixin;

import com.sca.xenon.render.PlayerLod;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ArmedEntityRenderState.class)
public abstract class ArmedEntityRenderStateMixin {

    @Inject(
            method = "extractArmedEntityRenderState(Lnet/minecraft/world/entity/LivingEntity;"
                    + "Lnet/minecraft/client/renderer/entity/state/ArmedEntityRenderState;"
                    + "Lnet/minecraft/client/renderer/item/ItemModelResolver;)V",
            at = @At("HEAD"), cancellable = true)
    private static void xenon$skipDistantHeldItems(LivingEntity entity, ArmedEntityRenderState state,
                                                   ItemModelResolver resolver, CallbackInfo ci) {
        if (!(entity instanceof AbstractClientPlayer)) return;
        if (!PlayerLod.shouldSkipHeldItems(state.distanceToCameraSq)) return;

        state.mainArm = entity.getMainArm();
        state.rightHandItem.clear();
        state.leftHandItem.clear();
        PlayerLod.countHeldItemSkip();
        ci.cancel();
    }
}
