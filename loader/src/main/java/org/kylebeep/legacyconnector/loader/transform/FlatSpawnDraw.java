package org.kylebeep.legacyconnector.loader.transform;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.IntInsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * A spawner's random height, copied from the game: {@code y = rand.nextInt(chunk.getTopFilledSegment() + 16 - 1)} (plus 1 in many mods). The old
 * flat world had its ground at y 3, so one draw in fifteen stood on it; on a modern flat world the ground is at -61 and no draw reached it. After the
 * draw the height goes through {@code lift}, which adds the world's bottom on a flat world and leaves every other world alone.
 */
final class FlatSpawnDraw {
    private FlatSpawnDraw() {}

    /**
     * The number of draws changed. With {@code relative} the chunk's answer goes through {@code segment} first: the in-place chunk answers a y below
     * zero on a flat world, and the draw's bound would be negative.
     */
    static int apply(ClassNode node, String helper, boolean relative) {
        int n = 0;
        for (MethodNode m : node.methods) {
            if (m.instructions == null) continue;
            for (AbstractInsnNode in : m.instructions.toArray()) {
                if (!(in instanceof MethodInsnNode call) || !call.desc.equals("()I") || !isTopSegment(call.name)) continue;
                if (!(previous(call) instanceof VarInsnNode chunk) || chunk.getOpcode() != Opcodes.ALOAD) continue;
                MethodInsnNode draw = drawAfter(call);
                if (draw == null) continue;
                m.instructions.insert(draw, ask(chunk.var, helper, "lift"));
                if (relative) m.instructions.insert(call, ask(chunk.var, helper, "segment"));
                m.maxStack += 1;
                n++;
            }
        }
        return n;
    }

    private static InsnList ask(int chunk, String helper, String name) {
        InsnList list = new InsnList();
        list.add(new VarInsnNode(Opcodes.ALOAD, chunk));
        list.add(new MethodInsnNode(Opcodes.INVOKESTATIC, helper, name, "(ILjava/lang/Object;)I", false));
        return list;
    }

    private static boolean isTopSegment(String name) {
        return name.equals("getTopFilledSegment") || name.equals("getHighestSectionPosition") || name.equals("func_76625_h");
    }

    private static AbstractInsnNode previous(AbstractInsnNode in) {
        AbstractInsnNode p = in.getPrevious();
        while (p != null && p.getOpcode() < 0) p = p.getPrevious();
        return p;
    }

    /** The {@code nextInt(int)} the top segment plus a constant flows into (the other branch of {@code chunk == null ?} joins before it). */
    private static MethodInsnNode drawAfter(AbstractInsnNode call) {
        AbstractInsnNode in = call.getNext();
        for (int steps = 0; in != null && steps < 12; in = in.getNext()) {
            int op = in.getOpcode();
            if (op < 0) continue;
            steps++;
            if (in instanceof MethodInsnNode c) {
                if (c.name.equals("nextInt") && c.desc.equals("(I)I")) return c;
                if (c.owner.equals("java/lang/Math") && c.desc.equals("(II)I")) continue;
                return null;
            }
            if (op == Opcodes.GOTO) {
                in = ((JumpInsnNode) in).label;
                continue;
            }
            boolean constant = op >= Opcodes.ICONST_M1 && op <= Opcodes.ICONST_5 || in instanceof IntInsnNode && op != Opcodes.NEWARRAY;
            if (!constant && op != Opcodes.IADD && op != Opcodes.ISUB) return null;
        }
        return null;
    }
}
