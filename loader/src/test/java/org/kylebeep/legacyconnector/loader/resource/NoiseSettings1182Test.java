package org.kylebeep.legacyconnector.loader.resource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** ATM7 run s2: 1.18.2 noise settings (a router, slides and sampling in "noise", no spawn target) were left out of the registry. */
class NoiseSettings1182Test {
    private static JsonObject settings(String router) {
        return JsonParser.parseString("""
                {"sea_level": 0, "noise": {"min_y": -64, "height": 384, "size_horizontal": 1, "size_vertical": 2,
                  "sampling": {"xz_scale": 1, "y_scale": 1, "xz_factor": 80, "y_factor": 160},
                  "top_slide": {"target": -0.078125, "size": 2, "offset": 8},
                  "bottom_slide": {"target": 0.1171875, "size": 3, "offset": 0},
                  "terrain_shaper": {"offset": 0, "factor": 0, "jaggedness": 0}},
                 "noise_router": {"final_density": %s}}
                """.formatted(router)).getAsJsonObject();
    }

    @Test
    void aRouterWithoutSpawnTargetIs1182AndGetsTheOverworldOne() {
        JsonObject o = settings("0");
        assertTrue(NoiseSettings1182.is1182(o));
        assertFalse(NoiseSettings1182.convert(o));
        assertEquals(2, o.getAsJsonArray("spawn_target").size());
        assertEquals(-0.11, o.getAsJsonArray("spawn_target").get(0).getAsJsonObject().getAsJsonArray("continentalness").get(0).getAsDouble());
        assertFalse(o.getAsJsonObject("noise").has("sampling"));
        assertFalse(o.getAsJsonObject("noise").has("top_slide"));
        assertFalse(NoiseSettings1182.is1182(o), "once");
    }

    @Test
    void oldBlendedNoiseTakesTheSamplingPerCell() {
        JsonObject o = settings("{\"type\": \"minecraft:old_blended_noise\"}");
        NoiseSettings1182.convert(o);
        JsonObject noise = o.getAsJsonObject("noise_router").getAsJsonObject("final_density");
        // vanilla 1.18.2's overworld sampling is 1.21.1's overworld base noise
        assertEquals(0.25, noise.get("xz_scale").getAsDouble());
        assertEquals(0.125, noise.get("y_scale").getAsDouble());
        assertEquals(80.0, noise.get("xz_factor").getAsDouble());
        assertEquals(160.0, noise.get("y_factor").getAsDouble());
        assertEquals(8.0, noise.get("smear_scale_multiplier").getAsDouble());
    }

    @Test
    void aSlideBecomesLerpsOnTheFilesSlides() {
        JsonObject o = settings("{\"type\": \"minecraft:slide\", \"argument\": 0.5}");
        NoiseSettings1182.convert(o);
        // bottom (applied last): add(mul(gradient, add(inner, -target)), target)
        JsonObject bottom = o.getAsJsonObject("noise_router").getAsJsonObject("final_density");
        assertEquals("minecraft:add", bottom.get("type").getAsString());
        assertEquals(0.1171875, bottom.get("argument2").getAsDouble());
        JsonObject g = bottom.getAsJsonObject("argument1").getAsJsonObject("argument1");
        assertEquals("minecraft:y_clamped_gradient", g.get("type").getAsString());
        assertEquals(-64, g.get("from_y").getAsInt());
        assertEquals(-64 + 3 * 8, g.get("to_y").getAsInt());
        // top: from 320 - (2 + 8) * 8 (value 1) to 320 - 8 * 8 (value 0), the overworld's 1.21 slide
        JsonObject top = bottom.getAsJsonObject("argument1").getAsJsonObject("argument2").getAsJsonObject("argument1");
        assertEquals(-0.078125, top.get("argument2").getAsDouble());
        JsonObject tg = top.getAsJsonObject("argument1").getAsJsonObject("argument1");
        assertEquals(240, tg.get("from_y").getAsInt());
        assertEquals(256, tg.get("to_y").getAsInt());
        assertEquals(1.0, tg.get("from_value").getAsDouble());
        assertEquals(0.5, top.getAsJsonObject("argument1").getAsJsonObject("argument2").get("argument1").getAsDouble(), "the slid input");
    }

