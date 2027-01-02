package org.kylebeep.legacyconnector.loader.resource;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A 1.18.2 {@code noise_settings} as 1.21.1 reads it. 1.18.2 already had the noise router, but kept part of the terrain in the {@code noise} object
 * ({@code sampling}, {@code top_slide}, {@code bottom_slide}, {@code terrain_shaper}), which its density functions {@code slide} and
 * {@code old_blended_noise} read from the settings; 1.19 moved both into the functions' own parameters and added {@code spawn_target}. Exact:
 * <ul>
 *   <li>{@code spawn_target}: 1.18.2 searched every dimension's spawn with the overworld's target ({@code OverworldBiomeBuilder.spawnTarget()}).</li>
 *   <li>{@code slide}: 1.18.2's top and bottom slide over the file's cells, as 1.21's lerp on clamped y gradients
 *       (runtime {@code Noise1182.slide} for the settings built in code).</li>
 *   <li>{@code old_blended_noise} without parameters: the file's sampling, scaled per cell as 1.18.2's {@code BlendedNoise} sampled it.</li>
 * </ul>
 * Density functions in files of their own get the same values ({@link #applyToFunctions}).
 * {@code terrain_shaper_spline} becomes {@code minecraft:spline} over the file's terrain shaper; counted ({@code noise_settings_1182_spline}) and
 * left as it was where the file has no such spline. 1.18.2's other density function types have the same form in 1.21.1.
 */
final class NoiseSettings1182 {
    private NoiseSettings1182() {}

    /** True for a 1.18.2 noise settings object: a noise router and no spawn target. */
    static boolean is1182(JsonObject o) {
        return o.has("noise_router") && !o.has("spawn_target") && o.get("noise") instanceof JsonObject;
    }

    /** Converts in place; answers whether a function was left as it was (a terrain shaper spline). */
    static boolean convert(JsonObject o) {
        JsonObject noise = o.getAsJsonObject("noise");
        o.add("spawn_target", overworldSpawnTarget());
        Cells cells = new Cells(noise);
        boolean[] spline = {false};
        JsonElement router = o.get("noise_router");
        o.add("noise_router", rewrite(router, cells, spline));
        // the 1.18.2 keys 1.21.1 no longer reads
        noise.remove("sampling");
        noise.remove("top_slide");
        noise.remove("bottom_slide");
        noise.remove("terrain_shaper");
        noise.remove("island_noise_override");
        noise.remove("amplified");
        return spline[0];
    }

    private static final Pattern FUNCTION_FILE = Pattern.compile("data/([^/]+)/worldgen/density_function/(.+)\\.json");
    private static final Pattern SETTINGS_FILE = Pattern.compile("data/[^/]+/worldgen/noise_settings/.+\\.json");

    /**
     * Density functions of their own files that use {@code slide} or {@code old_blended_noise}: 1.18.2 evaluated them with the settings of the generator
     * that used them, so each takes the values of the settings of this jar that name it (directly or through other functions). A function none of them
     * names has no slides to apply. Runs on the jar's files before its noise settings are converted (they still hold those values).
     */
    static Map<String, byte[]> applyToFunctions(Map<String, byte[]> entries, DataConverter1201.Stats stats) {
        Map<String, String> files = new LinkedHashMap<>();
        for (String name : entries.keySet()) {
            Matcher m = FUNCTION_FILE.matcher(name);
            if (m.matches()) files.put(m.group(1) + ":" + m.group(2), name);
        }
        if (files.isEmpty()) return entries;
        Map<String, Cells> used = new HashMap<>();
        for (var e : entries.entrySet()) {
            if (!SETTINGS_FILE.matcher(e.getKey()).matches() || !(parse(e.getValue()) instanceof JsonObject o) || !is1182(o)) continue;
            Cells cells = new Cells(o.getAsJsonObject("noise"));
            Deque<JsonElement> open = new ArrayDeque<>(List.of(o.get("noise_router")));
            while (!open.isEmpty()) {
                JsonElement x = open.pop();
                if (x instanceof JsonArray a) a.forEach(open::push);
                else if (x instanceof JsonObject obj) obj.entrySet().forEach(v -> open.push(v.getValue()));
                else if (x instanceof JsonPrimitive p && p.isString()) {
                    String id = p.getAsString().indexOf(':') < 0 ? "minecraft:" + p.getAsString() : p.getAsString();
                    String file = files.get(id);
                    if (file != null && used.putIfAbsent(id, cells) == null && parse(entries.get(file)) instanceof JsonElement inner) open.push(inner);
                }
            }
        }
        Map<String, byte[]> out = new LinkedHashMap<>(entries);
        for (var f : files.entrySet()) {
            String text = new String(entries.get(f.getValue()), StandardCharsets.UTF_8);
            if (!text.contains("slide") && !text.contains("old_blended_noise") && !text.contains("terrain_shaper_spline")) continue;
            JsonElement root = parse(entries.get(f.getValue()));
            if (root == null) continue;
            JsonElement converted = rewrite(root, used.getOrDefault(f.getKey(), new Cells(new JsonObject())), new boolean[] {false});
            if (converted.equals(root)) continue;
            out.put(f.getValue(), converted.toString().getBytes(StandardCharsets.UTF_8));
            stats.add("1182_density_function");
        }
        return out;
    }

    private static JsonElement parse(byte[] data) {
        try {
            return JsonParser.parseString(new String(data, StandardCharsets.UTF_8));
        } catch (RuntimeException e) {
            return null;
        }
    }

    private record Cells(int minY, int height, int cellWidth, int cellHeight, JsonObject sampling, JsonObject top, JsonObject bottom,
            JsonObject shaper) {
        Cells(JsonObject noise) {
            this(intOf(noise, "min_y", 0), intOf(noise, "height", 256), 4 * intOf(noise, "size_horizontal", 1), 4 * intOf(noise, "size_vertical", 2),
                    noise.get("sampling") instanceof JsonObject s ? s : new JsonObject(),
                    noise.get("top_slide") instanceof JsonObject t ? t : null, noise.get("bottom_slide") instanceof JsonObject b ? b : null,
                    noise.get("terrain_shaper") instanceof JsonObject s ? s : null);
        }
    }

    private static JsonElement rewrite(JsonElement e, Cells cells, boolean[] spline) {
        if (e instanceof JsonArray a) {
            JsonArray out = new JsonArray();
            for (JsonElement x : a) out.add(rewrite(x, cells, spline));
            return out;
        }
        if (!(e instanceof JsonObject o)) return e;
        JsonObject copy = new JsonObject();
        for (Map.Entry<String, JsonElement> entry : o.entrySet()) copy.add(entry.getKey(), rewrite(entry.getValue(), cells, spline));
        String type = o.get("type") instanceof JsonPrimitive p && p.isString() ? p.getAsString() : null;
        if (type == null) return copy;
        if (type.equals("minecraft:slide") || type.equals("slide")) return slide(cells, copy.get("argument"));
        if ((type.equals("minecraft:old_blended_noise") || type.equals("old_blended_noise")) && !copy.has("xz_scale")) {
            copy.addProperty("xz_scale", doubleOf(cells.sampling, "xz_scale", 1.0) / cells.cellWidth);
            copy.addProperty("y_scale", doubleOf(cells.sampling, "y_scale", 1.0) / cells.cellHeight);
            copy.addProperty("xz_factor", doubleOf(cells.sampling, "xz_factor", 80.0));
            copy.addProperty("y_factor", doubleOf(cells.sampling, "y_factor", 160.0));
            // 1.21 limits the smear to 1..8 (8: vanilla overworld); a 1.18.2 file with 16-block cells smeared over 16
            copy.addProperty("smear_scale_multiplier", (double) Math.min(8, cells.cellHeight));
            return copy;
        }
        if (type.equals("minecraft:terrain_shaper_spline") || type.equals("terrain_shaper_spline")) {
            JsonElement made = terrainSpline(cells, copy);
            if (made != null) return made;
            spline[0] = true;
        }
        return copy;
    }

    /**
     * {@code terrain_shaper_spline} (1.18.2 {@code TerrainShaper}): the file's spline of that name over the continents, erosion, weirdness and ridges
     * of the function's three inputs, the offset moved by the shaper's -0.50375, clamped. Null when the settings hold no such spline.
     */
    private static JsonElement terrainSpline(Cells cells, JsonObject function) {
        if (cells.shaper == null || !(function.get("spline") instanceof JsonPrimitive which)) return null;
        JsonElement tree = cells.shaper.get(which.getAsString());
        JsonElement continents = function.get("continentalness");
        JsonElement erosion = function.get("erosion");
        JsonElement weirdness = function.get("weirdness");
        if (tree == null || continents == null || erosion == null || weirdness == null) return null;
        // ridges: -3 * (abs(abs(weirdness) - 2/3) - 1/3)
        JsonElement ridges = binary("minecraft:mul", new JsonPrimitive(-3.0), binary("minecraft:add", new JsonPrimitive(-1.0 / 3.0),
                unary("minecraft:abs", binary("minecraft:add", new JsonPrimitive(-2.0 / 3.0), unary("minecraft:abs", weirdness)))));
        JsonElement points = splinePoints(tree, Map.of("continents", continents, "erosion", erosion, "weirdness", weirdness, "ridges", ridges));
        if (points == null) return null;
        JsonObject value = new JsonObject();
        value.addProperty("type", "minecraft:spline");
        value.add("spline", points);
        JsonElement shaped = which.getAsString().equals("offset") ? binary("minecraft:add", new JsonPrimitive(-0.50375), value) : value;
        JsonObject clamp = new JsonObject();
        clamp.addProperty("type", "minecraft:clamp");
        clamp.add("input", shaped);
        clamp.addProperty("min", doubleOf(function, "min_value", -1000000.0));
        clamp.addProperty("max", doubleOf(function, "max_value", 1000000.0));
        return clamp;
    }

    /** A 1.18.2 cubic spline with its coordinate names replaced by the density functions they stand for; null for a name it did not have. */
    private static JsonElement splinePoints(JsonElement spline, Map<String, JsonElement> coordinates) {
        if (!(spline instanceof JsonObject o)) return spline;
        if (!(o.get("coordinate") instanceof JsonPrimitive name) || !(o.get("points") instanceof JsonArray points)) return null;
        JsonElement coordinate = coordinates.get(name.getAsString());
        if (coordinate == null) return null;
        JsonArray out = new JsonArray();
        for (JsonElement p : points) {
            JsonObject point = p.getAsJsonObject().deepCopy();
            JsonElement value = splinePoints(point.get("value"), coordinates);
            if (value == null) return null;
            point.add("value", value);
            out.add(point);
        }
        JsonObject made = new JsonObject();
        made.add("coordinate", coordinate);
        made.add("points", out);
        return made;
    }

    private static JsonObject unary(String type, JsonElement argument) {
        JsonObject o = new JsonObject();
        o.addProperty("type", type);
        o.add("argument", argument);
        return o;
    }

    /** {@code slide(argument)} with the file's slides (1.18.2 {@code NoiseChunk}): towards the target over size cells, offset cells from the top or bottom. */
    private static JsonElement slide(Cells cells, JsonElement argument) {
        JsonElement density = argument == null ? new JsonPrimitive(0.0) : argument;
        int top = cells.minY + cells.height;
        if (cells.top != null && intOf(cells.top, "size", 0) > 0) {
            int size = intOf(cells.top, "size", 0);
            int offset = intOf(cells.top, "offset", 0);
            density = lerp(gradient(top - (size + offset) * cells.cellHeight, top - offset * cells.cellHeight, 1.0, 0.0),
                    doubleOf(cells.top, "target", 0.0), density);
        }
        if (cells.bottom != null && intOf(cells.bottom, "size", 0) > 0) {
            int size = intOf(cells.bottom, "size", 0);
            int offset = intOf(cells.bottom, "offset", 0);
            density = lerp(gradient(cells.minY + offset * cells.cellHeight, cells.minY + (size + offset) * cells.cellHeight, 0.0, 1.0),
                    doubleOf(cells.bottom, "target", 0.0), density);
        }
        return density;
    }

    private static JsonObject gradient(int fromY, int toY, double fromValue, double toValue) {
        JsonObject g = new JsonObject();
        g.addProperty("type", "minecraft:y_clamped_gradient");
        g.addProperty("from_y", fromY);
        g.addProperty("to_y", toY);
        g.addProperty("from_value", fromValue);
        g.addProperty("to_value", toValue);
        return g;
    }

    /** 1.21's {@code DensityFunctions.lerp(delta, min, max)}: {@code delta * (max - min) + min}. */
    private static JsonObject lerp(JsonElement delta, double min, JsonElement max) {
        return binary("minecraft:add", binary("minecraft:mul", delta, binary("minecraft:add", max, new JsonPrimitive(-min))), new JsonPrimitive(min));
    }

    private static JsonObject binary(String type, JsonElement a, JsonElement b) {
        JsonObject o = new JsonObject();
        o.addProperty("type", type);
        o.add("argument1", a);
        o.add("argument2", b);
        return o;
    }

    /** {@code OverworldBiomeBuilder.spawnTarget()}: inland continentalness, any weirdness but the middle band. */
    private static JsonArray overworldSpawnTarget() {
        JsonArray out = new JsonArray();
        out.add(point(-1.0, -0.16));
        out.add(point(0.16, 1.0));
        return out;
    }

    private static JsonObject point(double weirdnessMin, double weirdnessMax) {
        JsonObject p = new JsonObject();
        p.add("temperature", span(-1.0, 1.0));
        p.add("humidity", span(-1.0, 1.0));
        p.add("continentalness", span(-0.11, 1.0));
        p.add("erosion", span(-1.0, 1.0));
        p.addProperty("depth", 0.0);
        p.add("weirdness", span(weirdnessMin, weirdnessMax));
        p.addProperty("offset", 0.0);
        return p;
    }

    private static JsonArray span(double min, double max) {
        JsonArray a = new JsonArray();
        a.add(min);
        a.add(max);
        return a;
    }

    private static int intOf(JsonObject o, String key, int fallback) {
        return o.get(key) instanceof JsonPrimitive p && p.isNumber() ? p.getAsInt() : fallback;
    }

    private static double doubleOf(JsonObject o, String key, double fallback) {
        return o.get(key) instanceof JsonPrimitive p && p.isNumber() ? p.getAsDouble() : fallback;
    }
}
