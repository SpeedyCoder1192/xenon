package com.sca.xenon.mixin;

import com.sca.xenon.bench.SyntheticSkinHolder;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.resources.PlayerSkin;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractClientPlayer.class)
public abstract class AbstractClientPlayerMixin implements SyntheticSkinHolder {

    @Unique
    @Nullable
    private PlayerSkin xenon$syntheticSkin;

    @Override
    public void xenon$setSyntheticSkin(@Nullable PlayerSkin skin) {
        this.xenon$syntheticSkin = skin;
    }

    @Override
    @Nullable
    public PlayerSkin xenon$getSyntheticSkin() {
        return this.xenon$syntheticSkin;
    }

    @Inject(method = "getSkin()Lnet/minecraft/client/resources/PlayerSkin;", at = @At("HEAD"), cancellable = true)
    private void xenon$useSyntheticSkin(CallbackInfoReturnable<PlayerSkin> cir) {
        if (this.xenon$syntheticSkin != null) {
            cir.setReturnValue(this.xenon$syntheticSkin);
        }
    }
}
