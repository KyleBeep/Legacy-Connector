package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.tree.ClassNode;

/** An accessor interface that left its mixin config cannot be loaded, so no class may still implement it. */
class OutOfConfigInterfaceTest {
    @Test
    void anImplementerNoLongerNamesTheInterface() {
        ClassNode mixin = new ClassNode();
        mixin.name = "mod/mixin/IngredientMixin";
        mixin.interfaces.add("mod/mixin/StacksAccessor");
        mixin.interfaces.add("mod/Duck");

        Mixin1201.retypeToObject(List.of(mixin), Set.of("mod/mixin/StacksAccessor"));

        assertEquals(List.of("mod/Duck"), mixin.interfaces);
    }
}
