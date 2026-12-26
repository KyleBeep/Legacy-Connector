package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

class OwnScreenBackground1201Test {
    private static final String CONTAINER = "net/minecraft/client/gui/screens/inventory/AbstractContainerScreen";
    private static final String DESC = OwnScreenBackground1201.DESC;

    private static ClassNode type(String name, String superName) {
        ClassNode n = new ClassNode();
        n.version = Opcodes.V17;
        n.access = Opcodes.ACC_PUBLIC;
        n.name = name;
        n.superName = superName;
        n.interfaces = new ArrayList<>();
        return n;
    }

    private static MethodNode method(ClassNode in, String name, String desc, String callOwner, String call, String callDesc, int op) {
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, name, desc, null, null);
        m.visitVarInsn(Opcodes.ALOAD, 0);
        m.visitVarInsn(Opcodes.ALOAD, 1);
        if (callDesc.equals(DESC)) {
            m.visitVarInsn(Opcodes.ILOAD, 2);
            m.visitVarInsn(Opcodes.ILOAD, 3);
            m.visitVarInsn(Opcodes.FLOAD, 4);
        }
        m.visitMethodInsn(op, callOwner, call, callDesc, false);
        m.visitInsn(Opcodes.RETURN);
        m.maxStack = 5;
        m.maxLocals = 5;
        in.methods.add(m);
        return m;
    }

    private static MethodNode named(ClassNode n, String name) {
        return n.methods.stream().filter(m -> m.name.equals(name) && m.desc.equals(DESC)).findFirst().orElseThrow();
    }

    private static List<String> calls(MethodNode m) {
        List<String> out = new ArrayList<>();
        for (var in : m.instructions) if (in instanceof MethodInsnNode c) out.add(c.name);
        return out;
    }

    /** The base screen's helper calls super.renderBackground(graphics); the terminal calls the helper from render. */
    @Test
    void theModsHelperIsNoOverrideOfTheGamesMethod() {
        ClassNode base = type("my/BaseScreen", CONTAINER);
        method(base, "renderBackground", DESC, CONTAINER, "renderBackground", "(Lnet/minecraft/client/gui/GuiGraphics;)V", Opcodes.INVOKESPECIAL);
        ClassNode terminal = type("my/TerminalScreen", "my/BaseScreen");
        method(terminal, "render", DESC, "my/TerminalScreen", "renderBackground", DESC, Opcodes.INVOKEVIRTUAL);
        Mc1201Hierarchy h = new Mc1201Hierarchy().add(base).add(terminal);
        Mc1201Migration.apply(base, h);
        Mc1201Migration.apply(terminal, h);
        named(base, OwnScreenBackground1201.OWN);
        assertTrue(calls(named(base, "renderBackground")).contains("backgroundDrawingNow"), "the gate answers the game's method");
        assertEquals(List.of(OwnScreenBackground1201.OWN), calls(named(terminal, "render")));
    }

    @Test
    void anotherClassKeepsItsMethod() {
        ClassNode other = type("my/Panel", "java/lang/Object");
        method(other, "renderBackground", DESC, "my/Panel", "renderBackground", DESC, Opcodes.INVOKEVIRTUAL);
        assertEquals(0, OwnScreenBackground1201.apply(other, new Mc1201Hierarchy().add(other)));
    }
}
