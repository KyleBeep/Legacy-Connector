package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ScannedMixinPackage1201Test {
    private static Map<String, byte[]> classes() {
        Map<String, byte[]> m = new HashMap<>();
        m.put("a/mixin/Given.class", new byte[0]);
        m.put("a/mixin/Kept.class", new byte[0]);
        return m;
    }

    @Test
    void aGivenUpClassLeavesOnlyAPackageThePluginScans() {
        Map<String, byte[]> scanned = classes();
        Forge1201Transformer.removeGivenUpFromScannedPackage("{\"package\":\"a.mixin\",\"plugin\":\"a.Plugin\"}", scanned, Set.of("a/mixin/Given"));
        assertEquals(Set.of("a/mixin/Kept.class"), scanned.keySet());
        Map<String, byte[]> listed = classes();
        Forge1201Transformer.removeGivenUpFromScannedPackage("{\"package\":\"a.mixin\",\"plugin\":\"a.Plugin\",\"mixins\":[\"Kept\"]}", listed, Set.of("a/mixin/Given"));
        assertEquals(2, listed.size());
    }
}
