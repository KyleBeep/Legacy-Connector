package org.kylebeep.legacyconnector.loader.transform;

import java.util.Map;
import java.util.function.BiPredicate;
import java.util.function.Predicate;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.Opcodes;

/**
 * A jar mod that keeps more than 4 bits of block metadata: its copy of the game's chunk section ({@code ExtendedBlockStorage}) holds the metadata in a
 * {@code byte[]} where the game has a nibble array, so that a block of the mod can tell up to 256 states apart (walls of many materials in one block id).
 * The layer drops the copy; its blocks have to keep the whole byte, which the runtime is told. Works on the jar's original names.
 */
final class EditedBlockMetadata {
    private EditedBlockMetadata() {}

    /**
     * @param section whether a jar name is the game's {@code ExtendedBlockStorage}
     * @param metadataArray whether (class, field) is the game's field of the block metadata
     */
    static boolean widened(Map<String, byte[]> classes, Predicate<String> section, BiPredicate<String, String> metadataArray) {
        for (var e : classes.entrySet()) {
            if (!section.test(e.getKey())) continue;
            String name = e.getKey();
            boolean[] found = new boolean[1];
            try {
                new ClassReader(e.getValue()).accept(new ClassVisitor(Opcodes.ASM9) {
                    @Override
                    public FieldVisitor visitField(int access, String field, String desc, String signature, Object value) {
                        if (desc.equals("[B") && metadataArray.test(name, field)) found[0] = true;
                        return null;
                    }
                }, ClassReader.SKIP_CODE);
            } catch (RuntimeException ex) {
                continue; // unreadable: reported by the translation
            }
            if (found[0]) return true;
        }
        return false;
    }
}
