package org.kylebeep.legacyconnector;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.jar.JarFile;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * An access line that opens a method of the game must open the method's overrides too. With {@code CI} set the build patches the game's finished classes and
 * nothing notices; everywhere else it compiles the game's sources, where an override may not have less access than what it overrides.
 */
class AccessLinesTest {
    private record Type(String parent, Map<String, Integer> methods) {}

    private static int rank(int access) {
        return (access & Opcodes.ACC_PUBLIC) != 0 ? 3 : (access & Opcodes.ACC_PROTECTED) != 0 ? 2 : (access & Opcodes.ACC_PRIVATE) != 0 ? 0 : 1;
    }

    private static Map<String, Type> game() throws Exception {
        Map<String, Type> out = new HashMap<>();
        Path jar = Path.of(net.minecraft.SharedConstants.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        try (JarFile file = new JarFile(jar.toFile())) {
            for (var entry : (Iterable<java.util.jar.JarEntry>) file.stream()::iterator) {
                String name = entry.getName();
                if (!name.endsWith(".class") || !name.startsWith("net/minecraft/") && !name.startsWith("com/mojang/") && !name.startsWith("net/neoforged/")) continue;
                try (var in = file.getInputStream(entry)) {
                    ClassReader reader = new ClassReader(in);
                    Map<String, Integer> methods = new HashMap<>();
                    reader.accept(new ClassVisitor(Opcodes.ASM9) {
                        @Override
                        public MethodVisitor visitMethod(int access, String method, String descriptor, String signature, String[] exceptions) {
                            if ((access & Opcodes.ACC_STATIC) == 0) methods.put(method + descriptor, access);
                            return null;
                        }
                    }, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
                    out.put(reader.getClassName(), new Type(reader.getSuperName(), methods));
                }
            }
        }
        return out;
    }

    /** Every override that a line leaves with less access than it gives the method. */
    private static Set<String> closed(List<String> lines, Map<String, Type> game) {
        Map<String, Integer> opened = new HashMap<>();
        for (String line : lines) {
            String[] part = line.replaceFirst("#.*", "").trim().split("\\s+");
            if (part.length < 3 || !part[2].contains("(") || part[2].startsWith("<init>")) continue;
            int rank = part[0].startsWith("public") ? 3 : part[0].startsWith("protected") ? 2 : 1;
            opened.merge(part[1].replace('.', '/') + " " + part[2], rank, Math::max);
        }
        Set<String> out = new TreeSet<>();
        game.forEach((name, type) -> type.methods.forEach((method, access) -> {
            if (rank(access) == 0) return;
            int own = Math.max(rank(access), opened.getOrDefault(name + " " + method, 0));
            for (Type up = type; up != null && up.parent != null; up = game.get(up.parent)) {
                if (opened.getOrDefault(up.parent + " " + method, 0) > own) out.add(name + " " + method + " overrides " + up.parent);
            }
        }));
        return out;
    }

    @Test
    void anOpenedMethodsOverridesAreOpenedToo() throws Exception {
        List<String> lines = Files.readAllLines(Path.of("src/main/resources/META-INF/accesstransformer.cfg"));
        Map<String, Type> game = game();
        assertTrue(game.size() > 5000, "classes of the game read: " + game.size());
        assertEquals(Set.of(), closed(lines, game));
        // the check sees what it is for: an override whose own line is missing
        Map<String, Type> two = Map.of("a/Up", new Type("java/lang/Object", Map.of("m()V", Opcodes.ACC_PROTECTED)), "a/Down", new Type("a/Mid", Map.of("m()V", Opcodes.ACC_PROTECTED)),
                "a/Mid", new Type("a/Up", Map.of()));
        assertEquals(Set.of("a/Down m()V overrides a/Up"), closed(List.of("public a.Up m()V # opened"), two));
        assertEquals(Set.of(), closed(new ArrayList<>(List.of("public a.Up m()V", "public a.Down m()V")), two));
    }
}
