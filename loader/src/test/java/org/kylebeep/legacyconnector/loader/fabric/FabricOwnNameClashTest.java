package org.kylebeep.legacyconnector.loader.fabric;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.objectweb.asm.Opcodes.*;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** A mod's own {@code getItem()} beside its override of a game method that Mojang calls {@code getItem()}: the override called itself. */
class FabricOwnNameClashTest {
    @Test
    void theOwnMethodGetsAnotherName() throws Exception {
        ClassNode node = new ClassNode();
        node.visit(V17, ACC_PUBLIC, "mod/Weapon", null, "java/lang/Object", null);
        MethodNode own = new MethodNode(ACC_PROTECTED, "getItem", "()Ljava/lang/Object;", null, null);
        own.instructions.add(new InsnNode(ACONST_NULL));
        own.instructions.add(new InsnNode(ARETURN));
        MethodNode override = new MethodNode(ACC_PUBLIC, "method_1", "()Ljava/lang/Object;", null, null);
        override.instructions.add(new VarInsnNode(ALOAD, 0));
        override.instructions.add(new MethodInsnNode(INVOKEVIRTUAL, "mod/Weapon", "getItem", "()Ljava/lang/Object;", false));
        override.instructions.add(new InsnNode(ARETURN));
        node.methods.add(own);
        node.methods.add(override);
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(w);

        FabricNameTable table = new FabricNameTable();
        table.read(new java.io.BufferedReader(new java.io.StringReader("m\tmethod_1\tgetItem\n")));
        FabricNames names = new FabricNames(table);
        names.keepOwnNamesApart(List.of(w.toByteArray()));
        ClassNode out = new ClassNode();
        new ClassReader(names.renameClass(w.toByteArray())).accept(out, 0);

        assertEquals(List.of("getItem$own", "getItem"), out.methods.stream().map(m -> m.name).toList());
        MethodInsnNode call = (MethodInsnNode) out.methods.get(1).instructions.get(1);
        assertEquals("getItem$own", call.name);
    }
}
