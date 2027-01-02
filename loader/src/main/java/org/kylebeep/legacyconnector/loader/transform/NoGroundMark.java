package org.kylebeep.legacyconnector.loader.transform;

import java.util.HashSet;
import java.util.Set;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.IntInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.AnalyzerException;
import org.objectweb.asm.tree.analysis.Frame;
import org.objectweb.asm.tree.analysis.SourceInterpreter;
import org.objectweb.asm.tree.analysis.SourceValue;

/**
 * "No ground in this column" written as {@code -1} into an array of heights: below the old world's floor, so arithmetic with it never raised anything. In a world
 * that goes below 0 it is a height above the ground there, and a support hill computed from such a map stands as walls around a building. The mark becomes a
 * height below every world's floor, which is the same in a world that starts at 0.
 *
 * <p>Taken for a mark only where the same method also stores a height it was told (a position's or the world's) into the same array, and no comparison in the
 * class asks an array element for {@code -1}.</p>
 */
final class NoGroundMark {
    static final int BELOW_EVERY_FLOOR = -2048;

    private static final Set<String> HEIGHT_CALLS = Set.of(
            "func_177956_o", "getY", "m_123342_", // a position's height
            "func_72976_f", "getHeightValue", "func_72874_g", "func_72825_h"); // the 1.7.10 world's
    private static final Type INTS = Type.getType("[I"), ROWS = Type.getType("[[I");

    private NoGroundMark() {}

    /** Number of marks moved in the class. */
    static int apply(ClassNode node) {
        int n = 0;
        java.util.List<AbstractInsnNode> marks = new java.util.ArrayList<>();
        for (MethodNode m : node.methods) {
            if (m.instructions == null || m.instructions.size() == 0 || !storesAndMarks(m) && !comparesElements(m)) continue;
            Frame<SourceValue>[] frames;
            try {
                frames = new Analyzer<>(new SourceInterpreter()).analyze(node.name, m);
            } catch (AnalyzerException e) {
                continue;
            }
            Set<Object> told = new HashSet<>();
            java.util.Map<AbstractInsnNode, Object> written = new java.util.LinkedHashMap<>();
            for (int i = 0; i < m.instructions.size(); i++) {
                AbstractInsnNode insn = m.instructions.get(i);
                Frame<SourceValue> f = frames[i];
                if (f == null) continue;
                int op = insn.getOpcode();
                if (op >= Opcodes.IF_ICMPEQ && op <= Opcodes.IF_ICMPNE && asksForMark(f.getStack(f.getStackSize() - 2), f.getStack(f.getStackSize() - 1))) return 0;
                if (op != Opcodes.IASTORE) continue;
                Object array = array(m, frames, f.getStack(f.getStackSize() - 3));
                if (array == null) continue;
                SourceValue value = f.getStack(f.getStackSize() - 1);
                if (value.insns.size() == 1 && value.insns.iterator().next().getOpcode() == Opcodes.ICONST_M1) written.put(value.insns.iterator().next(), array);
                else if (told(m, frames, value, new HashSet<>())) told.add(array);
            }
            written.forEach((mark, array) -> {
                if (told.contains(array)) marks.add(mark);
            });
        }
        for (MethodNode m : node.methods) {
            if (m.instructions == null) continue;
            for (AbstractInsnNode mark : marks) {
                if (!m.instructions.contains(mark)) continue;
                m.instructions.set(mark, new IntInsnNode(Opcodes.SIPUSH, BELOW_EVERY_FLOOR));
                n++;
            }
        }
        return n;
    }

    private static boolean storesAndMarks(MethodNode m) {
        boolean stores = false, marks = false;
        for (AbstractInsnNode i = m.instructions.getFirst(); i != null; i = i.getNext()) {
            stores |= i.getOpcode() == Opcodes.IASTORE;
            marks |= i instanceof InsnNode && i.getOpcode() == Opcodes.ICONST_M1;
        }
        return stores && marks;
    }

    private static boolean comparesElements(MethodNode m) {
        boolean reads = false, marks = false;
        for (AbstractInsnNode i = m.instructions.getFirst(); i != null; i = i.getNext()) {
            reads |= i.getOpcode() == Opcodes.IALOAD;
            marks |= i.getOpcode() == Opcodes.ICONST_M1;
        }
        return reads && marks;
    }

    private static boolean asksForMark(SourceValue a, SourceValue b) {
        return only(a, Opcodes.IALOAD) && only(b, Opcodes.ICONST_M1) || only(a, Opcodes.ICONST_M1) && only(b, Opcodes.IALOAD);
    }

    private static boolean only(SourceValue value, int opcode) {
        return value.insns.size() == 1 && value.insns.iterator().next().getOpcode() == opcode;
    }

    /** Which array a stored-into reference is: a field's name or a local's slot, for a row of a two-dimensional one its array's; null otherwise. */
    private static Object array(MethodNode m, Frame<SourceValue>[] frames, SourceValue ref) {
        if (ref.insns.size() != 1) return null;
        AbstractInsnNode from = ref.insns.iterator().next();
        if (from.getOpcode() == Opcodes.AALOAD) {
            Frame<SourceValue> f = frames[m.instructions.indexOf(from)];
            return array(m, frames, f.getStack(f.getStackSize() - 2));
        }
        if (from instanceof FieldInsnNode field) {
            Type type = Type.getType(field.desc);
            return type.equals(INTS) || type.equals(ROWS) ? field.name : null;
        }
        return from instanceof VarInsnNode var && var.getOpcode() == Opcodes.ALOAD ? var.var : null;
    }

    /** Whether a value comes from a height the method was told, through arithmetic, {@code Math.min/max} and locals. */
    private static boolean told(MethodNode m, Frame<SourceValue>[] frames, SourceValue value, Set<AbstractInsnNode> seen) {
        for (AbstractInsnNode from : value.insns) {
            if (!seen.add(from)) continue;
            Frame<SourceValue> f = frames[m.instructions.indexOf(from)];
            int op = from.getOpcode();
            if (from instanceof MethodInsnNode call) {
                if (HEIGHT_CALLS.contains(call.name) && call.desc.endsWith(")I")) return true;
                if (call.owner.equals("java/lang/Math") || call.owner.endsWith("/MathHelper") || call.owner.endsWith("/Mth")) {
                    int args = Type.getArgumentTypes(call.desc).length;
                    for (int a = 1; a <= args; a++) if (told(m, frames, f.getStack(f.getStackSize() - a), seen)) return true;
                }
            } else if (op == Opcodes.IADD || op == Opcodes.ISUB) {
                if (told(m, frames, f.getStack(f.getStackSize() - 1), seen) || told(m, frames, f.getStack(f.getStackSize() - 2), seen)) return true;
            } else if (op == Opcodes.ILOAD) {
                if (told(m, frames, f.getLocal(((VarInsnNode) from).var), seen)) return true;
            } else if (op == Opcodes.ISTORE) {
                if (told(m, frames, f.getStack(f.getStackSize() - 1), seen)) return true;
            }
        }
        return false;
    }
}
