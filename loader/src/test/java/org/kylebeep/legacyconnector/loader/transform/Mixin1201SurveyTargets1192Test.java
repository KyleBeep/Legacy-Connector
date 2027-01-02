package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Targets that 1.18.2 and 1.19.2 mods' mixins lost (the dead-override survey): vanilla armor layer, splash text, blit and the put-back methods. */
class Mixin1201SurveyTargets1192Test implements Opcodes {
    private static final String INJECT = "Lorg/spongepowered/asm/mixin/injection/Inject;";
    private static final String CI = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;";
    private static final String CIR = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;";
    private static final String NM = "Lnet/minecraft/";
    private static final String PS = "Lcom/mojang/blaze3d/vertex/PoseStack;";

    private static ClassNode mixin(String name, String target) {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = name;
        n.superName = "java/lang/Object";
        AnnotationNode a = new AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;");
        a.values = new ArrayList<>(List.of("value", new ArrayList<Object>(List.of(Type.getObjectType(target)))));
        n.invisibleAnnotations = new ArrayList<>(List.of(a));
        return n;
    }

    private static MethodNode handler(ClassNode n, String name, String desc, String selector) {
        MethodNode m = new MethodNode(ACC_PRIVATE, name, desc, null, null);
        int slot = 1;
        for (Type t : Type.getArgumentTypes(desc)) {
            m.instructions.add(new VarInsnNode(t.getOpcode(ILOAD), slot));
            m.instructions.add(new InsnNode(t.getSize() == 2 ? POP2 : POP));
            slot += t.getSize();
        }
        m.instructions.add(new InsnNode(RETURN));
        m.maxLocals = slot;
        m.maxStack = 2;
        AnnotationNode a = new AnnotationNode(INJECT);
        a.values = new ArrayList<>(List.of("method", new ArrayList<Object>(List.of(selector))));
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", "HEAD"));
        a.values.add("at");
        a.values.add(new ArrayList<Object>(List.of(at)));
        m.invisibleAnnotations = new ArrayList<>(List.of(a));
        n.methods.add(m);
        return m;
    }

    private static Mixin1201.Stats run(ClassNode n) {
        Mixin1201.Stats st = new Mixin1201.Stats();
        Mixin1201.apply(n, Map.of(), new Mc1201Hierarchy(), Mc1201Tables.get(), st);
        return st;
    }

    private static MethodNode find(ClassNode n, String name) {
        for (MethodNode m : n.methods) if (m.name.equals(name)) return m;
        return null;
    }

    private static long calls(MethodNode m, String name) {
        long c = 0;
        for (AbstractInsnNode i : m.instructions) if (i instanceof MethodInsnNode mi && mi.name.equals(name)) c++;
        return c;
    }

    private static MethodNode atCall(MethodNode m, String injector, String target) {
        AnnotationNode a = m.invisibleAnnotations.get(0);
        a.desc = injector.startsWith("L") ? injector : "Lorg/spongepowered/asm/mixin/injection/" + injector + ";";
        AnnotationNode at = (AnnotationNode) ((List<?>) a.values.get(a.values.indexOf("at") + 1)).get(0);
        at.values = new ArrayList<>(List.of("value", "INVOKE", "target", target));
        return m;
    }

    private static String deep(Object o) {
        if (o instanceof AnnotationNode a) return a.desc + deep(a.values);
        if (o instanceof List<?> l) return l.stream().map(Mixin1201SurveyTargets1192Test::deep).collect(java.util.stream.Collectors.joining(",", "[", "]"));
        if (o instanceof String[] s) return s[1];
        return String.valueOf(o);
    }

    private static String describe(ClassNode n) {
        StringBuilder out = new StringBuilder();
        for (MethodNode m : n.methods) out.append(m.name).append(m.desc).append(' ').append(deep(m.invisibleAnnotations)).append(deep(m.visibleAnnotations)).append('\n');
        return out.toString();
    }

    private static void kept(ClassNode n) {
        Mixin1201.Stats st = run(n);
        assertEquals(0, st.repair.dropped + st.repair.atDropped, st.repair.notes + "\n" + describe(n));
    }

    private static final String LAYER = "net/minecraft/client/renderer/entity/layers/HumanoidArmorLayer";
    private static final String BUFFERS = NM + "client/renderer/MultiBufferSource;";
    private static final String ARMOR = PS + BUFFERS + "I" + NM + "world/item/ArmorItem;Z" + NM + "client/model/HumanoidModel;ZFFFLjava/lang/String;";
    private static final String PIECE = "renderArmorPiece(" + PS + BUFFERS + NM + "world/entity/LivingEntity;" + NM + "world/entity/EquipmentSlot;I"
            + NM + "client/model/HumanoidModel;)V";
    private static final String RENDER_MODEL = "L" + LAYER + ";renderModel(" + ARMOR + ")V";
    private static final String NEW_MODEL = "(" + PS + BUFFERS + "I" + NM + "client/model/Model;I" + NM + "resources/ResourceLocation;)V";

