package org.kylebeep.legacyconnector.loader.transform;

import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * {@code renderBackground(GuiGraphics, int, int, float)} of a 1.20.1 screen is a helper of the mod: the game had only {@code renderBackground(GuiGraphics)}.
 * 1.20.2 gave its own method that shape, and the helper became an override of it. The helper asks for the game's background, which is that method now, and
 * the two called each other until the stack ran out (the terminals of Tom's Simple Storage). The helper and the calls of it get a name of their own.
 */
final class OwnScreenBackground1201 {
    static final String NAME = "renderBackground", OWN = "legacyconnector$ownRenderBackground";
    static final String DESC = "(Lnet/minecraft/client/gui/GuiGraphics;IIF)V";
    private static final String SCREEN = "net/minecraft/client/gui/screens/Screen";

    private OwnScreenBackground1201() {}

    static int apply(ClassNode node, Mc1201Hierarchy h) {
        int n = 0;
        for (MethodNode m : node.methods) {
            if (m.name.equals(NAME) && m.desc.equals(DESC) && (m.access & Opcodes.ACC_STATIC) == 0 && h.isSubclassOf(node.name, SCREEN)) {
                m.name = OWN;
                n++;
            }
            if (m.instructions == null) continue;
            for (AbstractInsnNode in : m.instructions) {
                if (in instanceof MethodInsnNode c) {
                    if (c.name.equals(NAME) && c.desc.equals(DESC) && c.getOpcode() != Opcodes.INVOKESTATIC && own(c.owner, h)) {
                        c.name = OWN;
                        n++;
                    }
                } else if (in instanceof InvokeDynamicInsnNode indy) {
                    for (int i = 0; i < indy.bsmArgs.length; i++) {
                        if (indy.bsmArgs[i] instanceof Handle a && a.getName().equals(NAME) && a.getDesc().equals(DESC) && a.getTag() != Opcodes.H_INVOKESTATIC && own(a.getOwner(), h)) {
                            indy.bsmArgs[i] = new Handle(a.getTag(), a.getOwner(), OWN, DESC, a.isInterface());
                            n++;
                        }
                    }
                }
            }
        }
        return n;
    }

    /** A mod's screen class; a call on a class of the game cannot mean a mod's helper. */
    private static boolean own(String owner, Mc1201Hierarchy h) {
        return !owner.startsWith("net/minecraft/") && h.isSubclassOf(owner, SCREEN);
    }
}
