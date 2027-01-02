package legacyconnector.v1_12_2.net.minecraft.block;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import legacyconnector.v1_12_2.net.minecraft.block.properties.IProperty;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Every block of the 1.12.2 game has the properties and values it had there, under its own name. A mod that reads a structure template
 * asks the block for each property by name ({@code getBlockState().getProperty("facing")}) and leaves air where there is none: Ancient
 * Warfare 2 lost the ladders, signs, fences and levers of its buildings while the game's blocks were plain stand-ins.
 *
 * <p>The table ({@code blockstates-1122.tsv}) is 1.12.2's; the metadata each value stands for is the oracle's ({@code canon} of
 * {@code vanilla-1122.tsv}).
 */
class VanillaStates1122Test {
    @BeforeAll
    static void boot() throws ReflectiveOperationException {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static String name(IProperty<?> property, Object value) {
        return ((IProperty) property).getName((Comparable) value);
    }

    private static List<String> lines(String resource) throws java.io.IOException {
        try (var in = VanillaStates1122Test.class.getResourceAsStream(resource)) {
            return new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8)).lines().filter(l -> !l.startsWith("#")).toList();
        }
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void everyVanillaBlockHasItsProperties() throws java.io.IOException {
        List<String> wrong = new ArrayList<>();
        int blocks = 0;
        for (String line : lines("/legacyconnector-tests/blockstates-1122.tsv")) {
            String[] parts = line.split("\t", 2);
            var expected = new TreeMap<String, Set<String>>();
            if (parts.length > 1 && !parts[1].isBlank()) {
                for (String p : parts[1].trim().split(" ")) {
                    String[] kv = p.split("=", 2);
                    expected.put(kv[0], new TreeSet<>(List.of(kv[1].split("\\|"))));
                }
            }
            blocks++;
            Block block = Block.getBlockFromName("minecraft:" + parts[0]);
            if (block == null) {
                wrong.add(parts[0] + ": no block");
                continue;
            }
            var actual = new TreeMap<String, Set<String>>();
            for (IProperty<?> property : block.getBlockState().getProperties()) {
                var values = new TreeSet<String>();
                for (Object value : property.getAllowedValues()) values.add(name(property, value));
                actual.put(property.getName(), values);
            }
            if (!actual.equals(expected)) {
                wrong.add(parts[0] + " (" + block.getClass().getName() + "): has " + actual + ", 1.12.2 had " + expected);
                continue;
            }
            // what a template does: each value by name onto the default state, and the state's metadata goes there and back
            for (String key : expected.keySet()) {
                IProperty property = block.getBlockState().getProperty(key);
                for (String value : expected.get(key)) {
                    var parsed = property.parseValue(value);
                    if (!parsed.isPresent()) {
                        wrong.add(parts[0] + ": " + key + "=" + value + " is not read");
                        continue;
                    }
                    IBlockState state = block.getDefaultState().withProperty(property, (Comparable) parsed.get());
                    // 1.12.2 wrote the observer's powered bit and did not read it back (the original game check compares both directions)
                    if (parts[0].equals("observer") && key.equals("powered")) continue;
                    int meta = block.getMetaFromState(state);
                    // 1.12.2 wrote these two bits and did not read them back (the observer's powered, the moving piston's sticky)
                    if (key.equals("powered") && parts[0].equals("observer") || key.equals("type") && parts[0].equals("piston_extension")) continue;
                    if (block.getMetaFromState(block.getStateFromMeta(meta)) != meta) wrong.add(parts[0] + ": " + key + "=" + value + " changes its metadata " + meta);
                }
            }
        }
        assertTrue(blocks > 250, blocks + " blocks in the table");
        assertTrue(wrong.isEmpty(), wrong.size() + " wrong:\n" + String.join("\n", wrong));
    }

    @Test
    void metadataOfEveryVanillaBlockReadsAsIn1122() throws java.io.IOException {
        List<String> wrong = new ArrayList<>();
        for (String line : lines("/legacyconnector/vanilla-1122.tsv")) {
            String[] p = line.split("\t");
            if (p.length < 4 || !p[0].equals("B") || !p[2].equals("*")) continue;
            for (int k = 3; k < p.length; k++) {
                if (!p[k].startsWith("canon=")) continue;
                Block block = Block.getBlockFromName(p[1]);
                // the moving piston: the table has no sticky bit for it, the original game itself reads one (tools/dev original check)
                if (block == null || p[1].equals("minecraft:piston_extension")) continue;
                String[] canon = p[k].substring("canon=".length()).split(",");
                var got = new ArrayList<String>();
                var expected = new ArrayList<String>();
                boolean plain = block.getBlockState().getProperties().isEmpty();
                for (int meta = 0; meta < canon.length; meta++) {
                    // 1.12.2 threw for a metadata the block has no state for (cake 7, a stem 8), which the table writes as 0
                    if (!plain && meta != 0 && canon[meta].equals("0")) continue;
                    expected.add(canon[meta]);
                    try {
                        got.add(Integer.toString(block.getMetaFromState(block.getStateFromMeta(meta))));
                    } catch (RuntimeException e) {
                        got.add(e.getClass().getSimpleName());
                    }
                }
                if (!got.equals(expected)) wrong.add(p[1] + ": 1.12.2 " + String.join(",", expected) + ", here " + String.join(",", got));
            }
        }
        assertTrue(wrong.isEmpty(), wrong.size() + " wrong:\n" + String.join("\n", wrong));
    }
}
