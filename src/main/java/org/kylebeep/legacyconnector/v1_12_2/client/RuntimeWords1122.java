package org.kylebeep.legacyconnector.v1_12_2.client;

import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.client.Minecraft;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import org.kylebeep.legacyconnector.core.pack.AddedLanguage;

/**
 * The words of packs mods add at run time, for translations asked before the game has loaded its language files. 1.12 reloaded its resources
 * after preInit, so a mod that builds texts in postInit (a manual) already had the words of the packs it added.
 */
public final class RuntimeWords1122 {
    private RuntimeWords1122() {}

    /** Changes when a mod adds a pack. */
    public static int stamp() {
        var mc = Minecraft.getMinecraft();
        return mc == null ? 0 : mc.mcc$defaultResourcePacks().size();
    }

    /** Adds the English words of those packs, under what is there already. */
    public static void into(Map<String, String> table) {
        var mc = Minecraft.getMinecraft();
        if (mc == null) return;
        for (String domain : mc.mcc$runtimeExtraPackDomains(false)) {
            var words = AddedLanguage.of(mc.mcc$runtimeExtraPackFiles(new ResourceLocation(domain, "lang/en_us.json"), false),
                    mc.mcc$runtimeExtraPackFiles(new ResourceLocation(domain, "lang/en_us.lang"), false));
            if (words == null) continue;
            try (var in = new java.io.InputStreamReader(words.get(), java.nio.charset.StandardCharsets.UTF_8)) {
                com.google.gson.JsonParser.parseReader(in).getAsJsonObject().entrySet().forEach(e -> {
                    if (e.getValue().isJsonPrimitive()) table.putIfAbsent(e.getKey(), e.getValue().getAsString());
                });
            } catch (java.io.IOException | RuntimeException e) {
                // a pack that cannot be read adds nothing
            }
        }
    }
}
