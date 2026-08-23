package com.sca.xenon.mixin;

import com.sca.xenon.profile.FrameProfiler;
import com.sca.xenon.render.PlayerLod;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {

    @Inject(method = "runTick(Z)V", at = @At("TAIL"))
    private void xenon$endFrame(boolean bl, CallbackInfo ci) {
        PlayerLod.endFrame();
        if (!FrameProfiler.isEnabled()) return;
        FrameProfiler.endFrame(((Minecraft) (Object) this).getFrameTimeNs());
    }
}