    @Test
    void aTerrainShaperSplineIsCounted() {
        JsonObject o = settings("{\"type\": \"minecraft:terrain_shaper_spline\", \"spline\": \"offset\"}");
        assertTrue(NoiseSettings1182.convert(o));
    }

    /** 1.18.2's slide in a density function file: gone in 1.21.1, which refused the file and with it the settings and the dimension. */
    @Test
    void functionFilesGetTheSlidesOfTheSettingsThatNameThem() {
        Map<String, byte[]> jar = new LinkedHashMap<>();
        jar.put("data/m/worldgen/noise_settings/s.json", settings("\"m:outer\"").toString().getBytes(StandardCharsets.UTF_8));
        jar.put("data/m/worldgen/density_function/outer.json", "\"m:inner\"".getBytes(StandardCharsets.UTF_8));
        jar.put("data/m/worldgen/density_function/inner.json",
                "{\"type\": \"minecraft:slide\", \"argument\": 0.5}".getBytes(StandardCharsets.UTF_8));
        jar.put("data/m/worldgen/density_function/unused.json",
                "{\"type\": \"minecraft:squeeze\", \"argument\": {\"type\": \"minecraft:slide\", \"argument\": 0.5}}".getBytes(StandardCharsets.UTF_8));
        DataConverter1201.Stats stats = new DataConverter1201.Stats();

        Map<String, byte[]> out = Data1182.convertAll(jar, stats);

        String inner = new String(out.get("data/m/worldgen/density_function/inner.json"), StandardCharsets.UTF_8);
        assertFalse(inner.contains("slide"), inner);
        assertTrue(inner.contains("y_clamped_gradient"), inner);
        assertEquals("{\"type\":\"minecraft:squeeze\",\"argument\":0.5}",
                new String(out.get("data/m/worldgen/density_function/unused.json"), StandardCharsets.UTF_8));
        assertEquals("\"m:inner\"", new String(out.get("data/m/worldgen/density_function/outer.json"), StandardCharsets.UTF_8));
        assertTrue(NoiseSettings1182.is1182(JsonParser.parseString(
                new String(out.get("data/m/worldgen/noise_settings/s.json"), StandardCharsets.UTF_8)).getAsJsonObject()), "converted later");
    }

    @Test
    void aTerrainShaperSplineBecomesASplineOverTheFilesShaper() {
        JsonObject o = settings("{\"type\": \"minecraft:terrain_shaper_spline\", \"spline\": \"offset\", \"continentalness\": \"m:c\","
                + " \"erosion\": 0.1, \"weirdness\": 0.2, \"min_value\": -0.8, \"max_value\": 2.5}");
        o.getAsJsonObject("noise").getAsJsonObject("terrain_shaper").add("offset", JsonParser.parseString("""
                {"coordinate": "continents", "points": [{"location": 0, "derivative": 0,
                  "value": {"coordinate": "ridges", "points": [{"location": 0, "derivative": 0, "value": 0.5}]}}]}
                """));

        assertFalse(NoiseSettings1182.convert(o));

        JsonObject clamp = o.getAsJsonObject("noise_router").getAsJsonObject("final_density");
        assertEquals("minecraft:clamp", clamp.get("type").getAsString());
        assertEquals(-0.8, clamp.get("min").getAsDouble());
        assertEquals(2.5, clamp.get("max").getAsDouble());
        JsonObject moved = clamp.getAsJsonObject("input");
        assertEquals(-0.50375, moved.get("argument1").getAsDouble());
        JsonObject spline = moved.getAsJsonObject("argument2").getAsJsonObject("spline");
        assertEquals("m:c", spline.get("coordinate").getAsString());
        JsonObject inner = spline.getAsJsonArray("points").get(0).getAsJsonObject().getAsJsonObject("value");
        assertEquals("minecraft:mul", inner.getAsJsonObject("coordinate").get("type").getAsString(), "ridges from the weirdness");
    }
}
