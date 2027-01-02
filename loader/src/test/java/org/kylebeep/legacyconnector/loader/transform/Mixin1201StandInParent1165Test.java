package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * A 1.16.5 mixin of a block entity renderer extends {@code TileEntityRenderer} to compile; the layer's class for it is no parent of 1.21.1's renderers,
 * and a mixin which only hands it the constructor argument extends Object instead of being refused (entity texture mods' chest, sign and skull mixins).
 */
class Mixin1201StandInParent1165Test implements Opcodes {
    private static final String PARENT = "org/kylebeep/legacyconnector/v1_16_5/migrate/BlockEntityRenderer1165";
    private static final String DISPATCHER = "Lnet/minecraft/client/renderer/blockentity/BlockEntityRenderDispatcher;";

    @Test
    void aMixinExtendingTheLayersRendererClassExtendsObject() {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC | ACC_ABSTRACT;
        n.name = "m/ChestMixin";
        n.superName = PARENT;
        AnnotationNode mixin = new AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;");
        mixin.values = new ArrayList<>(List.of("value",
                new ArrayList<Object>(List.of(Type.getObjectType("net/minecraft/client/renderer/blockentity/ChestRenderer")))));
        n.invisibleAnnotations = new ArrayList<>(List.of(mixin));
        MethodNode init = new MethodNode(ACC_PUBLIC, "<init>", "(" + DISPATCHER + ")V", null, null);
        init.instructions.add(new VarInsnNode(ALOAD, 0));
        init.instructions.add(new VarInsnNode(ALOAD, 1));
        init.instructions.add(new MethodInsnNode(INVOKESPECIAL, PARENT, "<init>", "(" + DISPATCHER + ")V"));
        init.instructions.add(new InsnNode(RETURN));
        init.maxLocals = 2;
        init.maxStack = 2;
        n.methods.add(init);

        Mixin1201.Stats st = new Mixin1201.Stats();
        Mixin1201.apply(n, Map.of(), new Mc1201Hierarchy(), Mc1201Tables.get(), st);

        assertFalse(st.droppedClasses.contains(n.name), st.dropped.toString());
        assertEquals("java/lang/Object", n.superName);
    }
}
