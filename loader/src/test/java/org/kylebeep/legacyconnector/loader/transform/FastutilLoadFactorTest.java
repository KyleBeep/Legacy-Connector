package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

class FastutilLoadFactorTest implements Opcodes {
    private static final String MAP = "it/unimi/dsi/fastutil/objects/Reference2FloatOpenHashMap";

    @Test
    void aLoadFactorOfOneNoLongerThrows() throws Exception {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = "mod/Tables";
        n.superName = "java/lang/Object";
        MethodNode make = new MethodNode(ACC_PUBLIC | ACC_STATIC, "make", "()Ljava/lang/Object;", null, null);
        make.visitTypeInsn(NEW, MAP);
        make.visitInsn(DUP);
        make.visitIntInsn(BIPUSH, 8);
        make.visitInsn(FCONST_1);
        make.visitMethodInsn(INVOKESPECIAL, MAP, "<init>", "(IF)V", false);
        make.visitInsn(ARETURN);
        make.maxStack = 4;
        n.methods.add(make);
        // a float[] as the last argument is the values, not a load factor
        MethodNode values = new MethodNode(ACC_PUBLIC | ACC_STATIC, "values", "([Ljava/lang/Object;[F)V", null, null);
        values.visitTypeInsn(NEW, MAP);
        values.visitInsn(DUP);
        values.visitVarInsn(ALOAD, 0);
        values.visitVarInsn(ALOAD, 1);
        values.visitMethodInsn(INVOKESPECIAL, MAP, "<init>", "([Ljava/lang/Object;[F)V", false);
        values.visitInsn(RETURN);
        values.maxStack = 4;
        values.maxLocals = 2;
        n.methods.add(values);

        assertEquals(1, FastutilLoadFactor.apply(n));
        ClassWriter w = new ClassWriter(0);
        n.accept(w);
        byte[] bytes = w.toByteArray();
        Class<?> made = new ClassLoader(getClass().getClassLoader()) {
            Class<?> define() {
                return defineClass("mod.Tables", bytes, 0, bytes.length);
            }
        }.define();
        made.getMethod("make").invoke(null);
    }
}
