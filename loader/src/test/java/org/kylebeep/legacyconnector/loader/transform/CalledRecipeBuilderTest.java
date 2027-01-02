package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** A library's recipe builder that another jar calls at run time (BetterEnd registering its recipes through BCLib) is kept, with its super classes. */
class CalledRecipeBuilderTest implements Opcodes {
    private static ClassNode type(String name, String superName) {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = name;
        n.superName = superName;
        return n;
    }

    @Test
    void aBuilderAnotherJarCallsIsKept() {
        ClassNode root = type("lib/recipes/AbstractBaseRecipeBuilder", "java/lang/Object");
        root.interfaces.add("lib/recipes/DatapackRecipeBuilder");
        ClassNode base = type("lib/recipes/AbstractInputRecipeBuilder", root.name);
        ClassNode builder = type("lib/recipes/AlloyingRecipe$Builder", base.name);
        ClassNode mod = type("mod/Recipes", "java/lang/Object");
        MethodNode register = new MethodNode(ACC_STATIC, "register", "()V", null, null);
        register.instructions.add(new MethodInsnNode(INVOKESTATIC, builder.name, "create", "()V", false));
        register.instructions.add(new InsnNode(RETURN));
        mod.methods.add(register);

        List<String> library = Datagen1201.facts(List.of(root, base, builder)), caller = Datagen1201.facts(List.of(mod));
        assertEquals(List.of("U " + builder.name), caller);
        assertTrue(RuntimeProviders1201.closure(List.of(library, caller)).containsAll(Set.of(builder.name, base.name, root.name)));
        assertTrue(RuntimeProviders1201.closure(List.of(library)).isEmpty());
        assertFalse(RuntimeProviders1201.closure(List.of(caller)).contains(builder.name));
    }
}
