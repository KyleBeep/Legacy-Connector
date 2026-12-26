package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.UnaryOperator;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.LegacyJar;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.BasicVerifier;

/** {@link VanillaMixinHooks}: handlers of mixins on Minecraft's own classes become hooks at the same place (a mod's own snow storm drawn after the rain). */
class VanillaMixinHooksTest implements Opcodes {
    private static final String M = "Lorg/spongepowered/asm/mixin/";
    private static final String CI = "org/spongepowered/asm/mixin/injection/callback/CallbackInfo";
    private static final String ER = "net/minecraft/client/renderer/EntityRenderer", MIXIN = "mod/mixins/RainMixin", BIOME = "net/minecraft/world/biome/Biome";

    private final Map<String, byte[]> classes = new HashMap<>(), other = new HashMap<>();
    private final ClassNode mixin = new ClassNode();
    private final LegacyJar jar = new LegacyJar(Path.of("storm.jar"));

    {
        jar.version = LegacyVersion.V1_12_2;
        mixin.version = V1_8;
        mixin.access = ACC_PUBLIC | ACC_ABSTRACT;
        mixin.name = MIXIN;
        mixin.superName = "java/lang/Object";
        mixin.invisibleAnnotations = new ArrayList<>(List.of(annotation(M + "Mixin;", "value", List.of(Type.getObjectType(ER)))));
        config("");
        registration(false);
        other.put("storm.refmap.json", ("{\"mappings\":{\"" + MIXIN + "\":{\"renderRainSnow(F)V\":\"L" + ER + ";func_78474_d(F)V\","
                + "\"L" + BIOME + ";canRain()Z\":\"L" + BIOME + ";func_76738_d()Z\"}}}").getBytes(StandardCharsets.UTF_8));
    }

    private void config(String extra) {
        other.put("storm.json", ("{" + extra + "\"package\":\"mod.mixins\",\"client\":[\"RainMixin\"]}").getBytes(StandardCharsets.UTF_8));
    }

    /** The coremod's constructor that registers the config, under a condition or not. */
    private void registration(boolean condition) {
        ClassNode n = new ClassNode();
        n.version = V1_8;
        n.name = "mod/Core";
        n.superName = "java/lang/Object";
        MethodNode m = new MethodNode(ACC_STATIC, "register", "(Z)V", null, null);
        var end = new org.objectweb.asm.Label();
        if (condition) {
            m.visitVarInsn(ILOAD, 0);
            m.visitJumpInsn(IFEQ, end);
        }
        m.visitLdcInsn("storm.json");
        m.visitInsn(POP);
        m.visitLabel(end);
        if (condition) m.visitFrame(F_SAME, 0, null, 0, null);
        m.visitInsn(RETURN);
        m.visitMaxs(1, 1);
        n.methods.add(m);
        classes.put(n.name, bytes(n));
    }

    private static byte[] bytes(ClassNode n) {
        ClassWriter w = new ClassWriter(0);
        n.accept(w);
        return w.toByteArray();
    }

    private static AnnotationNode annotation(String desc, Object... values) {
        AnnotationNode a = new AnnotationNode(desc);
        a.values = new ArrayList<>(Arrays.asList(values));
        return a;
    }

    private static AnnotationNode inject(String at) {
        return annotation(M + "injection/Inject;", "method", List.of("renderRainSnow(F)V"), "at", List.of(annotation(M + "injection/At;", "value", at)));
    }

    private MethodNode handler(String name, String desc, AnnotationNode a) {
        MethodNode m = new MethodNode(ACC_PRIVATE, name, desc, null, null);
        m.visibleAnnotations = new ArrayList<>(List.of(a));
        mixin.methods.add(m);
        return m;
    }

    private List<VanillaMixinHooks.Row> extract() {
        classes.put(MIXIN, bytes(mixin));
        return VanillaMixinHooks.extract(jar, classes, other);
    }

