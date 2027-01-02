package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.objectweb.asm.Opcodes.ACC_ABSTRACT;
import static org.objectweb.asm.Opcodes.ACC_PUBLIC;
import static org.objectweb.asm.Opcodes.V17;

import java.util.ArrayList;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.tree.ClassNode;

/** {@code Model.renderToBuffer} is abstract in 1.21.1 and did not exist in 1.14: a mod's plain model gets one, a class whose parent draws keeps that. */
class ModelDefaults1144Test {
    private static final String RENDER = "(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;III)V";

    private static long drawMethods(String source, String sup, int access) {
        ClassNode c = new ClassNode();
        c.version = V17;
        c.access = access;
        c.name = "test/TheModel";
        c.superName = sup;
        c.interfaces = new ArrayList<>();
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(c);
        Mc1201Migration.addDefaults(c, h, Mc1201Tables.forSource(source), new Mc1201Migration.Counts());
        return c.methods.stream().filter(m -> m.name.equals("renderToBuffer") && m.desc.equals(RENDER)).count();
    }

    @Test
    void aPlainModelAndAnEntityModelGetOne() {
        for (String source : new String[] {"1.13.2", "1.14.4"}) {
            assertEquals(1, drawMethods(source, "net/minecraft/client/model/Model", ACC_PUBLIC), source);
            assertEquals(1, drawMethods(source, "net/minecraft/client/model/EntityModel", ACC_PUBLIC), source);
        }
    }

    @Test
    void aParentThatDrawsIsKept() {
        assertEquals(0, drawMethods("1.14.4", "net/minecraft/client/model/HumanoidModel", ACC_PUBLIC));
        assertEquals(0, drawMethods("1.14.4", "org/kylebeep/legacyconnector/v1_14_4/migrate/BedModel1144", ACC_PUBLIC));
        assertEquals(0, drawMethods("1.14.4", "net/minecraft/client/model/Model", ACC_PUBLIC | ACC_ABSTRACT));
    }
}
