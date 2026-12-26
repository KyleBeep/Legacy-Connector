package org.kylebeep.legacyconnector.v1_12_2.bridge;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import org.kylebeep.legacyconnector.core.Ids;
import org.kylebeep.legacyconnector.core.MissingContent;

/**
 * Entities and potions a mod registered under a name without its own namespace: {@code new ResourceLocation("EntityB_Bullet")} is
 * {@code minecraft:entityb_bullet}, and Forge took it (GVCLib and GVCReversion2 name all their entities so, #785). The legacy registry keeps that name; the
 * modern type gets the id of the mod that registers it, so it is not taken for one of the game's, and the old name is an alias of it for saved worlds,
 * spawners and commands.
 */
public final class GameNamed1122 {
    private GameNamed1122() {}

    /** The namespace of the modern id: the name's own, or for {@code minecraft} the mod that is loading. */
    public static String owner(String namespace, String activeMod) {
        if (!"minecraft".equals(namespace)) return Ids.modernModId(namespace);
        return activeMod == null || "minecraft".equals(activeMod) ? "legacyconnector" : Ids.modernModId(activeMod);
    }

    /** After the type is registered as {@code id}: the name the mod gave it answers too, unless the modern game has something of its own there. */
    public static void alias(Registry<?> registry, String namespace, String path, ResourceLocation id) {
        if ("minecraft".equals(namespace)) MissingContent.alias(registry, ResourceLocation.withDefaultNamespace(path), id);
    }
}
