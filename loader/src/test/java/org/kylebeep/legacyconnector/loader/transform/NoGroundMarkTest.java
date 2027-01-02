package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.tree.ClassNode;

/** A map of ground heights marks a column without ground below every floor, not with -1, which is a height in a world that goes below 0 (#938). */
class NoGroundMarkTest {
    public static final class Pos {
        public int getY() {
            return -60;
        }
    }

    public static final class Heights {
        public static int[] mark(int lowest) {
            int[][] ground = new int[1][2];
            Pos pos = new Pos();
            if (lowest < 0) ground[0][0] = -1;
            ground[0][1] = Math.min(pos.getY() + lowest + 2, 10);
            return ground[0];
        }
    }

    /** No height is stored beside it: the -1 is something of the mod's own. */
    public static final class Indices {
        public static int[] clear() {
            int[] slots = new int[2];
            slots[0] = -1;
            slots[1] = 3;
            return slots;
        }
    }

    /** The class asks for the mark by its value: it stays. */
    public static final class Asked {
        public static int[] mark(boolean none) {
            int[] ground = new int[2];
            Pos pos = new Pos();
            ground[0] = -1;
            ground[1] = pos.getY();
            if (none && ground[0] == -1) ground[1] = 0;
            return ground;
        }
    }

    @Test
    void theMarkGoesBelowEveryFloor() throws Exception {
        int[] out = (int[]) run(Heights.class, 1, "mark", int.class, -1);
        assertEquals(NoGroundMark.BELOW_EVERY_FLOOR, out[0]);
        assertEquals(-59, out[1]);
    }

    @Test
    void otherMinusOnesStay() throws Exception {
        run(Indices.class, 0, "clear", null, null);
        run(Asked.class, 0, "mark", boolean.class, false);
    }

    private static Object run(Class<?> type, int expected, String name, Class<?> argument, Object value) throws Exception {
        var node = new ClassNode();
        try (var in = type.getResourceAsStream("/" + type.getName().replace('.', '/') + ".class")) {
            new ClassReader(in.readAllBytes()).accept(node, 0);
        }
        assertEquals(expected, NoGroundMark.apply(node), type.getSimpleName());
        var writer = new ClassWriter(0);
        node.accept(writer);
        byte[] bytes = writer.toByteArray();
        var changed = new ClassLoader(type.getClassLoader()) {
            Class<?> define() {
                return defineClass(type.getName(), bytes, 0, bytes.length);
            }
        }.define();
        var method = argument == null ? changed.getMethod(name) : changed.getMethod(name, argument);
        return argument == null ? method.invoke(null) : method.invoke(null, value);
    }
}
