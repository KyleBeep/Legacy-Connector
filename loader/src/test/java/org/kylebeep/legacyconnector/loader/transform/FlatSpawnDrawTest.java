package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.BasicVerifier;

/** {@link FlatSpawnDraw}: the height a spawner draws under the chunk's top segment. */
class FlatSpawnDrawTest implements Opcodes {
    private static final String CHUNK = "test/Chunk";

    /** {@code int y(Chunk c, Random r) { return r.nextInt(c == null ? 256 : c.<top>() + 16 - 1) + 1; }} */
    private static ClassNode spawner(String top) {
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_FRAMES);
        cw.visit(V1_8, ACC_PUBLIC, "test/Spawner", null, "java/lang/Object", null);
        MethodVisitor mv = cw.visitMethod(ACC_PUBLIC | ACC_STATIC, "y", "(L" + CHUNK + ";Ljava/util/Random;)I", null, null);
        mv.visitCode();
        Label there = new Label(), draw = new Label();
        mv.visitVarInsn(ALOAD, 1);
        mv.visitVarInsn(ALOAD, 0);
        mv.visitJumpInsn(IFNONNULL, there);
        mv.visitIntInsn(SIPUSH, 256);
        mv.visitJumpInsn(GOTO, draw);
        mv.visitLabel(there);
        mv.visitVarInsn(ALOAD, 0);
        mv.visitMethodInsn(INVOKEVIRTUAL, CHUNK, top, "()I", false);
        mv.visitIntInsn(BIPUSH, 16);
        mv.visitInsn(IADD);
        mv.visitInsn(ICONST_1);
        mv.visitInsn(ISUB);
        mv.visitLabel(draw);
        mv.visitMethodInsn(INVOKEVIRTUAL, "java/util/Random", "nextInt", "(I)I", false);
        mv.visitInsn(ICONST_1);
        mv.visitInsn(IADD);
        mv.visitInsn(IRETURN);
        mv.visitMaxs(0, 0);
        mv.visitEnd();
        cw.visitEnd();
        ClassNode node = new ClassNode();
        new ClassReader(cw.toByteArray()).accept(node, 0);
        return node;
    }

    private static List<String> calls(MethodNode m) {
        List<String> calls = new ArrayList<>();
        for (AbstractInsnNode in : m.instructions) if (in instanceof MethodInsnNode c) calls.add(c.name);
        return calls;
    }

    @Test
    void theDrawnHeightIsHandedOnWithTheChunk() throws Exception {
        ClassNode node = spawner("getTopFilledSegment");
        assertEquals(1, FlatSpawnDraw.apply(node, "test/Helper", false));
        MethodNode m = node.methods.get(0);
        assertEquals(List.of("getTopFilledSegment", "nextInt", "lift"), calls(m));
        new Analyzer<>(new BasicVerifier()).analyze(node.name, m);
    }

    @Test
    void theInPlaceBoundIsCountedFromTheBottomFirst() throws Exception {
        ClassNode node = spawner("getHighestSectionPosition");
        assertEquals(1, FlatSpawnDraw.apply(node, "test/Helper", true));
        MethodNode m = node.methods.get(0);
        assertEquals(List.of("getHighestSectionPosition", "segment", "nextInt", "lift"), calls(m));
        new Analyzer<>(new BasicVerifier()).analyze(node.name, m);
    }

    @Test
    void anotherUseOfTheTopSegmentStays() {
        ClassNode node = spawner("getTopFilledSegment");
        for (AbstractInsnNode in : node.methods.get(0).instructions.toArray()) {
            if (in instanceof MethodInsnNode c && c.name.equals("nextInt")) c.name = "other";
        }
        assertEquals(0, FlatSpawnDraw.apply(node, "test/Helper", false));
    }
}