    @Test
    void aHookOnTheVanillaArmorDrawGetsItsArguments() {
        ClassNode n = mixin("m/ArmorMixin", LAYER);
        handler(n, "onDraw", "(" + ARMOR + CI + ")V", "renderModel(" + ARMOR + ")V");
        kept(n);
        assertTrue(describe(n).contains(NEW_MODEL.substring(0, NEW_MODEL.length() - 2)), describe(n));
    }

    @Test
    void aHookAtTheVanillaArmorDrawFollowsTheCall() {
        ClassNode n = mixin("m/ArmorAtMixin", LAYER);
        atCall(handler(n, "beforeDraw", "(" + CI + ")V", PIECE), INJECT, RENDER_MODEL);
        kept(n);
        assertTrue(describe(n).contains("renderModel" + NEW_MODEL), describe(n));
    }

    @Test
    void aWrapOfTheVanillaArmorDrawWrapsTheNewCall() {
        ClassNode n = mixin("m/ArmorWrapMixin", LAYER);
        String operation = "Lcom/llamalad7/mixinextras/injector/wrapoperation/Operation;";
        atCall(handler(n, "dyed", "(L" + LAYER + ";" + ARMOR + operation + ")V", PIECE),
                "Lcom/llamalad7/mixinextras/injector/wrapoperation/WrapOperation;", RENDER_MODEL);
        kept(n);
        assertTrue(n.methods.stream().anyMatch(m -> calls(m, "armorDraw") == 1), describe(n));
    }

    @Test
    void hooksOfTheSlotItemDrawStay() {
        String stack = NM + "world/item/ItemStack;";
        ClassNode items = mixin("m/ItemsMixin", "net/minecraft/client/renderer/entity/ItemRenderer");
        String living = NM + "world/entity/LivingEntity;";
        handler(items, "three", "(" + living + stack + "III" + CI + ")V", "tryRenderGuiItem(" + living + stack + "III)V");
        handler(items, "four", "(" + living + stack + "IIII" + CI + ")V", "tryRenderGuiItem(" + living + stack + "IIII)V");
        kept(items);
    }

    @Test
    void aHookOfTheEffectTimeTextStays() {
        ClassNode time = mixin("m/TimeMixin", "net/minecraft/world/effect/MobEffectUtil");
        String effect = "(" + NM + "world/effect/MobEffectInstance;F)Ljava/lang/String;";
        handler(time, "text", "(" + NM + "world/effect/MobEffectInstance;F" + CIR + ")V", "formatDuration" + effect).access |= ACC_STATIC;
        kept(time);
    }

    @Test
    void hooksAtTheTitleScreensSplashDrawFollowIt() {
        String screen = "net/minecraft/client/gui/screens/TitleScreen", font = NM + "client/gui/Font;";
        String draw = "L" + screen + ";drawCenteredString(" + PS + font + "Ljava/lang/String;III)V";
        ClassNode n = mixin("m/TitleMixin", screen);
        atCall(handler(n, "onSplash", "(" + PS + "IIF" + CI + ")V", "render"), INJECT, draw);
        kept(n);
        assertTrue(describe(n).contains("SplashRenderer;render("), describe(n));

        ClassNode w = mixin("m/TitleWrapMixin", screen);
        MethodNode c = handler(w, "draws", "(" + PS + font + "Ljava/lang/String;III)Z", "render");
        c.instructions.clear();
        c.instructions.add(new InsnNode(ICONST_1));
        c.instructions.add(new InsnNode(IRETURN));
        atCall(c, "Lcom/llamalad7/mixinextras/injector/v2/WrapWithCondition;", draw);
        kept(w);
        assertTrue(w.methods.stream().anyMatch(m -> calls(m, "text") == 1), describe(w));
    }

    @Test
    void aConditionOnTheOldStaticBlitWrapsTheGuisBlit() {
        String entry = "net/minecraft/client/gui/screens/worldselection/WorldSelectionList$WorldListEntry";
        ClassNode n = mixin("m/EntryMixin", entry);
        MethodNode c = handler(n, "draws", "(" + PS + "IIFFIIII)Z", "render");
        c.instructions.clear();
        c.instructions.add(new InsnNode(ICONST_1));
        c.instructions.add(new InsnNode(IRETURN));
        c.access |= ACC_STATIC;
        atCall(c, "Lcom/llamalad7/mixinextras/injector/v2/WrapWithCondition;", NM + "client/gui/GuiComponent;blit(" + PS + "IIFFIIII)V");
        kept(n);
    }

    @Test
    void aHookOfTheShapedPatternReaderStays() {
        ClassNode shaped = mixin("m/ShapedMixin", "net/minecraft/world/item/crafting/ShapedRecipe");
        handler(shaped, "rows", "(Lcom/google/gson/JsonArray;" + CIR + ")V", "patternFromJson(Lcom/google/gson/JsonArray;)[Ljava/lang/String;")
                .access |= ACC_STATIC;
        kept(shaped);
    }

    @Test
    void aHookOfTheCrossbowsShootingPowerStays() {
        String stack = NM + "world/item/ItemStack;";
        ClassNode bow = mixin("m/BowMixin", "net/minecraft/world/item/CrossbowItem");
        handler(bow, "speed", "(" + stack + CIR + ")V", "getShootingPower(" + stack + ")F").access |= ACC_STATIC;
        kept(bow);
    }
}
