package com.sca.xenon.integration;

import com.sca.xenon.compat.CompatPolicy;
import com.sca.xenon.config.ConfigManager;
import com.sca.xenon.config.XenonConfig;
import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;

public final class ModMenuIntegration implements ModMenuApi {

    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return ConfigScreen::new;
    }

    private static final class ConfigScreen extends Screen {

        private final Screen parent;

        private ConfigScreen(Screen parent) {
            super(Component.literal("Xenon"));
            this.parent = parent;
        }

        @Override
        protected void init() {
            XenonConfig cfg = ConfigManager.get();
            int colWidth = 150;
            int gap = 10;
            int left = this.width / 2 - colWidth - gap / 2;
            int right = this.width / 2 + gap / 2;
            int y = 30;
            int rowHeight = 24;

            addToggle(left, y, colWidth, "Xenon enabled", cfg.enabled, v -> cfg.enabled = v);
            addToggle(right, y, colWidth, "Skin atlasing", cfg.atlasEnabled, v -> cfg.atlasEnabled = v);
            y += rowHeight;

            addToggle(left, y, colWidth, "Outer skin layer LOD", cfg.lodOuterLayer, v -> cfg.lodOuterLayer = v);
            addToggle(right, y, colWidth, "Armor trim LOD", cfg.lodArmorTrim, v -> cfg.lodArmorTrim = v);
            y += rowHeight;

            addToggle(left, y, colWidth, "Cape and elytra LOD", cfg.lodCape, v -> cfg.lodCape = v);
            addToggle(right, y, colWidth, "Held and worn item LOD", cfg.lodHeldItem, v -> cfg.lodHeldItem = v);
            y += rowHeight;

            addToggle(left, y, colWidth, "Nametag culling", cfg.nametagCullEnabled, v -> cfg.nametagCullEnabled = v);
            addToggle(right, y, colWidth, "Debug HUD", cfg.debugHud, v -> cfg.debugHud = v);
            y += rowHeight;

            addToggle(left, y, colWidth, "Log compat decisions", cfg.logCompat, v -> cfg.logCompat = v);

            this.addRenderableWidget(Button.builder(Component.literal("Done"), b -> this.onClose())
                    .bounds(this.width / 2 - 75, this.height - 28, 150, 20)
                    .build());
        }

        private void addToggle(int x, int y, int width, String label, boolean initial, Consumer<Boolean> setter) {
            this.addRenderableWidget(CycleButton.onOffBuilder(initial)
                    .create(x, y, width, 20, Component.literal(label), (button, value) -> setter.accept(value)));
        }

        @Override
        public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            this.renderBackground(graphics, mouseX, mouseY, partialTick);
            super.render(graphics, mouseX, mouseY, partialTick);
            graphics.drawCenteredString(this.font, this.title, this.width / 2, 12, 0xFFFFFF);
            graphics.drawCenteredString(this.font,
                    Component.literal("Distances live in config/xenon.json, then /xenon reload"),
                    this.width / 2, this.height - 46, 0xA0A0A0);
        }

        @Override
        public void onClose() {
            ConfigManager.get().sanitise();
            ConfigManager.save();
            CompatPolicy.evaluate();
            Minecraft.getInstance().setScreen(this.parent);
        }
    }
}
