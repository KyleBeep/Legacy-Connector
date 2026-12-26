package org.kylebeep.legacyconnector.compat.kubejs.old;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.latvian.mods.rhino.Context;
import dev.latvian.mods.rhino.ContextFactory;
import dev.latvian.mods.rhino.Function;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/** old-scripts.js without the game: Rhino reads it, and everything it asks of the Java side is there. */
class OldScriptsPreludeTest {
    private static String prelude() throws Exception {
        try (InputStream in = OldScriptsPreludeTest.class.getResourceAsStream("/legacyconnector/kubejs/old-scripts.js")) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    void rhinoReadsIt() throws Exception {
        Context cx = new ContextFactory().enter();
        Object f = cx.evaluateString(cx.initStandardObjects(), prelude(), "old-scripts.js", 1, null);
        assertInstanceOf(Function.class, f);
    }

    @Test
    void theHostHasEveryMethodItCalls() throws Exception {
        String host = Files.readString(Path.of("src/main/java/org/kylebeep/legacyconnector/compat/kubejs/old/OldHost.java"));
        Set<String> missing = new TreeSet<>();
        var m = Pattern.compile("\\bLC\\.(\\w+)\\(").matcher(prelude());
        int calls = 0;
        while (m.find()) {
            calls++;
            if (!Pattern.compile("\\n    public [^=;]*\\b" + m.group(1) + "\\(").matcher(host).find()) missing.add(m.group(1));
        }
        assertTrue(calls > 50);
        assertEquals(Set.of(), missing);
    }
}
