package org.kylebeep.legacyconnector.v1_7_10;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The names of files in the packs mods supply themselves ({@link LegacyModPacks}). 1.7.10 took any characters in a sound's or an icon's name; the game asks
 * for a clean lower-case one, and one bad name in a {@code sounds.json} makes it drop the whole file. The files of a mod's jar are renamed by the loader; a
 * pack made at run time keeps its names, so they are remembered here under the name the game asks for
 * ({@code LegacyModPacks.convertSounds} and the listing of registered icons).
 */
final class LegacyPackNames {
    /** "domain:path" as the game asks to the path in the pack, for those that differ. */
    private static final Map<String, String> ORIGINALS = new ConcurrentHashMap<>();

    private LegacyPackNames() {}

    /** Remembers that {@code path} of the pack is asked for as {@code clean}. */
    static void remember(String namespace, String clean, String path) {
        if (!clean.equals(path)) ORIGINALS.put(namespace + ":" + clean, path);
    }

    /** The path in the pack of what the game asks for as {@code path}, or null when no other name is known. */
    static String original(String namespace, String path) {
        String known = ORIGINALS.get(namespace + ":" + path);
        if (known != null || !path.endsWith(".mcmeta")) return known;
        String image = ORIGINALS.get(namespace + ":" + path.substring(0, path.length() - ".mcmeta".length()));
        return image == null ? null : image + ".mcmeta";
    }

    /** 1.7.10 read an .mcmeta leniently: comments and a comma too many. Today's reader drops the whole texture for them. */
    static byte[] mcmeta(byte[] data) {
        try {
            String text = new String(data, StandardCharsets.UTF_8);
            var reader = new com.google.gson.stream.JsonReader(new java.io.StringReader(text.startsWith("\uFEFF") ? text.substring(1) : text));
            reader.setLenient(true);
            JsonElement root = JsonParser.parseReader(reader);
            dropNulls(root);
            return root.toString().getBytes(StandardCharsets.UTF_8);
        } catch (RuntimeException e) {
            return data;
        }
    }

    /** The null a comma too many leaves in a list. */
    private static void dropNulls(JsonElement element) {
        if (element instanceof JsonArray list) {
            for (int i = list.size() - 1; i >= 0; i--) {
                if (list.get(i).isJsonNull()) list.remove(i);
                else dropNulls(list.get(i));
            }
        } else if (element instanceof JsonObject o) {
            for (var e : o.entrySet()) dropNulls(e.getValue());
        }
    }
}
