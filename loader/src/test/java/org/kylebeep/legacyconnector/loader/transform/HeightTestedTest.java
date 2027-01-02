package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;

/** {@link HeightTested}: compiled shapes of a y the method compares with its world's height, run against a world that starts at -64 (#947). */
class HeightTestedTest implements Opcodes {
    public static class World {
        public int getHeight() {
            return 320;
        }
    }

    public static final class Helper {
        public static int bottom(Object world) {
            return -64;
        }
    }

    public static class Pos {
        public int posY;
    }

    public static class Turtle {
        public World worldObj = new World();

        public boolean isBlockInWorld(int y) {
            return y >= 0 && y < worldObj.getHeight();
        }

        public boolean canPlaceInBlock(int y) {
            return y > 0 && y < worldObj.getHeight() - 1;
        }

        public boolean canEnter(World world, Pos pos) {
            if (pos.posY < 0) return false;
            if (pos.posY > world.getHeight() - 1) return false;
            return true;
        }

        public boolean dig(int dir) {
            World world = worldObj;
            int y = dir - 1;
            if (y < 0 || y >= world.getHeight()) return false;
            return true;
        }

        /** -1 means "none": the zero test keeps its meaning. */
        public boolean found(int dir) {
            int y = -1;
            if (dir > -100) y = dir;
            return y >= 0 && y < worldObj.getHeight();
        }

        /** An array of 256 layers: left alone. */
        public int layer(int[] layers, int y) {
            return y >= 0 && y < worldObj.getHeight() ? layers[y] : -1;
        }

        /** Not compared with the height: any number. */
        public boolean positive(int n) {
            return n > 0 && worldObj.getHeight() > 0;
        }
    }

    private static Class<?> rewritten(List<Integer> count) throws Exception {
        String name = Turtle.class.getName();
        byte[] bytes;
        try (var in = Turtle.class.getResourceAsStream("HeightTestedTest$Turtle.class")) {
            bytes = in.readAllBytes();
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        String world = World.class.getName().replace('.', '/');
        count.add(HeightTested.apply(node, world::equals, Set.of("getHeight"), Helper.class.getName().replace('.', '/'), "(Ljava/lang/Object;)I"));
        ClassWriter w = new ClassWriter(0);
        node.accept(w);
        byte[] out = w.toByteArray();
        return new ClassLoader(HeightTestedTest.class.getClassLoader()) {
            @Override
            protected Class<?> loadClass(String n, boolean resolve) throws ClassNotFoundException {
                return n.equals(name) ? defineClass(n, out, 0, out.length) : super.loadClass(n, resolve);
            }
        }.loadClass(name);
    }

    @Test
    void aValueComparedWithTheHeightCountsFromTheBottom() throws Exception {
        List<Integer> count = new ArrayList<>();
        Class<?> c = rewritten(count);
        Object t = c.getConstructor().newInstance();
        assertEquals(4, count.get(0));
        var in = c.getMethod("isBlockInWorld", int.class);
        assertEquals(true, in.invoke(t, -64));
        assertEquals(false, in.invoke(t, -65));
        var place = c.getMethod("canPlaceInBlock", int.class);
        assertEquals(true, place.invoke(t, 0));
        assertEquals(true, place.invoke(t, -63));
        assertEquals(false, place.invoke(t, -64));
        assertEquals(false, place.invoke(t, 319));
        Pos pos = new Pos();
        var enter = c.getMethod("canEnter", World.class, Pos.class);
        pos.posY = -64;
        assertEquals(true, enter.invoke(t, new World(), pos));
        pos.posY = -65;
        assertEquals(false, enter.invoke(t, new World(), pos));
        assertEquals(true, c.getMethod("dig", int.class).invoke(t, -20));
    }

    @Test
    void sentinelsStorageAndOtherNumbersStay() throws Exception {
        Class<?> c = rewritten(new ArrayList<>());
        Object t = c.getConstructor().newInstance();
        assertEquals(false, c.getMethod("found", int.class).invoke(t, -200));
        assertEquals(-1, c.getMethod("layer", int[].class, int.class).invoke(t, new int[256], -5));
        assertEquals(false, c.getMethod("positive", int.class).invoke(t, -5));
    }
}
