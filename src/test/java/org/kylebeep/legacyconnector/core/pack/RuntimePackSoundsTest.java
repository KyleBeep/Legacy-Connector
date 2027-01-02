package org.kylebeep.legacyconnector.core.pack;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonParser;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

class RuntimePackSoundsTest {
    @Test
    void namesWithCapitalsComeOutAsTheRegistryHasThem() throws Exception {
        byte[] file = "{\"lambLiving1\": {\"sounds\": [{\"name\": \"farm:Sheep/lambLiving1\"}, \"random/Pop\"]}}".getBytes(StandardCharsets.UTF_8);
        String out;
        try (InputStream in = LegacyRuntimePacks1122.sounds(ResourceLocation.fromNamespaceAndPath("farm", "sounds.json"), () -> new ByteArrayInputStream(file)).get()) {
            out = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        assertEquals(JsonParser.parseString("{\"lambliving1\": {\"sounds\": [{\"name\": \"farm:sheep/lambliving1\"}, \"minecraft:random/pop\"]}}"),
                JsonParser.parseString(out));
    }
}
