package org.kylebeep.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The structures that stood on no ground are remembered for the same mod files only. */
class StructurePreviewsMemoryTest {
    @Test
    void rememberedForTheSameMods(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("data").resolve(StructurePreviews.NONE_FILE);
        assertEquals(Set.of(), StructurePreviews.read(file, "one"));
        StructurePreviews.write(file, "one", Set.of("mod:tower", "mod:well"));
        assertEquals(Set.of("mod:tower", "mod:well"), StructurePreviews.read(file, "one"));
        assertEquals(Set.of(), StructurePreviews.read(file, "two"), "another mod set builds them again");
        Files.write(file, new byte[0]);
        assertEquals(Set.of(), StructurePreviews.read(file, "one"));
    }

    @Test
    void anotherSettingIsAnotherMarkAnotherDateIsNot(@TempDir Path config) throws Exception {
        List<String> mods = List.of("mod.jar:1:10@5");
        Path file = Files.createDirectories(config.resolve("mod")).resolve("mod.cfg");
        Files.writeString(file, "# Monday\nI:block=1\n");
        String first = StructurePreviews.mark(mods, config);
        Files.writeString(file, "# Tuesday\r\n\r\n    I:block=1\r\n");
        assertEquals(first, StructurePreviews.mark(mods, config));
        Files.writeString(file, "# Tuesday\nI:block=2\n");
        assertNotEquals(first, StructurePreviews.mark(mods, config));
        assertNotEquals(StructurePreviews.mark(mods, config), StructurePreviews.mark(List.of(), config));
        assertEquals(StructurePreviews.mark(mods, config.resolve("none")), StructurePreviews.mark(mods, config.resolve("none")));
    }
}
