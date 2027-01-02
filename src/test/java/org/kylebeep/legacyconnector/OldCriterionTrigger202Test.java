package org.kylebeep.legacyconnector;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.util.Optional;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyCriterionInstance;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyDeserializationContext;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacySimpleCriterionTrigger;

/** An advancement trigger written for 20.2 overrides other methods than a 1.20.1 one; the codec has to reach them. */
class OldCriterionTrigger202Test {

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    /** As a 20.2 mod writes it: an Optional player predicate, serializeToJson without a context. */
    static final class Trigger202 extends LegacySimpleCriterionTrigger<Trigger202.Instance> {
        @Override
        public net.minecraft.resources.ResourceLocation getId() {
            return null; // a 20.2 trigger has none and the stand-in asks the trigger registry, which needs the game
        }

        @Override
        protected Instance createInstance(JsonObject json, Optional<ContextAwarePredicate> player, LegacyDeserializationContext context) {
            return new Instance(player, json.get("kind").getAsString());
        }

        static final class Instance extends LegacyCriterionInstance {
            final String kind;

            Instance(Optional<ContextAwarePredicate> player, String kind) {
                super(player);
                this.kind = kind;
            }

            @Override
            public JsonObject serializeToJson() {
                JsonObject json = super.serializeToJson();
                json.addProperty("kind", kind);
                return json;
            }
        }
    }

    @Test
    void the202MethodsAreCalledToReadAndToWrite() {
        var codec = new Trigger202().codec();
        var read = codec.parse(JsonOps.INSTANCE, JsonParser.parseString("{\"kind\":\"lore\"}")).getOrThrow();
        assertEquals("lore", read.kind);
        assertTrue(read.player().isPresent()); // "any player": what no predicate means
        var written = codec.encodeStart(JsonOps.INSTANCE, read).getOrThrow().getAsJsonObject();
        assertEquals("lore", written.get("kind").getAsString());
    }

    @Test
    void anAbsentPredicateIsAnEmptyOptional() {
        assertTrue(org.kylebeep.legacyconnector.v1_20_1.migrate.OptionalReaders202.location(null).isEmpty());
        assertTrue(org.kylebeep.legacyconnector.v1_20_1.migrate.OptionalReaders202.entityContext(new JsonObject(), "player", null).isEmpty());
    }
}
