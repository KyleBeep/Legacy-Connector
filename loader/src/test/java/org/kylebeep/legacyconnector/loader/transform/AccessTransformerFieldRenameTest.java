package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.jar.JarOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylebeep.legacyconnector.loader.LegacyJar;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.kylebeep.legacyconnector.loader.shim.ShimIndex;

class AccessTransformerFieldRenameTest {
    @Test
    void aFieldLineOfAnOlderSourceTakesTheLaterName(@TempDir Path dir) throws Exception {
        Path input = dir.resolve("in.jar");
        new JarOutputStream(Files.newOutputStream(input)).close();
        LegacyJar legacy = new LegacyJar(input);
        legacy.version = LegacyVersion.V1_20_1;
        legacy.sourceVersion = LegacyVersion.V1_16_5;
        Forge1201Transformer t = new Forge1201Transformer(ShimIndex.empty());
        t.useSourceOf(legacy);
        assertEquals("public com.mojang.blaze3d.audio.Library currentDevice # id", t.renamedAtMember("public com.mojang.blaze3d.audio.Library device # id"));
    }
}
