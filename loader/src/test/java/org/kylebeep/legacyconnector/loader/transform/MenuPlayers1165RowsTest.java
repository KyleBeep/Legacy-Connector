package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** What a menu of a 1.13.2 to 1.16.5 mod tells its listeners reaches the players among them (MenuPlayers1165). */
class MenuPlayers1165RowsTest {
    private static final String LISTENER = "net/minecraft/world/inventory/ContainerListener", MENU = "Lnet/minecraft/world/inventory/AbstractContainerMenu;";

    private static List<String> migrated(String name, String desc, String version) {
        ClassNode node = new ClassNode();
        node.version = Opcodes.V1_8;
        node.access = Opcodes.ACC_PUBLIC;
        node.name = "mod/Machine";
        node.superName = "java/lang/Object";
        MethodNode m = new MethodNode(Opcodes.ACC_STATIC, "tell", "(L" + LISTENER + ";" + desc.substring(1), null, null);
        int slot = 0;
        for (var type : org.objectweb.asm.Type.getArgumentTypes(m.desc)) {
            m.instructions.add(new VarInsnNode(type.getOpcode(Opcodes.ILOAD), slot));
            slot += type.getSize();
        }
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKEINTERFACE, LISTENER, name, desc, true));
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        m.maxStack = m.maxLocals = slot;
        node.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(node);
        Mc1201Migration.apply(node, h, Mc1201Tables.forSource(version));
        return Arrays.stream(m.instructions.toArray()).filter(i -> i instanceof MethodInsnNode).map(i -> ((MethodInsnNode) i).owner + "." + ((MethodInsnNode) i).name).toList();
    }

    @ParameterizedTest
    @ValueSource(strings = {"1.13.2", "1.14.4", "1.15.2", "1.16.5"})
    void aMenusOwnCallsToItsListenersReachThePlayers(String version) {
        String helper = "org/kylebeep/legacyconnector/v1_16_5/migrate/MenuPlayers1165.";
        assertEquals(List.of(helper + "setContainerData"), migrated("setContainerData", "(" + MENU + "II)V", version));
        assertEquals(List.of(helper + "slotChanged"), migrated("slotChanged", "(" + MENU + "ILnet/minecraft/world/item/ItemStack;)V", version));
    }

    @Test
    void laterModsTalkToTheListenerItself() {
        assertEquals(List.of(LISTENER + ".slotChanged"), migrated("slotChanged", "(" + MENU + "ILnet/minecraft/world/item/ItemStack;)V", "1.18.2"));
    }
}
