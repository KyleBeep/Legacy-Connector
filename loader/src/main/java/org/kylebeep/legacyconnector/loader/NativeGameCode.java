package org.kylebeep.legacyconnector.loader;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * A jar whose own native code looks the old game up by name (through JNI) cannot run here: the old classes and members are not there under those
 * names, and native code that fails to find one ends the process, with nothing to catch. Such a jar is not loaded. Natives that keep to their own
 * business (database drivers, input and audio libraries, the natives of scripting computers) name no game class and are not touched.
 * <p>Looked at: jars that carry a native library; in them the libraries and the {@code .bin} images a loader stub maps into memory.
 */
public final class NativeGameCode {
    private static final String[] LIBRARIES = {".dll", ".so", ".dylib", ".jnilib"};
    /** A class of the old game or of Forge, as JNI or a class loader takes it, or an obfuscated member name. */
    private static final Pattern GAME = Pattern.compile("net[./]minecraft(?:forge)?[./][A-Za-z]|cpw[./]mods[./]fml|(?:func|field)_[0-9]{4,6}_[A-Za-z]");
    private static final int CHUNK = 1 << 16;
    /** Longer than anything the pattern matches, so a name over a chunk's edge is seen in the next one. */
    private static final int OVERLAP = 64;

    private NativeGameCode() {}

    /** The jars of {@code jars} that are not loaded for their native code, with the reason in plain words. */
    public static Map<LegacyJar, String> refused(List<LegacyJar> jars) {
        Map<LegacyJar, String> out = new IdentityHashMap<>();
        for (LegacyJar jar : jars) {
            // the in-place versions run on the real classes, under names their native code can mean
            if (jar.version == LegacyVersion.V1_20_1 || LibraryBridges.obsoleteReason(jar) != null) continue;
            String reason = reason(jar.existing());
            if (reason != null) out.put(jar, reason);
        }
        return out;
    }

    /** Why {@code jar} is not loaded, or null. An archive that cannot be read is left to the translation to report. */
    public static String reason(Path jar) {
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            List<ZipEntry> code = new ArrayList<>();
            boolean library = false;
            for (var it = zip.entries(); it.hasMoreElements(); ) {
                ZipEntry e = it.nextElement();
                String name = e.getName().toLowerCase(Locale.ROOT);
                boolean isLibrary = false;
                for (String end : LIBRARIES) isLibrary |= name.endsWith(end);
                library |= isLibrary;
                if (isLibrary || name.endsWith(".bin")) code.add(e);
            }
            if (!library) return null;
            for (ZipEntry e : code) {
                try (InputStream in = zip.getInputStream(e)) {
                    if (namesTheGame(in)) {
                        return "not loaded: its own native code (" + e.getName() + ") looks for the classes of the old game by name; 1.21.1 does not have "
                                + "them, and native code that does not find one ends the whole game";
                    }
                }
            }
        } catch (IOException | RuntimeException e) {
            return null;
        }
        return null;
    }

    private static boolean namesTheGame(InputStream in) throws IOException {
        byte[] buffer = new byte[CHUNK];
        int kept = 0;
        for (int read; (read = in.readNBytes(buffer, kept, buffer.length - kept)) > 0; ) {
            int filled = kept + read;
            if (GAME.matcher(new String(buffer, 0, filled, StandardCharsets.ISO_8859_1)).find()) return true;
            kept = Math.min(OVERLAP, filled);
            System.arraycopy(buffer, filled - kept, buffer, 0, kept);
        }
        return false;
    }
}
