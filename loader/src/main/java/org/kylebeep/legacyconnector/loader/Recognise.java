package org.kylebeep.legacyconnector.loader;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * MEASURING ONLY (not for master): {@code Recognise <list file>} prints per jar "name TAB taken|refused TAB version TAB detail", the detail of a refused jar
 * being the line the game would report (the order of LegacyModLocator's checks).
 */
public final class Recognise {
    public static void main(String[] args) throws Exception {
        for (String line : Files.readAllLines(Path.of(args[0]))) {
            if (line.isBlank()) continue;
            Path p = Path.of(line);
            String out;
            try {
                LegacyJar jar = LegacyJarInspector.inspect(p);
                if (jar != null && jar.otherVersionReason != null) {
                    out = "refused\t-\t" + jar.otherVersionReason;
                } else if (jar != null) {
                    out = "taken\t" + (jar.sourceVersion != null ? jar.sourceVersion.id() : jar.version.id()) + "\t" + jar.versionEvidence;
                } else {
                    String why = Mc125Jars.takeApiDistribution(p);
                    var early = why == null ? McEarlyJars.takeUnsupported(p) : null;
                    if (early != null) why = "Minecraft " + early.era().folder + " mod: " + early.evidence();
                    if (why == null) why = Mc125Jars.takeUnsupported(p);
                    if (why == null) why = McEarlyJars.jarModLine(p, "mods");
                    if (why == null) why = LeftOutJars.reason(p, false);
                    out = "refused\t-\t" + (why == null ? "(nothing said: left to NeoForge)" : why);
                }
            } catch (Exception e) {
                out = "refused\t-\terror: " + e;
            }
            System.out.println("R\t" + p.getFileName() + "\t" + out.replace('\n', ' '));
        }
    }
}
