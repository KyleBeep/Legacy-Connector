package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Every public way a 1.20.1 mod has to register into, or read, a registry that is data-driven in 1.21.1 (enchantments, painting variants, banner
 * patterns) must go through the layer: one missing form sends a mod's entries into a registry that never sees them.
 */
class DataDrivenRegistryForms1201Test {
    private static final String KEY = "Lnet/minecraft/resources/ResourceKey;", ID = "Lnet/minecraft/resources/ResourceLocation;";
    private static final String FORGE = "Llegacyconnector/v1_20_1/net/minecraftforge/registries/IForgeRegistry;";
    private static final String REGISTER = "net/neoforged/neoforge/registries/DeferredRegister", HOLDER = "net/neoforged/neoforge/registries/DeferredHolder";
    private static final String EVENT = "net/neoforged/neoforge/registries/RegisterEvent", REGISTRY = "net/minecraft/core/Registry";

    /** The instruction after the Forge API rewrites (names as after the class renames). */
    private static AbstractInsnNode forge(int opcode, String owner, String name, String desc) {
        ClassNode node = node(new MethodInsnNode(opcode, owner, name, desc, false));
        ForgeApiRewrites1201.apply(node);
        return node.methods.get(0).instructions.get(0);
    }

    private static AbstractInsnNode vanilla(AbstractInsnNode in) {
        ClassNode node = node(in);
        Mc1201Migration.apply(node, new Mc1201Hierarchy());
        for (AbstractInsnNode i : node.methods.get(0).instructions) if (i instanceof MethodInsnNode) return i;
        return node.methods.get(0).instructions.get(0);
    }

    private static ClassNode node(AbstractInsnNode in) {
        ClassNode node = new ClassNode();
        node.version = Opcodes.V17;
        node.name = "mod/Registers";
        node.superName = "java/lang/Object";
        MethodNode m = new MethodNode(Opcodes.ACC_STATIC, "go", "()V", null, null);
        m.instructions.add(in);
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        m.maxStack = 8;
        node.methods.add(m);
        return node;
    }

    private static void layer(AbstractInsnNode in, String name) {
        MethodInsnNode call = (MethodInsnNode) in;
        assertEquals(true, call.owner.startsWith("legacyconnector/") || call.owner.startsWith("org/kylebeep/legacyconnector/"), call.owner + "." + call.name);
        assertEquals(name, call.name);
    }

    @Test
    void deferredRegisterInEveryForm() {
        String made = "Ljava/lang/String;)L" + REGISTER + ";";
        layer(forge(Opcodes.INVOKESTATIC, REGISTER, "create", "(" + FORGE + made), "createDeferred");
        layer(forge(Opcodes.INVOKESTATIC, REGISTER, "create", "(" + KEY + made), "createDeferredKey");
        layer(forge(Opcodes.INVOKESTATIC, REGISTER, "create", "(" + ID + made), "createDeferredOptional");
        layer(forge(Opcodes.INVOKESTATIC, REGISTER, "createOptional", "(" + KEY + made), "createDeferredOptional");
        layer(forge(Opcodes.INVOKESTATIC, REGISTER, "createOptional", "(" + ID + made), "createDeferredOptional");
        layer(forge(Opcodes.INVOKEVIRTUAL, REGISTER, "register", "(Ljava/lang/String;Ljava/util/function/Supplier;)L" + HOLDER + ";"), "drRegister");
    }

    @Test
    void registryObjectInEveryForm() {
        String made = ")L" + HOLDER + ";";
        layer(forge(Opcodes.INVOKESTATIC, HOLDER, "create", "(" + ID + FORGE + made), "holderCreate");
        for (String name : new String[] {"create", "createOptional"}) {
            layer(forge(Opcodes.INVOKESTATIC, HOLDER, name, "(" + ID + KEY + "Ljava/lang/String;" + made), "holderCreateWithNamespace");
            layer(forge(Opcodes.INVOKESTATIC, HOLDER, name, "(" + ID + ID + "Ljava/lang/String;" + made), "holderCreateWithRegistryName");
        }
    }

    @Test
    void registerEventInEveryForm() {
        layer(forge(Opcodes.INVOKEVIRTUAL, EVENT, "register", "(" + KEY + ID + "Ljava/util/function/Supplier;)V"), "registerEventValue");
        layer(forge(Opcodes.INVOKEVIRTUAL, EVENT, "register", "(" + KEY + "Ljava/util/function/Consumer;)V"), "registerEventHelper");
        layer(forge(Opcodes.INVOKEINTERFACE, EVENT + "$RegisterHelper", "register", "(Ljava/lang/String;Ljava/lang/Object;)V"), "registerHelper");
    }

    @Test
    void registryRegisterInEveryForm() {
        for (String by : new String[] {ID, "Ljava/lang/String;", KEY}) {
            layer(vanilla(new MethodInsnNode(Opcodes.INVOKESTATIC, REGISTRY, "register",
                    "(L" + REGISTRY + ";" + by + "Ljava/lang/Object;)Ljava/lang/Object;", true)), "registerLate");
        }
        for (String by : new String[] {ID, KEY}) {
            layer(vanilla(new MethodInsnNode(Opcodes.INVOKESTATIC, REGISTRY, "registerForHolder",
                    "(L" + REGISTRY + ";" + by + "Ljava/lang/Object;)Lnet/minecraft/core/Holder$Reference;", true)), "registerForHolder");
        }
    }

    @Test
    void builtInRegistryFieldsAreViews() {
        String owner = "net/minecraft/core/registries/BuiltInRegistries";
        layer(vanilla(new FieldInsnNode(Opcodes.GETSTATIC, owner, "ENCHANTMENT", "L" + REGISTRY + ";")), "enchantmentRegistry");
        layer(vanilla(new FieldInsnNode(Opcodes.GETSTATIC, owner, "PAINTING_VARIANT", "Lnet/minecraft/core/DefaultedRegistry;")), "paintingVariants");
        layer(vanilla(new FieldInsnNode(Opcodes.GETSTATIC, owner, "BANNER_PATTERN", "L" + REGISTRY + ";")), "bannerPatternRegistry");
    }
}
