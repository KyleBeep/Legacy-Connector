package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.objectweb.asm.Opcodes.ACC_PUBLIC;
import static org.objectweb.asm.Opcodes.V17;

import java.util.ArrayList;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** Two methods 1.21.1 asks for that an old mod's class or lambda did not have: a tooltip flag's {@code isCreative}, a sprite holder's stream. */
class OpenMethods1144Test {
    private static final String HOLDER = "org/kylebeep/legacyconnector/v1_19_2/migrate/TextureAtlasHolder1192";
    private static final String FLAG = "net/minecraft/world/item/TooltipFlag";

    private static ClassNode cls(String name, String sup) {
        ClassNode c = new ClassNode();
        c.version = V17;
        c.access = ACC_PUBLIC;
        c.name = name;
        c.superName = sup;
        c.interfaces = new ArrayList<>();
        return c;
    }

    private static Mc1201Tables migrate(ClassNode node, String source) {
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(node);
        Mc1201Tables t = Mc1201Tables.loadChain(ForwardStage.chainFrom(source));
        Mc1201Migration.apply(node, h, t);
        return t;
    }

    @Test
    void aTooltipFlagLambdaImplementsTheLayersInterface() {
        for (String source : new String[] {"1.13.2", "1.19.2"}) {
            ClassNode node = cls("mod/Tips", "java/lang/Object");
            Handle metafactory = new Handle(Opcodes.H_INVOKESTATIC, "java/lang/invoke/LambdaMetafactory", "metafactory",
                    "(Ljava/lang/invoke/MethodHandles$Lookup;Ljava/lang/String;Ljava/lang/invoke/MethodType;Ljava/lang/invoke/MethodType;"
                            + "Ljava/lang/invoke/MethodHandle;Ljava/lang/invoke/MethodType;)Ljava/lang/invoke/CallSite;", false);
            MethodNode m = new MethodNode(Opcodes.ACC_STATIC, "flag", "()L" + FLAG + ";", null, null);
            m.instructions.add(new InvokeDynamicInsnNode("isAdvanced", "()L" + FLAG + ";", metafactory,
                    Type.getMethodType("()Z"), new Handle(Opcodes.H_INVOKESTATIC, "mod/Tips", "no", "()Z", false), Type.getMethodType("()Z")));
            m.instructions.add(new InsnNode(Opcodes.ARETURN));
            m.maxStack = 1;
            node.methods.add(m);
            migrate(node, source);
            InvokeDynamicInsnNode indy = (InvokeDynamicInsnNode) m.instructions.getFirst();
            assertEquals("()Lorg/kylebeep/legacyconnector/v1_19_2/migrate/TooltipFlag1192;", indy.desc, source);
        }
    }

    @Test
    void aSpriteHolderThatListsAnIterableAnswersTheStream() {
        ClassNode node = cls("mod/Sprites", HOLDER);
        MethodNode old = new MethodNode(ACC_PUBLIC, "getResourcesToLoad", "()Ljava/lang/Iterable;", null, null);
        old.instructions.add(new InsnNode(Opcodes.ACONST_NULL));
        old.instructions.add(new InsnNode(Opcodes.ARETURN));
        old.maxStack = 1;
        node.methods.add(old);
        migrate(node, "1.14.4");
        assertTrue(node.methods.stream().anyMatch(m -> m.name.equals("getResourcesToLoad") && m.desc.equals("()Ljava/util/stream/Stream;")));
    }
}
