package com.sca.xenon.bench;

import net.minecraft.client.Minecraft;
import net.minecraft.world.Difficulty;
//? if <26.1 {
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.GameRules;
//?}
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class BenchWorld {

    private static final Logger LOG = LoggerFactory.getLogger("Xenon/Bench");

    public static final String NAME = "XenonBench";
    private static final long SEED = 4_070_112_358L;

    private BenchWorld() {
    }

    public static boolean exists() {
        return Minecraft.getInstance().getLevelSource().levelExists(NAME);
    }

    public static void create() {
        LOG.info("Creating benchmark world {} (seed {})", NAME, SEED);
        //? if >=26.1 {
        /*// Game rules moved out of LevelSettings; the benchmark sets the ones it cares about
        // by command anyway, so the world just starts on the defaults.
        LevelSettings settings = new LevelSettings(
                NAME,
                GameType.CREATIVE,
                new LevelSettings.DifficultySettings(Difficulty.PEACEFUL, false, false),
                true,
                WorldDataConfiguration.DEFAULT);
        *///?} else {
        LevelSettings settings = new LevelSettings(
                NAME,
                GameType.CREATIVE,
                false,
                Difficulty.PEACEFUL,
                true,
                new GameRules(FeatureFlags.DEFAULT_FLAGS),
                WorldDataConfiguration.DEFAULT);
        //?}
        WorldOptions options = new WorldOptions(SEED, true, false);
        Minecraft.getInstance().createWorldOpenFlows()
                .createFreshLevel(NAME, settings, options, WorldPresets::createNormalWorldDimensions, null);
    }

    public static void open() {
        LOG.info("Opening benchmark world {}", NAME);
        Minecraft.getInstance().createWorldOpenFlows().openWorld(NAME, () -> {
        });
    }
}
