package org.kylebeep.legacyconnector.loader;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import org.objectweb.asm.ClassReader;

/**
 * Modern jars that ask about a hosted mod's id in code alone and are built against another build of that mod. Both are needed: a modern mod that only
 * asks (an add-on for the hosted mod among them) is answered truthfully. A class use of the mod's package that no hosted jar and not the asking jar
 * itself has says that "loaded" would send the mod into classes that are not there.
 *
 * <p>Which ids a jar asks about is kept beside the translation cache, by the jar's size and time, so only new and changed jars are read again, and
 * again when an id is hosted that was not searched for.
 */
final class ModernAsks {
    static final String FILE = "modern-asks.tsv";

    /** A jar's answer: its size and time when read, the ids searched and those found asked. */
    private record Entry(long size, long time, Set<String> searched, Set<String> found) {}

    private final Path file;
    private final Map<String, Entry> known = new HashMap<>();
    private final Map<String, Entry> seen = new LinkedHashMap<>();
    int read;

    ModernAsks(Path file) {
        this.file = file;
        if (file == null || !Files.isRegularFile(file)) return;
        try {
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                String[] f = line.split("\t", -1);
                if (f.length == 5) known.put(f[0], new Entry(Long.parseLong(f[1]), Long.parseLong(f[2]), ids(f[3]), ids(f[4])));
            }
        } catch (IOException | RuntimeException e) {
            known.clear(); // read the jars again
        }
    }

    private static Set<String> ids(String s) {
        return s.isEmpty() ? Set.of() : Set.of(s.split(","));
    }

    /** The ids of {@code hosted} that the code of {@code jar} asks the mod list about. */
    Set<String> asked(Path jar, Set<String> hosted) throws IOException {
        if (hosted.isEmpty()) return Set.of();
        String key = jar.toAbsolutePath().normalize().toString();
        long size = Files.size(jar), time = Files.getLastModifiedTime(jar).toMillis();
        Entry entry = known.get(key);
        if (entry == null || entry.size != size || entry.time != time || !entry.searched.containsAll(hosted)) {
            Set<String> searched = new HashSet<>(hosted);
            if (entry != null && entry.size == size && entry.time == time) searched.addAll(entry.searched);
            try (ZipFile zip = new ZipFile(jar.toFile())) {
                entry = new Entry(size, time, searched, scan(zip, searched));
            }
            read++;
            known.put(key, entry);
        }
        seen.put(key, entry);
        return entry.found.stream().filter(hosted::contains).collect(Collectors.toSet());
    }

    /** Writes the answers of the jars asked about since this was made; others are forgotten. */
    void save() {
        if (file == null || (read == 0 && seen.size() == known.size())) return;
        List<String> lines = new ArrayList<>();
        seen.forEach((jar, e) -> lines.add(String.join("\t", jar, Long.toString(e.size), Long.toString(e.time),
                String.join(",", new TreeSet<>(e.searched)), String.join(",", new TreeSet<>(e.found)))));
        try {
            Files.createDirectories(file.getParent());
            Files.write(file, lines, StandardCharsets.UTF_8);
        } catch (IOException e) {
            // next start reads the jars again
        }
    }

    private static String text(ZipFile zip, ZipEntry e) {
        try (InputStream in = zip.getInputStream(e)) {
            return new String(in.readAllBytes(), StandardCharsets.ISO_8859_1);
        } catch (IOException ex) {
            return "";
        }
    }

    private static Stream<ZipEntry> classes(ZipFile zip) {
        return zip.stream().map(e -> (ZipEntry) e).filter(e -> e.getName().endsWith(".class"));
    }

    /** The ids of {@code ids} that a class using {@code ModList}, {@code isModLoaded} or {@code isLoaded} holds as a constant. */
    static Set<String> scan(ZipFile zip, Set<String> ids) {
        Map<String, String> constants = new HashMap<>();
        // a CONSTANT_Utf8 entry: tag 1, two bytes of length, the text
        for (String id : ids) constants.put(id, "" + (char) 1 + (char) (id.length() >> 8) + (char) (id.length() & 255) + id);
        return classes(zip).toList().parallelStream().flatMap(e -> {
            String text = text(zip, e);
            if (!text.contains("ModList") && !text.contains("isModLoaded") && !text.contains("isLoaded")) return Stream.<String>empty();
            return constants.entrySet().stream().filter(c -> text.contains(c.getValue())).map(Map.Entry::getKey);
        }).collect(Collectors.toSet());
    }

    /**
     * The package of a mod's own classes, from its main class: up to the part named like the mod ({@code a/thatmod/common/Main} gives
     * {@code a/thatmod/}), else the main class's package. Null for a class in the default package.
     */
    static String root(String mainClass, String modId) {
        if (mainClass == null) return null;
        String name = mainClass.replace('.', '/');
        int end = name.lastIndexOf('/');
        if (end < 0) return null;
        String plain = modId.replace("_", "");
        for (int from = 0, slash; (slash = name.indexOf('/', from)) >= 0; from = slash + 1) {
            if (name.substring(from, slash).replace("_", "").equalsIgnoreCase(plain)) return name.substring(0, slash + 1);
        }
        return name.substring(0, end + 1);
    }

    /** Whether a class of {@code jar} uses a class under one of {@code roots} that neither the jar nor {@code hostedClasses} has. */
    static boolean usesAnotherBuild(Path jar, Collection<String> roots, Set<String> hostedClasses) throws IOException {
        if (roots.isEmpty()) return false;
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            Set<String> own = classNames(zip);
            return classes(zip).toList().parallelStream().anyMatch(e -> {
                String text = text(zip, e);
                if (roots.stream().noneMatch(text::contains)) return false;
                try {
                    ClassReader reader = new ClassReader(text.getBytes(StandardCharsets.ISO_8859_1));
                    char[] buffer = new char[reader.getMaxStringLength()];
                    for (int i = 1; i < reader.getItemCount(); i++) {
                        int at = reader.getItem(i);
                        if (at == 0 || reader.readByte(at - 1) != 7) continue; // CONSTANT_Class
                        String used = reader.readUTF8(at, buffer);
                        used = used.substring(used.lastIndexOf('[') + 1);
                        if (used.startsWith("L") && used.endsWith(";")) used = used.substring(1, used.length() - 1);
                        if (own.contains(used) || hostedClasses.contains(used)) continue;
                        for (String root : roots) if (used.startsWith(root)) return true;
                    }
                } catch (RuntimeException ex) {
                    return false; // a class file of a newer Java than the reader knows
                }
                return false;
            });
        }
    }

    /** The internal names of a jar's classes. */
    static Set<String> classNames(ZipFile zip) {
        return classes(zip).map(e -> e.getName().substring(0, e.getName().length() - ".class".length())).collect(Collectors.toSet());
    }
}
