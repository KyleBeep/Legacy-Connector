package org.kylebeep.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;

class ModernAsksTest {
    /** A class with these text constants and these class constants. */
    private static byte[] type(String name, List<String> texts, List<String> uses) {
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V21, Opcodes.ACC_PUBLIC, name, null, "java/lang/Object", null);
        texts.forEach(w::newUTF8);
        uses.forEach(w::newClass);
        w.visitEnd();
        return w.toByteArray();
    }

    private static void put(ZipOutputStream out, String name, byte[] data) throws IOException {
        out.putNextEntry(new ZipEntry(name + ".class"));
        out.write(data);
        out.closeEntry();
    }

    private static Path jar(Path dir, String file, String... used) throws IOException {
        Path jar = dir.resolve(file);
        try (var out = new ZipOutputStream(Files.newOutputStream(jar))) {
            put(out, "a/Asks", type("a/Asks", List.of("net/neoforged/fml/ModList", "isLoaded", "alpha"), List.of(used)));
            put(out, "a/Names", type("a/Names", List.of("beta"), List.of()));
            put(out, "a/Longer", type("a/Longer", List.of("isModLoaded", "gammaray"), List.of()));
        }
        return jar;
    }

    @Test
    void onlyAClassThatAsksTheModListCounts(@TempDir Path dir) throws IOException {
        try (var zip = new ZipFile(jar(dir, "modern.jar").toFile())) {
            assertEquals(Set.of("alpha"), ModernAsks.scan(zip, Set.of("alpha", "beta", "gamma")));
        }
    }

    @Test
    void anotherBuildIsAClassTheHostedModDoesNotHave(@TempDir Path dir) throws IOException {
        Set<String> hosted = Set.of("alpha/Main", "alpha/item/Items");
        assertFalse(ModernAsks.usesAnotherBuild(jar(dir, "addon.jar", "alpha/item/Items"), List.of("alpha/"), hosted));
        assertFalse(ModernAsks.usesAnotherBuild(jar(dir, "asks.jar"), List.of("alpha/"), hosted));
        assertTrue(ModernAsks.usesAnotherBuild(jar(dir, "compat.jar", "alpha/init/Items"), List.of("alpha/"), hosted));
        assertTrue(ModernAsks.usesAnotherBuild(jar(dir, "arrays.jar", "[Lalpha/init/Items;"), List.of("alpha/"), hosted));
    }

    @Test
    void theModsPackageEndsAtThePartNamedLikeIt() {
        assertEquals("x/alpha/", ModernAsks.root("x/alpha/common/Main", "alpha"));
        assertEquals("x/core/", ModernAsks.root("x.core.Main", "alpha"));
        assertEquals(null, ModernAsks.root("mod_Alpha", "alpha"));
    }

    @Test
    void anAnswerIsKeptUntilTheJarChangesOrAnotherIdIsHosted(@TempDir Path dir) throws IOException {
        Path jar = jar(dir, "modern.jar"), file = dir.resolve(ModernAsks.FILE);
        var first = new ModernAsks(file);
        assertEquals(Set.of("alpha"), first.asked(jar, Set.of("alpha")));
        first.save();
        var again = new ModernAsks(file);
        assertEquals(Set.of("alpha"), again.asked(jar, Set.of("alpha")));
        assertEquals(0, again.read);
        assertEquals(Set.of("alpha"), again.asked(jar, Set.of("alpha", "beta")));
        assertEquals(1, again.read);
        assertEquals(Set.of(), again.asked(jar, Set.of("beta")));
        assertEquals(1, again.read);
        again.save();
        Files.setLastModifiedTime(jar, java.nio.file.attribute.FileTime.fromMillis(1));
        var changed = new ModernAsks(file);
        changed.asked(jar, Set.of("alpha"));
        assertEquals(1, changed.read);
    }
}
