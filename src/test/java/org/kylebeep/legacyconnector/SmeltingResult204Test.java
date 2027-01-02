package org.kylebeep.legacyconnector;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_20_1.migrate.RemovedLoading204;

/** NeoForge 20.2's cooking result: an item id, an object with "item", or (converted data) 1.21.1's stack. */
class SmeltingResult204Test {

    @BeforeAll
    static void bootstrap() {
        GameForTests.boot();
    }

    @Test
    void readsAllThreeShapes() {
        var codec = RemovedLoading204.smeltingResultCodec();
        for (String json : new String[] {"\"minecraft:stick\"", "{\"item\":\"minecraft:stick\"}", "{\"id\":\"minecraft:stick\",\"count\":1}"}) {
            var stack = codec.parse(JsonOps.INSTANCE, JsonParser.parseString(json)).getOrThrow();
            assertEquals(Items.STICK, stack.getItem(), json);
        }
        var two = codec.parse(JsonOps.INSTANCE, JsonParser.parseString("{\"item\":\"minecraft:stick\",\"count\":2}")).getOrThrow();
        assertEquals(2, two.getCount());
    }
}
