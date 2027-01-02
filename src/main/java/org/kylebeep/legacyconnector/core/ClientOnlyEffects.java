package org.kylebeep.legacyconnector.core;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * Effects an old mod's client code gave an entity by itself (a particle that blinds the player). The server does not have them and so never takes them
 * away, and a client never ends an effect on its own, in the old game as in this one: the player kept an entry at 0:00 until it died or joined again,
 * and one of blindness also kept it from sprinting. Here such an entry goes when its time is over, which the old game did not do.
 */
public final class ClientOnlyEffects {
    private ClientOnlyEffects() {}

    /** Client entities only, so read and written by the client thread alone. */
    private static final Map<LivingEntity, Set<Holder<MobEffect>>> GIVEN = new WeakHashMap<>();

    /** Called after an old mod's {@code addPotionEffect}; on a server it does nothing. */
    public static void added(LivingEntity entity, Holder<MobEffect> effect) {
        if (!entity.level().isClientSide()) return;
        // taken out and put back: a player made anew keeps its number, and the map must hold the new object
        Set<Holder<MobEffect>> set = GIVEN.remove(entity);
        if (set == null) set = new HashSet<>();
        set.add(effect);
        GIVEN.put(entity, set);
    }

    public static void onEntityTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof LivingEntity entity) || !entity.level().isClientSide() || GIVEN.isEmpty()) return;
        Set<Holder<MobEffect>> set = GIVEN.get(entity);
        if (set == null) return;
        expire(set, entity::getEffect, entity::removeEffect);
        if (set.isEmpty()) GIVEN.remove(entity);
    }

    /** Ends those of {@code given} whose time is over, and forgets those the entity no longer has. */
    static <E> void expire(Set<E> given, Function<E, MobEffectInstance> active, Consumer<E> remove) {
        given.removeIf(effect -> {
            MobEffectInstance instance = active.apply(effect);
            if (instance == null) return true;
            if (instance.isInfiniteDuration() || instance.getDuration() > 0) return false;
            remove.accept(effect);
            return true;
        });
    }
}
