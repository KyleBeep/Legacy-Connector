package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.kylebeep.legacyconnector.loader.mapping.McpMappings;
import org.kylebeep.legacyconnector.loader.shim.ClassInfo;
import org.kylebeep.legacyconnector.loader.shim.ShimIndex;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** 1.7.10 and 1.12.2: a mod's own getFullSlabName beside its override func_150002_b of the game's; the override must be the one the host reaches. */
class LostOverrideTest {
    private static final String SLAB = "net/minecraft/block/BlockSlab";
    private static final String DESC = "(I)Ljava/lang/String;";

    private static ClassNode cls(String name, String superName, String... interfaces) {
        ClassNode c = new ClassNode();
        c.version = Opcodes.V1_6;
        c.access = Opcodes.ACC_PUBLIC;
        c.name = name;
        c.superName = superName;
        c.interfaces = List.of(interfaces);
        return c;
    }

    private static MethodNode method(ClassNode owner, String name, AbstractInsnNode... code) {
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, name, DESC, null, null);
        for (AbstractInsnNode i : code) m.instructions.add(i);
        m.instructions.add(new InsnNode(Opcodes.ARETURN));
        m.maxStack = 2;
        m.maxLocals = 2;
        owner.methods.add(m);
        return m;
    }

    private static void put(Map<String, byte[]> classes, ClassNode c) {
        ClassWriter w = new ClassWriter(0);
        c.accept(w);
        classes.put(c.name, w.toByteArray());
    }

    private static ClassNode read(byte[] data) {
        ClassNode c = new ClassNode();
        new ClassReader(data).accept(c, 0);
        return c;
    }

    private static LegacyRemapper remapper() throws Exception {
        String shim = LegacyVersion.V1_7_10.linkPrefix() + SLAB;
        ClassNode slab = cls(shim, "java/lang/Object");
        method(slab, "getFullSlabName", new InsnNode(Opcodes.ACONST_NULL));
        return new LegacyRemapper(LegacyVersion.V1_7_10, McpMappings.forVersion(LegacyVersion.V1_7_10), new ShimIndex(Map.of(shim, ClassInfo.of(slab))), null);
    }

    private static Map<String, byte[]> mod(String... interfaces) {
        Map<String, byte[]> classes = new HashMap<>();
        ClassNode slab = cls("mod/Slab", SLAB, interfaces);
        method(slab, "getFullSlabName", new InsnNode(Opcodes.ACONST_NULL));
        method(slab, "func_150002_b", new VarInsnNode(Opcodes.ALOAD, 0), new VarInsnNode(Opcodes.ILOAD, 1),
                new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "mod/Slab", "getFullSlabName", DESC, false));
        put(classes, slab);
        ClassNode sub = cls("mod/SubSlab", "mod/Slab");
        method(sub, "getFullSlabName", new InsnNode(Opcodes.ACONST_NULL));
        put(classes, sub);
        return classes;
    }

    @Test
    void theOwnMethodItsCallersAndSubclassOverridesAreRenamed() throws Exception {
        Map<String, byte[]> classes = mod();

        SelfCallCollisions.Result r = remapper().reachOverrides(classes, Map.of());

        ClassNode slab = read(classes.get("mod/Slab"));
        assertEquals(List.of("getFullSlabName$mod", "func_150002_b"), slab.methods.stream().map(m -> m.name).toList());
        for (AbstractInsnNode i = slab.methods.get(1).instructions.getFirst(); i != null; i = i.getNext()) {
            if (i instanceof MethodInsnNode call) assertEquals("getFullSlabName$mod", call.name);
        }
        assertEquals("getFullSlabName$mod", read(classes.get("mod/SubSlab")).methods.get(0).name);
        assertEquals(2, r.renamed().size(), r.renamed().toString());
    }

    @Test
    void aNameAnotherModsTypeMayDeclareStays() throws Exception {
        SelfCallCollisions.Result r = remapper().reachOverrides(mod("othermod/api/INamed"), Map.of());

        assertTrue(r.renamed().isEmpty(), r.renamed().toString());
    }
}
