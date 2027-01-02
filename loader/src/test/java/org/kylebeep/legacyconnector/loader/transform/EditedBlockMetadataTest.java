package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;

/** A jar mod whose copy of the chunk section ({@code zg}) keeps the block metadata ({@code f}, a nibble array in the game) as bytes. */
class EditedBlockMetadataTest {
    private static byte[] section(String metadata, String msb) {
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V1_4, Opcodes.ACC_PUBLIC, "zg", null, "java/lang/Object", null);
        w.visitField(0, "d", "[B", null, null);
        w.visitField(0, "e", msb, null, null);
        w.visitField(0, "f", metadata, null, null);
        w.visitField(0, "blockBreakArray", "[B", null, null);
        w.visitEnd();
        return w.toByteArray();
    }

    private static boolean widened(byte[] copy) {
        return EditedBlockMetadata.widened(Map.of("zg", copy), "zg"::equals, (owner, field) -> field.equals("f"));
    }

    @Test
    void aMetadataArrayOfBytesIsWidened() {
        assertTrue(widened(section("[B", "Lqq;")));
    }

    @Test
    void otherByteArraysAreNotTheMetadata() {
        assertFalse(widened(section("Lqq;", "Lqq;"))); // the block ids and an added array only
        assertFalse(widened(section("Lqq;", "[B")));
    }
}