    private String list(List<VanillaMixinHooks.Row> rows, Set<String> notApplied) {
        Map<String, byte[]> out = new HashMap<>();
        VanillaMixinHooks.finish(rows, out, notApplied, UnaryOperator.identity());
        byte[] list = out.get(VanillaMixinHooks.RESOURCE);
        return list == null ? "" : new String(list, StandardCharsets.UTF_8);
    }

    /** The class with the copied handlers, every method verified. */
    private ClassNode copied() throws Exception {
        String name = classes.keySet().stream().filter(n -> n.startsWith(VanillaMixinHooks.PACKAGE)).findFirst().orElseThrow();
        ClassNode n = new ClassNode();
        new ClassReader(classes.get(name)).accept(n, 0);
        for (MethodNode m : n.methods) {
            assertTrue((m.access & ACC_STATIC) != 0, m.name);
            new Analyzer<>(new BasicVerifier()).analyze(n.name, m);
        }
        return n;
    }

    /** {@code if (intensity(partial) > 0) draw(partial)}: a branch, a second local and a static helper of the mixin. */
    private void drawing(String at) {
        MethodNode h = handler("storm$draw", "(FL" + CI + ";)V", inject(at));
        var end = new org.objectweb.asm.Label();
        h.visitVarInsn(FLOAD, 1);
        h.visitMethodInsn(INVOKESTATIC, MIXIN, "intensity", "(F)F", false);
        h.visitVarInsn(FSTORE, 3);
        h.visitVarInsn(FLOAD, 3);
        h.visitInsn(FCONST_0);
        h.visitInsn(FCMPL);
        h.visitJumpInsn(IFLE, end);
        h.visitVarInsn(FLOAD, 3);
        h.visitMethodInsn(INVOKESTATIC, "mod/Storm", "draw", "(F)V", false);
        h.visitLabel(end);
        h.visitFrame(F_FULL, 4, new Object[] {MIXIN, FLOAT, CI, FLOAT}, 0, new Object[0]);
        h.visitInsn(RETURN);
        h.visitMaxs(2, 4);
        MethodNode helper = new MethodNode(ACC_PRIVATE | ACC_STATIC, "intensity", "(F)F", null, null);
        helper.visitVarInsn(FLOAD, 0);
        helper.visitInsn(FRETURN);
        helper.visitMaxs(1, 1);
        mixin.methods.add(helper);
    }

    @Test
    void theEndOfAMethodBecomesATailHook() throws Exception {
        drawing("RETURN");
        var rows = extract();
        ClassNode n = copied();
        assertEquals(ER + ".func_78474_d(F)V#tail\t" + n.name + "\tat$storm$draw\t(F)V\t\n", list(rows, Set.of("mod.mixins.RainMixin")));
        assertTrue(n.methods.stream().anyMatch(m -> m.name.equals("intensity")), "the mixin's own static helper goes along");
    }

    @Test
    void theStartAnswersWhetherTheHandlerCancelled() throws Exception {
        drawing("HEAD");
        var rows = extract();
        assertEquals(ER + ".func_78474_d(F)V#head-cancel\t" + copied().name + "\tat$storm$draw\t(F)Z\t\n", list(rows, Set.of(MIXIN)));
    }

    @Test
    void aRedirectedCallBecomesItsReplacement() throws Exception {
        MethodNode h = handler("storm$dry", "(L" + BIOME + ";)Z", annotation(M + "injection/Redirect;", "method", List.of("renderRainSnow(F)V"),
                "at", annotation(M + "injection/At;", "value", "INVOKE", "target", "L" + BIOME + ";canRain()Z")));
        h.visitVarInsn(ALOAD, 1);
        h.visitMethodInsn(INVOKEVIRTUAL, BIOME, "func_76738_d", "()Z", false);
        h.visitInsn(IRETURN);
        h.visitMaxs(1, 2);
        var rows = extract();
        assertEquals(ER + ".func_78474_d(F)V#replace:func_76738_d()Z\t" + copied().name + "\tstorm$dry\t(L" + BIOME + ";)Z\t\n", list(rows, Set.of(MIXIN)));
        // the shim class takes the mixin, but its method need not make the call: the modern place is offered it all the same
        assertEquals(list(rows, Set.of(MIXIN)), list(rows, Set.of()));
    }

