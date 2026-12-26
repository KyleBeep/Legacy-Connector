package org.kylebeep.legacyconnector.v1_7_10;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.kylebeep.legacyconnector.core.Ids;

/**
 * The names of files in the packs mods supply themselves ({@link LegacyModPacks}). 1.7.10 took any characters in a sound's or an icon's name; the game asks
 * for a clean lower-case one, and one bad name in a {@code sounds.json} makes it drop the whole file. The files of a mod's jar are renamed by the loader; a
 * pack made at run time keeps its names, so they are remembered here under the name the game asks for. The rules are the loader's
 * ({@code LegacyResourceConverter}).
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

    /**
     * A sounds.json for today's game: a sound named without a domain was the file's own domain's in 1.7.10 (today minecraft's), "category" is gone, and the
     * names of events and files are cleaned. The files' names in the pack are remembered.
     */
    static byte[] sounds(byte[] data, String namespace) {
        try {
            JsonObject out = new JsonObject();
            for (var e : JsonParser.parseString(new String(data, StandardCharsets.UTF_8)).getAsJsonObject().entrySet()) {
                if (!(e.getValue() instanceof JsonObject event)) continue;
                event.remove("category");
                if (event.get("sounds") instanceof JsonArray list) {
                    for (int i = 0; i < list.size(); i++) {
                        JsonElement sound = list.get(i);
                        if (sound.isJsonPrimitive()) list.set(i, new JsonPrimitive(sound(sound.getAsString(), namespace)));
                        else if (sound instanceof JsonObject o && o.has("name")) o.addProperty("name", sound(o.get("name").getAsString(), namespace));
                    }
                }
                out.add(Ids.normalizePath(e.getKey()), event);
            }
            return out.toString().getBytes(StandardCharsets.UTF_8);
        } catch (RuntimeException e) {
            return data;
        }
    }

    private static String sound(String name, String namespace) {
        int colon = name.indexOf(':');
        String domain = colon < 0 ? namespace : Ids.namespace(name.substring(0, colon)), path = name.substring(colon + 1), clean = Ids.normalizePath(path);
        remember(domain, "sounds/" + clean + ".ogg", "sounds/" + path + ".ogg");
        return domain + ":" + clean;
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
