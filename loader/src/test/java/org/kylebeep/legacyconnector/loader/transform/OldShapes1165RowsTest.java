package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.kylebeep.legacyconnector.loader.transform.Screens1165RowsTest.call;
import static org.kylebeep.legacyconnector.loader.transform.Screens1165RowsTest.migrate;
import static org.kylebeep.legacyconnector.loader.transform.Screens1165RowsTest.modClass;
import static org.kylebeep.legacyconnector.loader.transform.Screens1165RowsTest.names;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/** Calls of 1.16.5 mods whose old meaning a helper keeps: boxes as given. */
class OldShapes1165RowsTest {
    private static final String LAYER = "org/kylebeep/legacyconnector/", BOX = "net/minecraft/world/level/levelgen/structure/BoundingBox";

    private static List<String> moved(int opcode, String owner, String name, String desc, String receiver) {
        ClassNode node = modClass("mod/Any", "java/lang/Object");
        MethodNode m = call(opcode, owner, name, desc, receiver);
        node.methods.add(m);
        migrate(node);
        return names(m);
    }

    @Test
    void boxesStayAsTheModGivesThem() {
        String misc = LAYER + "v1_16_5/migrate/Misc1165.";
        assertEquals(List.of(misc + "boxAsGiven"), moved(Opcodes.INVOKESPECIAL, BOX, "<init>", "(IIIIII)V", null));
        assertEquals(List.of(misc + "moved"), moved(Opcodes.INVOKEVIRTUAL, BOX, "moved", "(III)L" + BOX + ";", BOX));
        assertEquals(List.of(misc + "orientBox"), moved(Opcodes.INVOKESTATIC, BOX, "orientBox", "(IIIIIIIIILnet/minecraft/core/Direction;)L" + BOX + ";", null));
    }
}
