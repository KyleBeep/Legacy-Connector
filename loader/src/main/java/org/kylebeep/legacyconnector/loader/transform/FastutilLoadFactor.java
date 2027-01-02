package org.kylebeep.legacyconnector.loader.transform;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * A load factor of 1 for fastutil's hash containers. The fastutil of every legacy Minecraft version up to 1.17 took {@code 0 < f <= 1}; the host's 8.5 takes
 * {@code f < 1} only and throws, which in a class initializer takes the whole class with it. The load factor is the last argument of every such constructor, so
 * it is on top of the stack at the call: {@code Math.min(f, largest float below 1)} fills the table exactly as 1 did (fastutil keeps one slot free either way).
 */
final class FastutilLoadFactor {
    private static final float LARGEST = Math.nextDown(1.0f);

    private FastutilLoadFactor() {}

    /** @return the number of constructor calls (also a subclass's super call) whose load factor is bounded */
    static int apply(ClassNode node) {
        int changed = 0;
        for (MethodNode m : node.methods) {
            for (AbstractInsnNode in : m.instructions.toArray()) {
                if (!(in instanceof MethodInsnNode call) || call.getOpcode() != Opcodes.INVOKESPECIAL || !call.name.equals("<init>")
                        || !call.owner.startsWith("it/unimi/dsi/fastutil/") || !call.owner.contains("Open")) continue;
                Type[] args = Type.getArgumentTypes(call.desc);
                if (args.length == 0 || args[args.length - 1].getSort() != Type.FLOAT) continue;
                InsnList bound = new InsnList();
                bound.add(new LdcInsnNode(LARGEST));
                bound.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "java/lang/Math", "min", "(FF)F", false));
                m.instructions.insertBefore(call, bound);
                m.maxStack++;
                changed++;
            }
        }
        return changed;
    }
}
