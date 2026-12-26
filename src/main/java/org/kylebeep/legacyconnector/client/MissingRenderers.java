package org.kylebeep.legacyconnector.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.LoggerFactory;

/**
 * Names the legacy entities that draw nothing. The dispatcher builds its renderers before some old mods register theirs (1.13.2's {@code ModelRegistryEvent}),
 * so the list is only made once loading is over: a type whose renderer came late is not on it.
 */
public final class MissingRenderers {
    private static List<EntityType<?>> waiting;

    private MissingRenderers() {}

    /** The types that got a stand-in when the dispatcher built its renderers; a later reload replaces the list. */
    public static void noted(List<EntityType<?>> types) {
        boolean listening = waiting != null;
        waiting = List.copyOf(types);
        if (listening) return;
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, new Consumer<>() {
            @Override
            public void accept(ClientTickEvent.Post event) {
                Minecraft mc = Minecraft.getInstance();
                if (mc.getOverlay() != null || waiting == null) return;
                List<EntityType<?>> left = still(waiting, mc.getEntityRenderDispatcher().renderers, r -> r.getClass() == NoopRenderer.class);
                waiting = null;
                NeoForge.EVENT_BUS.unregister(this);
                if (left.isEmpty()) return;
                LoggerFactory.getLogger("LegacyConnector/Render").warn("Legacy entities without a renderer (their mod registered none, often because its client"
                        + " setup failed earlier in the log); they render nothing: {}", left.stream().map(BuiltInRegistries.ENTITY_TYPE::getKey).toList());
            }
        });
    }

    /** Those of {@code types} that have no renderer or still the stand-in. */
    static <K, V> List<K> still(List<K> types, Map<? extends K, ? extends V> renderers, Predicate<? super V> standIn) {
        List<K> left = new ArrayList<>();
        for (K type : types) {
            V now = renderers.get(type);
            if (now == null || standIn.test(now)) left.add(type);
        }
        return left;
    }
}
