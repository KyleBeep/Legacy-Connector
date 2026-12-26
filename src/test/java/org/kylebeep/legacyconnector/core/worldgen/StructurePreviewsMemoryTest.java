package org.kylebeep.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Files;
import java.nio.file.Path;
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
}
