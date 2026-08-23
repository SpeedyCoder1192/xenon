package com.sca.xenon.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class ConfigManager {

    private static final Logger LOG = LoggerFactory.getLogger("Xenon/Config");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static Path path;
    private static XenonConfig config = new XenonConfig();

    private ConfigManager() {
    }

    public static XenonConfig get() {
        return config;
    }

    public static void load() {
        path = FabricLoader.getInstance().getConfigDir().resolve("xenon.json");
        if (!Files.exists(path)) {
            config = new XenonConfig();
            save();
            return;
        }
        try {
            String json = Files.readString(path, StandardCharsets.UTF_8);
            XenonConfig loaded = GSON.fromJson(json, XenonConfig.class);
            config = loaded != null ? loaded : new XenonConfig();
        } catch (Exception e) {
            LOG.warn("Could not read {} ({}), using defaults", path, e.toString());
            config = new XenonConfig();
        }
        config.sanitise();
    }

    public static void save() {
        if (path == null) {
            path = FabricLoader.getInstance().getConfigDir().resolve("xenon.json");
        }
        config.sanitise();
        try {
            Files.createDirectories(path.getParent());
            Files.writeString(path, GSON.toJson(config), StandardCharsets.UTF_8);
        } catch (IOException e) {
            LOG.warn("Could not write {}: {}", path, e.toString());
        }
    }
}
