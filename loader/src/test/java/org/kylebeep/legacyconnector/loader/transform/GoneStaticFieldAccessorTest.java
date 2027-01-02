package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/** An accessor of a field 1.21.1 removed goes, also on a class whose supers include a library interface (SlotArgument.SLOTS; ArgumentType is brigadier's). */
class GoneStaticFieldAccessorTest implements Opcodes {
    @Test
    void theAccessorIsRemoved() {
        ClassNode mixin = new ClassNode();
        mixin.name = "mod/mixin/SlotsAccessor";
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_ABSTRACT, "getSlots", "()Ljava/util/Map;", null, null);
        AnnotationNode accessor = new AnnotationNode("Lorg/spongepowered/asm/mixin/gen/Accessor;");
        accessor.values = new ArrayList<>(List.of("value", "SLOTS"));
        m.invisibleAnnotations = new ArrayList<>(List.of(accessor));
        mixin.methods.add(m);

        assertEquals(List.of("getSlots()Ljava/util/Map;"),
                Mixin1201.removeUnresolvableAccessors(mixin, List.of("net/minecraft/commands/arguments/SlotArgument"), new Mc1201Hierarchy()));
    }
}
