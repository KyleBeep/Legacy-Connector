package org.kylebeep.legacyconnector.core.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPreset;

/** A new single-player world from the {@code WorldSettings} of a mod's own screen ({@code Minecraft.launchIntegratedServer} of 1.7.10 and 1.12.2). */
public final class LegacyWorldCreation {
    private LegacyWorldCreation() {}

    public static void create(String folder, String name, String gameType, boolean hardcore, boolean commands, long seed, boolean structures, boolean bonusChest,
            ResourceKey<WorldPreset> preset) {
        var mc = Minecraft.getInstance();
        var mode = hardcore ? GameType.SURVIVAL : GameType.byName(gameType, GameType.SURVIVAL);
        var level = new LevelSettings(name == null || name.isEmpty() ? folder : name, mode, hardcore, Difficulty.NORMAL, commands, new GameRules(),
                WorldDataConfiguration.DEFAULT);
        mc.createWorldOpenFlows().createFreshLevel(folder, level, new WorldOptions(seed, structures, bonusChest),
                registries -> registries.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(preset).value().createWorldDimensions(), mc.screen);
    }
}
