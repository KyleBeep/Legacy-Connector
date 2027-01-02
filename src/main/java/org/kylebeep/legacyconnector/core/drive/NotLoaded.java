package org.kylebeep.legacyconnector.core.drive;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Predicate;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import org.kylebeep.legacyconnector.core.LegacyLifecycle;
import org.kylebeep.legacyconnector.v1_20_1.LoadGuard1201;

/**
 * The mods a drive was to go through that did not load: such a run would find nothing to use and pass. Each is a line {@code DRIVE FAILED: the ...},
 * which fails the suite or scene with the reason.
 */
final class NotLoaded {
    private static final int LONGEST = 300;

    private NotLoaded() {}

    /** @param asked the ids that are driven; empty for all mods */
    static List<String> lines(Set<String> asked) {
        Map<String, String> failed = new LinkedHashMap<>();
        // a mod that stopped in a late phase has its content, and is driven
        LegacyLifecycle.failures().forEach((mod, t) -> {
            if (!LegacyLifecycle.isPartlyLoaded(mod)) failed.put(mod.modernId, String.valueOf(t.getMessage()));
        });
        LoadGuard1201.leftOut().forEach(failed::putIfAbsent);
        return lines(asked, failed, id -> registers(BuiltInRegistries.BLOCK.keySet(), id) || registers(BuiltInRegistries.ITEM.keySet(), id)
                || registers(BuiltInRegistries.ENTITY_TYPE.keySet(), id));
    }

    private static boolean registers(Set<ResourceLocation> ids, String namespace) {
        return ids.stream().anyMatch(id -> id.getNamespace().equals(namespace));
    }

    static List<String> lines(Set<String> asked, Map<String, String> failed, Predicate<String> registered) {
        List<String> out = new ArrayList<>();
        for (String mod : new TreeSet<>(asked.isEmpty() ? failed.keySet() : asked)) {
            String why = failed.get(mod);
            if (why == null) {
                if (registered.test(mod)) continue;
                why = "nothing is registered under its id";
            } else {
                why = why.lines().findFirst().orElse("");
                int from = why.indexOf("failed during ");
                if (from >= 0) why = why.substring(from);
                if (why.length() > LONGEST) why = why.substring(0, LONGEST);
            }
            out.add("DRIVE FAILED: the driven mod " + mod + " did not load: " + why);
        }
        return out;
    }
}
