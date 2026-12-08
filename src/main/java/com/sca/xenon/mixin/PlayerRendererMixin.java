package com.sca.xenon.mixin;

import com.sca.xenon.render.PlayerLod;
//? if >=1.21.9 {
/*import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.world.entity.Avatar;
*///?} else {
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
//?}
import net.minecraft.client.renderer.entity.state.PlayerRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//? if >=1.21.9 {
/*@Mixin(AvatarRenderer.class)
*///?} else
@Mixin(PlayerRenderer.class)
public abstract class PlayerRendererMixin {

    //? if >=1.21.9 {
    /*@Inject(
            method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;"
                    + "Lnet/minecraft/client/renderer/entity/state/PlayerRenderState;F)V",
            at = @At("TAIL"))
    private void xenon$applyLod(Avatar player, PlayerRenderState state, float partialTick,
                                CallbackInfo ci) {
        PlayerLod.apply(state);
    }
    *///?} else {
    @Inject(
            method = "extractRenderState(Lnet/minecraft/client/player/AbstractClientPlayer;"
                    + "Lnet/minecraft/client/renderer/entity/state/PlayerRenderState;F)V",
            at = @At("TAIL"))
    private void xenon$applyLod(AbstractClientPlayer player, PlayerRenderState state, float partialTick,
                                CallbackInfo ci) {
        PlayerLod.apply(state);
    }
    //?}
}
