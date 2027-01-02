package org.kylebeep.legacyconnector.v1_20_1.migrate;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.List;
import java.util.Optional;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSet;

/**
 * The predicate readers and writers of 20.2 advancement triggers: as 1.20.1's ({@link CritCompat}), but an absent predicate is an empty Optional, not the
 * "any" constant.
 */
public final class OptionalReaders202 {
    private OptionalReaders202() {}

    private static boolean absent(JsonElement json) {
        return json == null || json.isJsonNull();
    }

    public static Optional<net.minecraft.advancements.critereon.DamagePredicate> damage(JsonElement json) {
        return absent(json) ? Optional.empty() : Optional.ofNullable(DroppedMembers1201.damageFromJson(json));
    }

    public static Optional<net.minecraft.advancements.critereon.DamageSourcePredicate> damageSource(JsonElement json) {
        return absent(json) ? Optional.empty() : Optional.ofNullable(CritCompat.damageSourceFromJson(json));
    }

    public static Optional<net.minecraft.advancements.critereon.DistancePredicate> distance(JsonElement json) {
        return absent(json) ? Optional.empty() : Optional.ofNullable(CritCompat.distanceFromJson(json));
    }

    public static Optional<net.minecraft.advancements.critereon.EntityPredicate> entity(JsonElement json) {
        return absent(json) ? Optional.empty() : Optional.ofNullable(CritCompat.entityPredicateFromJson(json));
    }

    public static Optional<net.minecraft.advancements.critereon.LocationPredicate> location(JsonElement json) {
        return absent(json) ? Optional.empty() : Optional.ofNullable(CritCompat.locationFromJson(json));
    }

    public static Optional<net.minecraft.advancements.critereon.MobEffectsPredicate> mobEffects(JsonElement json) {
        return absent(json) ? Optional.empty() : Optional.ofNullable(RemovedCalls1201.mobEffectsFromJson(json));
    }

    public static Optional<net.minecraft.advancements.critereon.StatePropertiesPredicate> stateProperties(JsonElement json) {
        return absent(json) ? Optional.empty() : Optional.ofNullable(Round4Compat.statePropertiesFromJson(json));
    }

    public static Optional<ContextAwarePredicate> entityContext(JsonObject json, String name, LegacyDeserializationContext context) {
        return absent(json.get(name)) ? Optional.empty() : Optional.of(CritCompat.entityFromJson(json, name, context));
    }

    public static Optional<ContextAwarePredicate> entityElement(String name, LegacyDeserializationContext context, JsonElement element) {
        if (absent(element)) return Optional.empty();
        JsonObject json = new JsonObject();
        json.add(name, element);
        return Optional.of(CritCompat.entityFromJson(json, name, context));
    }

    public static Optional<ContextAwarePredicate> context(String name, LegacyDeserializationContext context, JsonElement element, LootContextParamSet params) {
        return absent(element) ? Optional.empty() : Optional.ofNullable(CritCompat.fromElement(name, context, element, params));
    }

    public static JsonElement write(ContextAwarePredicate predicate) {
        return CritCompat.toJson(predicate);
    }

    public static JsonElement writeAll(List<ContextAwarePredicate> predicates) {
        JsonArray array = new JsonArray();
        predicates.forEach(p -> array.add(CritCompat.toJson(p)));
        return array;
    }
}
