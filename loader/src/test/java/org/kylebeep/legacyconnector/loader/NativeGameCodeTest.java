package org.kylebeep.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Native code that looks the old game up by name keeps its jar out; other natives do not. */
class NativeGameCodeTest {
    @TempDir
    Path dir;

    private Path jar(String name, Map<String, byte[]> entries) throws IOException {
        Path jar = dir.resolve(name);
        try (var out = new ZipOutputStream(Files.newOutputStream(jar))) {
            for (var e : entries.entrySet()) {
                out.putNextEntry(new ZipEntry(e.getKey()));
                out.write(e.getValue());
                out.closeEntry();
            }
        }
        return jar;
    }

    private static byte[] code(int before, String text) {
        byte[] bytes = new byte[before + text.length() + 10];
        System.arraycopy(text.getBytes(StandardCharsets.US_ASCII), 0, bytes, before, text.length());
        return bytes;
    }

    @Test
    void aLibraryThatNamesTheGameKeepsItsJarOut() throws IOException {
        assertNotNull(NativeGameCode.reason(jar("class.jar", Map.of("a.so", code(3, "net/minecraft/entity/Entity")))));
        assertNotNull(NativeGameCode.reason(jar("member.jar", Map.of("a.dll", code(3, "func_70091_d")))));
        // the names are in an image beside the stub library, over the edge of a chunk
        assertNotNull(NativeGameCode.reason(jar("image.jar", Map.of("stub.dll", code(3, "nothing"), "x64.bin", code((1 << 16) - 7, "net.minecraft.util.Vec3")))));
    }

    @Test
    void otherNativesAndNativelessJarsLoad() throws IOException {
        assertNull(NativeGameCode.reason(jar("driver.jar", Map.of("sqlite.so", code(3, "sqlite3_open java/lang/String field_name")))));
        assertNull(NativeGameCode.reason(jar("data.jar", Map.of("table.bin", code(3, "net.minecraft.util.Vec3")))));
    }
}
