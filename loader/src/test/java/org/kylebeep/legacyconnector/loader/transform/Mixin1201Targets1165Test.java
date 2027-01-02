package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;

/** Targets that 1.16.5 and 1.20.1 mods' mixins lost (the dead-override survey): the entity hitbox draw and the crosshair reach. */
class Mixin1201Targets1165Test implements Opcodes {
    private static final String CI = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;";
    private static final String CIR = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;";

    private static void kept(String target, String selector, String handlerDesc, boolean isStatic) {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = "m/Mixin";
        n.superName = "java/lang/Object";
        AnnotationNode mixin = new AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;");
        mixin.values = new ArrayList<>(List.of("value", new ArrayList<Object>(List.of(Type.getObjectType(target)))));
        n.invisibleAnnotations = new ArrayList<>(List.of(mixin));
        MethodNode h = new MethodNode(ACC_PRIVATE | (isStatic ? ACC_STATIC : 0), "hook", handlerDesc, null, null);
        h.instructions.add(new InsnNode(RETURN));
        h.maxLocals = 8;
        h.maxStack = 2;
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", "HEAD"));
        AnnotationNode inject = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/Inject;");
        inject.values = new ArrayList<>(List.of("method", new ArrayList<Object>(List.of(selector)), "at", new ArrayList<Object>(List.of(at))));
        h.invisibleAnnotations = new ArrayList<>(List.of(inject));
        n.methods.add(h);

        Mixin1201.Stats st = new Mixin1201.Stats();
        Mixin1201.apply(n, Map.of(), new Mc1201Hierarchy(), Mc1201Tables.get(), st);
        assertEquals(0, st.repair.dropped + st.repair.atDropped, st.repair.notes.toString());
    }

    @Test
    void aHookOfAnArrowsEffectsFromItsItemStays() {
        String stack = "Lnet/minecraft/world/item/ItemStack;";
        kept("net/minecraft/world/entity/projectile/Arrow", "setEffectsFromItem(" + stack + ")V", "(" + stack + CI + ")V", false);
    }

    @Test
    void aHookOfTheHitboxDrawStays() {
        String args = "Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;Lnet/minecraft/world/entity/Entity;F";
        kept("net/minecraft/client/renderer/entity/EntityRenderDispatcher", "renderHitbox(" + args + ")V", "(" + args + CI + ")V", true);
    }
}