    @Test
    void anAppliedMixinIsNotListedTwice() {
        drawing("RETURN");
        assertEquals("", list(extract(), Set.of()));
    }

    @Test
    void aHandlerThatNeedsThePatchedObjectIsReported() {
        MethodNode h = handler("storm$self", "(FL" + CI + ";)V", inject("TAIL"));
        h.visitVarInsn(ALOAD, 0);
        h.visitMethodInsn(INVOKESTATIC, "mod/Storm", "keep", "(Ljava/lang/Object;)V", false);
        h.visitInsn(RETURN);
        h.visitMaxs(1, 3);
        var rows = extract();
        assertEquals("", list(rows, Set.of(MIXIN)));
        List<String> notes = VanillaMixinHooks.finish(rows, new HashMap<>(), Set.of(MIXIN), UnaryOperator.identity());
        assertEquals(List.of("1 mixin handler(s) on Minecraft's own classes are not carried over: RainMixin.storm$self (the patched object)"), notes);
        assertFalse(classes.keySet().stream().anyMatch(c -> c.startsWith(VanillaMixinHooks.PACKAGE)));
    }

    /** A handler that calls {@code owner.open()}; the class and the method have the given access. */
    private List<VanillaMixinHooks.Row> calling(String owner, int classAccess, int methodAccess) {
        ClassNode n = new ClassNode();
        n.version = V1_8;
        n.access = classAccess;
        n.name = owner;
        n.superName = "java/lang/Object";
        MethodNode open = new MethodNode(ACC_STATIC | methodAccess, "open", "()V", null, null);
        open.visitInsn(RETURN);
        open.visitMaxs(0, 0);
        n.methods.add(open);
        classes.put(owner, bytes(n));
        MethodNode h = handler("storm$open", "(FL" + CI + ";)V", inject("TAIL"));
        h.visitMethodInsn(INVOKESTATIC, owner, "open", "()V", false);
        h.visitInsn(RETURN);
        h.visitMaxs(0, 3);
        return extract();
    }

    private void refused(List<VanillaMixinHooks.Row> rows, String why) {
        assertEquals(1, rows.size());
        assertEquals(why, rows.get(0).reason());
        assertFalse(classes.keySet().stream().anyMatch(c -> c.startsWith(VanillaMixinHooks.PACKAGE)));
    }

    /** The copy is in another package: it would end in an IllegalAccessError in the middle of a frame. */
    @Test
    void aMemberOnlyThePackageSeesIsReported() {
        refused(calling("mod/mixins/Helper", ACC_PUBLIC, 0), "a member only its package sees");
    }

    @Test
    void aClassOnlyThePackageSeesIsReported() {
        refused(calling("mod/mixins/Helper", 0, ACC_PUBLIC), "a class only its package sees");
    }

    @Test
    void aClassInsideTheMixinIsReported() {
        refused(calling(MIXIN + "$1", ACC_PUBLIC, ACC_PUBLIC), "a class inside the mixin");
    }

    @Test
    void aPublicMemberIsCarriedOver() throws Exception {
        assertEquals(null, calling("mod/mixins/Helper", ACC_PUBLIC, ACC_PUBLIC).get(0).reason());
        copied();
    }

    @Test
    void whatThePlayerMaySwitchOffIsNeverRun() {
        drawing("RETURN");
        config("\"plugin\":\"mod.Plugin\",");
        assertEquals("", list(extract(), Set.of(MIXIN)));
        config("");
        registration(true);
        assertEquals("", list(extract(), Set.of(MIXIN)));
    }
}
