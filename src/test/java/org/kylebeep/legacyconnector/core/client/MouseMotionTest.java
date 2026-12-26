package org.kylebeep.legacyconnector.core.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class MouseMotionTest {
    private final MouseMotion motion = new MouseMotion();

    private void frame(double x, double y) {
        motion.turn(x, y, true);
        motion.endTurn();
    }

    @Test
    void wholePixelsAreHandedOutAndTheRestStaysCounted() {
        assertEquals(0, motion.takeX(100.0, 200.0, true));
        assertEquals(0, motion.takeY(100.0, 200.0, true));
        assertEquals(10, motion.takeX(110.4, 194.4, true));
        assertEquals(5, motion.takeY(110.4, 194.4, true));
        assertEquals(1, motion.takeX(111.1, 193.8, true));
        assertEquals(1, motion.takeY(111.1, 193.8, true));
    }

    /** Flight steering asks only while boosting; the second boost started with all the mouse had moved since the first one. */
    @Test
    void aModThatStartsToAskGetsOneFrame() {
        motion.takeX(0, 0, true);
        motion.takeY(0, 0, true);
        motion.endTurn();
        for (int i = 1; i <= 100; i++) frame(i * 30.0, i * 5.0);
        assertEquals(4, motion.takeX(3004.0, 498.0, true));
        assertEquals(2, motion.takeY(3004.0, 498.0, true));
    }

    @Test
    void whatAModTookDoesNotTurnThePlayer() {
        frame(0, 0);
        motion.takeX(20, 20, true);
        motion.turn(20, 20, true);
        assertTrue(motion.tookX());
        assertFalse(motion.tookY());
        motion.endTurn();
        assertFalse(motion.tookX());
    }

    @Test
    void grabbingTheCursorIsNoMovement() {
        motion.takeX(900, 100, false);
        assertEquals(0, motion.takeX(400, 300, true));
        assertEquals(0, motion.takeY(400, 300, true));
        assertEquals(3, motion.takeX(403, 300, true));
        motion.reset();
        assertEquals(0, motion.takeX(800, 800, true));
    }
}
