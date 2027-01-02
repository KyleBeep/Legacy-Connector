package org.kylebeep.legacyconnector.v1_12_2;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraftforge.common.config.Config;
import legacyconnector.v1_12_2.net.minecraftforge.common.config.ConfigManager;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.discovery.ASMDataTable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** An add-on jar without a mod of its own has a {@code @Config} class naming its host's id: Forge synced it with the host's (#378). */
class AddonConfig1122Test {
    @Config(modid = "lc_addon_host", name = "lc_addon_host_pets")
    public static class PetsConfig {
        public static int limit = 20;
    }

    @Test
    void aConfigClassOfTheAnnotationIndexIsSyncedWithTheModItNames(@TempDir Path dir) throws Exception {
        ConfigManager.mcc$configDir(dir.toFile());
        var data = new ASMDataTable.ASMData(null, Config.class.getName(), PetsConfig.class.getName(), PetsConfig.class.getName(),
                Map.of("modid", "lc_addon_host"));
        var gone = new ASMDataTable.ASMData(null, Config.class.getName(), "no.such.Config", "no.such.Config", Map.of("modid", "lc_addon_host"));

        ConfigManager.mcc$registerAll(List.of(gone, data, data), PetsConfig.class.getClassLoader());
        ConfigManager.sync("lc_addon_host", Config.Type.INSTANCE);

        assertArrayEquals(new Class<?>[] {PetsConfig.class}, ConfigManager.getModConfigClasses("lc_addon_host"));
        assertTrue(Files.readString(dir.resolve("lc_addon_host_pets.cfg")).contains("limit=20"));
    }
}
