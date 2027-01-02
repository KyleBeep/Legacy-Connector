package org.kylebeep.legacyconnector.loader.transform;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.AnalyzerException;
import org.objectweb.asm.tree.analysis.BasicInterpreter;
import org.objectweb.asm.tree.analysis.BasicValue;
import org.objectweb.asm.tree.analysis.Frame;

/**
 * A height a method itself compares with the world's height. {@link BuildHeightRewriter} knows a y by its place in a {@code (world, x, y, z)}
 * method; code that holds its world in a field, or keeps the position in an object, has no such place, but it says which value is a y by testing it
 * against {@code world.getHeight()}: ComputerCraft's turtle is {@code canPlaceInBlock(y) { return y > 0 && y < worldObj.getHeight() - 1; }} and
 * later {@code if (pos.posY < 0) return "Too low to move"; if (pos.posY > world.getHeight() - 1) ...}, so a turtle could not go below y=0 (#947).
 *
 * <p>A value is a local int, or an int read from a local ({@code this.y}, {@code pos.posY}, a getter). Once a method compares it with the height of a
 * world, its tests {@code < 0}, {@code >= 0}, {@code <= 0}, {@code > 0}, {@code < 1} and {@code >= 1} count from that world's bottom.</p>
 *
 * <p>Left alone: a method that takes an array or a {@code ChunkPrimer} (storage of 0..255), a value that is an array index, shifted, masked or narrowed,
 * and a local that is also given -1 (a "nothing found" value, which must stay below every height).</p>
 */
final class HeightTested {
    private HeightTested() {}

    /** The last instruction of a value's load, and what it loads: equal text means the same value. */
    private record Load(AbstractInsnNode first, AbstractInsnNode last, int root, String key) {}

    /** The world a value was compared with the height of: the instructions that load it. */
    private record World(List<AbstractInsnNode> load, int root) {}

    static int apply(ClassNode node, Predicate<String> isWorld, Set<String> heights, String helper, String helperArg) {
        int n = 0;
        for (MethodNode m : node.methods) {
            if (m.instructions != null && m.instructions.size() > 0) n += apply(node.name, m, isWorld, heights, helper, helperArg);
        }
        return n;
    }

    private static int apply(String owner, MethodNode m, Predicate<String> isWorld, Set<String> heights, String helper, String helperArg) {
        if (!asksHeight(m, isWorld, heights)) return 0;
        for (Type t : Type.getArgumentTypes(m.desc)) {
            if (t.getSort() == Type.ARRAY || t.getSort() == Type.OBJECT && t.getInternalName().endsWith("/ChunkPrimer")) return 0;
        }
        Map<String, World> tested = new HashMap<>();
        Set<String> stored = new HashSet<>();
        for (AbstractInsnNode in = m.instructions.getFirst(); in != null; in = in.getNext()) {
            Load value = intLoad(in);
            if (value == null) continue;
            AbstractInsnNode after = next(value.last());
            if (after != null) {
                int op = after.getOpcode(), then = next(after) == null ? -1 : next(after).getOpcode();
                if (op == Opcodes.I2B || op == Opcodes.IALOAD || op == Opcodes.AALOAD || op == Opcodes.BALOAD
                        || then == Opcodes.ISHL || then == Opcodes.ISHR || then == Opcodes.IUSHR || then == Opcodes.IAND) {
                    stored.add(value.key());
                }
            }
            World world = comparedWithHeight(value, isWorld, heights);
            if (world != null) tested.putIfAbsent(value.key(), world);
        }
        tested.keySet().removeAll(stored);
        for (AbstractInsnNode in = m.instructions.getFirst(); in != null; in = in.getNext()) {
            if (in.getOpcode() == Opcodes.ISTORE && in.getPrevious() != null && in.getPrevious().getOpcode() == Opcodes.ICONST_M1) {
                tested.remove("I" + ((VarInsnNode) in).var);
            }
        }
        if (tested.isEmpty()) return 0;
        Frame<BasicValue>[] frames;
        try {
            frames = new Analyzer<>(new BasicInterpreter()).analyze(owner, m);
        } catch (AnalyzerException e) {
            return 0;
        }
        // decide everything before the first insert: the frames are by instruction index
        record Edit(AbstractInsnNode after, AbstractInsnNode jump, World world, boolean one) {}
        List<Edit> edits = new ArrayList<>();
        for (AbstractInsnNode in = m.instructions.getFirst(); in != null; in = in.getNext()) {
            Load value = intLoad(in);
            if (value == null) continue;
            World world = tested.get(value.key());
            AbstractInsnNode test = next(value.last());
            if (world == null || test == null) continue;
            int op = test.getOpcode();
            boolean zero = op == Opcodes.IFLT || op == Opcodes.IFGE || op == Opcodes.IFLE || op == Opcodes.IFGT;
            AbstractInsnNode jump = zero ? test : next(test);
            boolean one = op == Opcodes.ICONST_1 && jump != null && (jump.getOpcode() == Opcodes.IF_ICMPLT || jump.getOpcode() == Opcodes.IF_ICMPGE);
            if (!zero && !one) continue;
            Frame<BasicValue> frame = frames[m.instructions.indexOf(in)];
            if (frame == null || !loadable(m, world.root(), frame)) continue;
            edits.add(new Edit(zero ? value.last() : test, jump, world, one));
        }
        for (Edit e : edits) {
            InsnList bottom = new InsnList();
            for (AbstractInsnNode part : e.world().load()) bottom.add(part.clone(Map.of()));
            bottom.add(new MethodInsnNode(Opcodes.INVOKESTATIC, helper, "bottom", helperArg, false));
            if (e.one()) bottom.add(new InsnNode(Opcodes.IADD)); // bottom + 1
            m.instructions.insert(e.after(), bottom);
            if (!e.one()) ((JumpInsnNode) e.jump()).setOpcode(e.jump().getOpcode() - Opcodes.IFLT + Opcodes.IF_ICMPLT);
        }
        if (!edits.isEmpty()) m.maxStack += 2;
        return edits.size();
    }

