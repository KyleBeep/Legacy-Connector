package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** A subclass of Advancement.Builder (BCLib's) passes 1.20.1's telemetry flag to a constructor 1.21.1 does not have. */
class BuilderSuperArgumentTest implements Opcodes {
    @Test
    void theFlagIsDropped() {
        ClassNode n = new ClassNode();
        n.name = "lib/OrderedBuilder";
        n.superName = "net/minecraft/advancements/Advancement$Builder";
        MethodNode ctor = new MethodNode(ACC_PUBLIC, "<init>", "()V", null, null);
        ctor.instructions.add(new VarInsnNode(ALOAD, 0));
        ctor.instructions.add(new InsnNode(ICONST_0));
        MethodInsnNode call = new MethodInsnNode(INVOKESPECIAL, n.superName, "<init>", "(Z)V", false);
        ctor.instructions.add(call);
        ctor.instructions.add(new InsnNode(RETURN));
        n.methods.add(ctor);

        assertEquals(1, HostSuperRebase1201.dropSuperArguments(List.of(n)));
        assertEquals("()V", call.desc);
        assertEquals(POP, call.getPrevious().getOpcode());
    }
}
