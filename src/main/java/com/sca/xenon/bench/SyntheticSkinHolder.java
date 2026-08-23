package com.sca.xenon.bench;

import net.minecraft.client.resources.PlayerSkin;
import org.jetbrains.annotations.Nullable;

public interface SyntheticSkinHolder {

    void xenon$setSyntheticSkin(@Nullable PlayerSkin skin);

    @Nullable
    PlayerSkin xenon$getSyntheticSkin();
}