    private static boolean asksHeight(MethodNode m, Predicate<String> isWorld, Set<String> heights) {
        for (AbstractInsnNode in = m.instructions.getFirst(); in != null; in = in.getNext()) {
            if (isHeight(in, isWorld, heights)) return true;
        }
        return false;
    }

    private static boolean isHeight(AbstractInsnNode in, Predicate<String> isWorld, Set<String> heights) {
        return in instanceof MethodInsnNode c && c.getOpcode() != Opcodes.INVOKESTATIC && c.desc.equals("()I") && heights.contains(c.name)
                && isWorld.test(c.owner);
    }

    /** Whether the world's load can run here: its local is the object or a parameter never set again, or a local set once and set by now. */
    private static boolean loadable(MethodNode m, int slot, Frame<BasicValue> here) {
        int params = (Type.getArgumentsAndReturnSizes(m.desc) >> 2) - ((m.access & Opcodes.ACC_STATIC) != 0 ? 1 : 0);
        int stores = 0;
        for (AbstractInsnNode in = m.instructions.getFirst(); in != null; in = in.getNext()) {
            if (in.getOpcode() == Opcodes.ASTORE && ((VarInsnNode) in).var == slot) stores++;
            else if (in.getOpcode() >= Opcodes.ISTORE && in.getOpcode() < Opcodes.ASTORE && ((VarInsnNode) in).var == slot) return false;
        }
        if (stores != (slot < params ? 0 : 1)) return false;
        return slot < here.getLocals() && here.getLocal(slot).isReference();
    }

    /** {@code value; world; world.getHeight() [+- 1]; if_icmp*}: the world, or null. */
    private static World comparedWithHeight(Load value, Predicate<String> isWorld, Set<String> heights) {
        AbstractInsnNode in = next(value.last());
        if (in == null || in.getOpcode() != Opcodes.ALOAD) return null;
        int root = ((VarInsnNode) in).var;
        List<AbstractInsnNode> load = new ArrayList<>();
        load.add(in);
        for (in = next(in); in != null && !isHeight(in, isWorld, heights); in = next(in)) {
            if (!readsObject(in)) return null;
            load.add(in);
        }
        if (in == null) return null;
        in = next(in);
        if (in != null && in.getOpcode() == Opcodes.ICONST_1 && next(in) != null
                && (next(in).getOpcode() == Opcodes.ISUB || next(in).getOpcode() == Opcodes.IADD)) {
            in = next(next(in));
        }
        if (in == null) return null;
        int op = in.getOpcode();
        return op == Opcodes.IF_ICMPLT || op == Opcodes.IF_ICMPGE || op == Opcodes.IF_ICMPGT || op == Opcodes.IF_ICMPLE ? new World(load, root) : null;
    }

    /** The load of an int from a local: the local itself, or a field or getter reached from one. Null for anything else. */
    private static Load intLoad(AbstractInsnNode first) {
        if (first.getOpcode() == Opcodes.ILOAD) {
            int v = ((VarInsnNode) first).var;
            return new Load(first, first, v, "I" + v);
        }
        if (first.getOpcode() != Opcodes.ALOAD) return null;
        int root = ((VarInsnNode) first).var;
        StringBuilder key = new StringBuilder("A").append(root);
        for (AbstractInsnNode in = next(first); in != null; in = next(in)) {
            if (in instanceof FieldInsnNode f && f.getOpcode() == Opcodes.GETFIELD) {
                key.append('.').append(f.name);
                if (f.desc.equals("I")) return new Load(first, in, root, key.toString());
            } else if (in instanceof MethodInsnNode c && isGetter(c)) {
                key.append('.').append(c.name);
                if (c.desc.endsWith(")I")) return new Load(first, in, root, key.toString());
            }
            if (!readsObject(in)) return null;
        }
        return null;
    }

    /** {@code thing.getSomething()}, or the accessor the linker put in place of a field. */
    private static boolean isGetter(MethodInsnNode c) {
        if (c.getOpcode() == Opcodes.INVOKESTATIC) return c.name.startsWith("mcc$get$") && Type.getArgumentTypes(c.desc).length == 1;
        return c.desc.startsWith("()") && (c.name.startsWith("get") || c.name.startsWith("func_"));
    }

    private static boolean readsObject(AbstractInsnNode in) {
        if (in instanceof TypeInsnNode t) return t.getOpcode() == Opcodes.CHECKCAST;
        if (in instanceof FieldInsnNode f) return f.getOpcode() == Opcodes.GETFIELD && f.desc.startsWith("L");
        if (in instanceof MethodInsnNode c && isGetter(c)) {
            Type r = Type.getReturnType(c.desc);
            return r.getSort() == Type.OBJECT;
        }
        return false;
    }

    /** The next real instruction (labels, frames and line numbers left out). */
    private static AbstractInsnNode next(AbstractInsnNode in) {
        AbstractInsnNode n = in.getNext();
        while (n != null && n.getOpcode() < 0) n = n.getNext();
        return n;
    }
}
