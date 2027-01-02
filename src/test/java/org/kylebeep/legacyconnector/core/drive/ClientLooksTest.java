package org.kylebeep.legacyconnector.core.drive;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ClientLooksTest {
    /** Pixels are 0xAABBGGRR. */
    @Test
    void theMissingTexturesMagentaLitOrNot() {
        assertTrue(ClientLooks.magenta(0xFFF800F8));
        assertTrue(ClientLooks.magenta(0xFF900894)); // darker, and tinted by the light
        assertFalse(ClientLooks.magenta(0xFF000000)); // its other colour says nothing by itself
        assertFalse(ClientLooks.magenta(0xFFFFFFFF));
        assertFalse(ClientLooks.magenta(0xFFB03CC8)); // purple with green in it
        assertFalse(ClientLooks.magenta(0xFFF80060)); // more blue than red
    }

    @Test
    void aSolidSquareIsAPictureAndAStrokeOfTextIsNot() {
        // strokes two pixels wide, as a letter has them at a GUI scale of 2
        assertEquals(0, ClientLooks.squares(64, 64, (x, y) -> x % 8 < 2 || y % 10 < 2, 6, 4));
        // one square of the missing sprite drawn as an item at that scale is 16 pixels wide
        assertEquals(4, ClientLooks.squares(32, 32, (x, y) -> x < 16 && y < 16, 6, 4));
    }

    static class Plain {
        public void onBlockActivated() {}
    }

    @Test
    void onlyTheModsOwnMethodsCount() {
        // a class of the layer's packages is the layer's, whatever it declares
        assertFalse(ClientLooks.overrides(Plain.class, "onBlockActivated"));
        assertFalse(ClientLooks.overrides(Object.class, "hashCode"));
    }
}
