package org.kylebeep.legacyconnector;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_20_1.migrate.RemovedLoading204;

/** The codec helpers 1.21.1 dropped that 20.2 to 20.4 mods build their serializers with. */
class LoadingCodecs204Test {

    @Test
    void aJsonSerializerBecomesACodecAndItsExceptionAnError() {
        Codec<Integer> codec = RemovedLoading204.adaptJsonSerializer(json -> json.getAsJsonObject().get("n").getAsInt(),
                n -> JsonParser.parseString("{\"n\":" + n + "}"));
        assertEquals(3, codec.parse(JsonOps.INSTANCE, JsonParser.parseString("{\"n\":3}")).getOrThrow());
        assertEquals("{\"n\":4}", codec.encodeStart(JsonOps.INSTANCE, 4).getOrThrow().toString());
        assertTrue(codec.parse(JsonOps.INSTANCE, new JsonPrimitive("x")).isError());
    }

    @Test
    void stringsAndDocuments() {
        assertTrue(RemovedLoading204.sizeLimitedString(2, 3).parse(JsonOps.INSTANCE, new JsonPrimitive("abcd")).isError());
        var document = RemovedLoading204.flatJson().parse(JsonOps.INSTANCE, new JsonPrimitive("{\"a\":1}")).getOrThrow();
        assertEquals(1, document.getAsJsonObject().get("a").getAsInt());
        var either = RemovedLoading204.either(Codec.INT, Codec.STRING);
        assertEquals("s", either.parse(JsonOps.INSTANCE, new JsonPrimitive("s")).getOrThrow().right().orElseThrow());
    }
}
