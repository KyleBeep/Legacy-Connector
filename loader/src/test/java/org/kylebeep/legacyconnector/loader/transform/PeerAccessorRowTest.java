package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.shim.ClassInfo;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** A row on a library class applies when the installed library knows the class but no longer declares the method (Fabric API's mixin accessors). */
class PeerAccessorRowTest implements Opcodes {
    private static final String ACCESSOR = "net/fabricmc/fabric/mixin/object/builder/AbstractBlockSettingsAccessor";

    @Test
    void theRowIsTakenFromTheLibraryClass() {
        MethodNode m = new MethodNode(ACC_STATIC, "use", "()V", null, null);
        MethodInsnNode call = new MethodInsnNode(INVOKEINTERFACE, ACCESSOR, "setOffsetter", "(Ljava/util/Optional;)V", true);
        m.instructions.add(call);
        Mc1201Hierarchy h = new Mc1201Hierarchy().peers(Map.of(ACCESSOR,
                new ClassInfo(ACCESSOR, "java/lang/Object", List.of(), ACC_PUBLIC | ACC_INTERFACE | ACC_ABSTRACT)));

        assertTrue(Mc1201Migration.redirect(m, call, h, Mc1201Tables.forSource("fabric-1.20.1")));
        MethodInsnNode now = (MethodInsnNode) m.instructions.getLast();
        assertEquals(INVOKESTATIC, now.getOpcode());
        assertEquals("org/kylebeep/legacyconnector/fabric/v1_20_1/FabricObjects", now.owner);
    }
}
