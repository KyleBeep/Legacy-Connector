package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_7_10.client.RemoteControlScreenChecks.Area;
import org.kylebeep.legacyconnector.v1_7_10.client.RemoteControlScreenChecks.SlotAt;

class RemoteControlScreenChecksTest {
    private static final int W = 20, WORLD = 0xFFC08040, DARK = 0xFF302010, PANEL = 0xFFC6C6C6;

    private static int[] filled(int colour) {
        int[] all = new int[W * 10];
        Arrays.fill(all, colour);
        return all;
    }

    @Test
    void aWindowThatIsNotPaintedShowsTheWorldOrTheDarkenedWorld() {
        Area window = new Area(5, 0, 15, 10);
        int[] shot = filled(DARK);
        assertEquals(0.0, RemoteControlScreenChecks.painted(shot, filled(WORLD), filled(DARK), W, window));
        assertEquals(0.0, RemoteControlScreenChecks.painted(filled(WORLD), filled(WORLD), filled(DARK), W, window)); // a screen that darkens nothing
        for (int y = 0; y < 10; y++) for (int x = 5; x < 10; x++) shot[y * W + x] = PANEL;
        assertEquals(0.5, RemoteControlScreenChecks.painted(shot, filled(WORLD), filled(DARK), W, window));
        assertEquals(1.0, RemoteControlScreenChecks.painted(filled(PANEL), filled(WORLD), filled(DARK), W, new Area(-50, -50, 500, 500)));
        assertEquals(0.0, RemoteControlScreenChecks.painted(filled(PANEL), filled(WORLD), filled(DARK), W, new Area(30, 0, 40, 10)));
    }

    @Test
    void theMissingTextureIsMagentaWhereItIsFlatAndWhereItIsShaded() {
        int[] shot = filled(PANEL);
        shot[0] = 0xFFF800F8;
        shot[1] = 0xFF950095;
        shot[2] = 0xFF000000;
        shot[3] = 0xFFFF55FF; // the light purple of the chat colours
        assertEquals(2, RemoteControlScreenChecks.magenta(shot, W));
        assertEquals(0, RemoteControlScreenChecks.magenta(filled(0xFF7E007D), W), "a purple fluid has no black fields");
    }

    @Test
    void slotsBelongIntoTheWindow() {
        List<SlotAt> slots = new ArrayList<>();
        for (int i = 0; i < 9; i++) slots.add(new SlotAt(8 + 18 * i, 84, true));
        assertEquals("", RemoteControlScreenChecks.slots(slots, 100, 40, 176, 166, 427, 240));
        for (int i = 0; i < 20; i++) slots.add(new SlotAt(-10000, -10000, true)); // hidden by moving it away
        for (int i = 0; i < 4; i++) slots.add(new SlotAt(180, 8 + 18 * i, true)); // upgrades beside the window
        assertEquals("", RemoteControlScreenChecks.slots(slots, 100, 40, 176, 166, 427, 240));
        assertEquals("SLOTS-OUTSIDE", RemoteControlScreenChecks.slots(slots, 100, 40, 40, 40, 427, 240));
        assertEquals("", RemoteControlScreenChecks.slots(List.of(), 100, 40, 176, 166, 427, 240));
        assertEquals("NO-SLOT-SHOWN", RemoteControlScreenChecks.slots(List.of(new SlotAt(8, 8, false)), 100, 40, 176, 166, 427, 240));
        assertEquals("SLOTS-STACKED", RemoteControlScreenChecks.slots(java.util.Collections.nCopies(9, new SlotAt(0, 0, true)), 100, 40, 176, 166, 427, 240));
    }

    @Test
    void itemsStayTheSameNumber() {
        assertEquals("", RemoteControlScreenChecks.kept("PUT", 16, 16));
        assertEquals("PUT-LOST", RemoteControlScreenChecks.kept("PUT", 16, 15));
        assertEquals("SHIFT-IN-DOUBLED", RemoteControlScreenChecks.kept("SHIFT-IN", 16, 32));
    }

    @Test
    void aMachineUsesAStackUp() {
        assertTrue(RemoteControlScreenChecks.usedUp(16, 8, 1, 8), "redstone in an energy slot goes on falling");
        assertTrue(RemoteControlScreenChecks.usedUp(16, 15, 15, 15), "a furnace lights one log");
        assertFalse(RemoteControlScreenChecks.usedUp(16, 8, 8, 8), "half the stack gone by the click");
        assertFalse(RemoteControlScreenChecks.usedUp(16, 0, 0, 0));
    }

    @Test
    void aSlotHasAnEdgeWhereItStands() {
        int w = 60, h = 30;
        int[] shot = new int[w * h];
        java.util.Arrays.fill(shot, 0xFFC6C6C6);
        for (int y = 4; y < 22; y++) for (int x = 4; x < 22; x++) shot[y * w + x] = x == 4 || y == 4 ? 0xFF373737 : 0xFF8B8B8B;
        var framed = new RemoteControlScreenChecks.Area(5, 5, 21, 21);
        var bare = new RemoteControlScreenChecks.Area(35, 5, 51, 21);
        assertEquals(1, RemoteControlScreenChecks.frameless(shot, w, List.of(framed, bare)));
        assertEquals(0, RemoteControlScreenChecks.frameless(shot, w, List.of(framed)));
    }

    @Test
    void purpleTextIsNoMissingTexture() {
        assertEquals(1, RemoteControlScreenChecks.magenta(new int[] {0xFFAA00AA, 0xFFF800F8, 0xFF000000, 0xFFFF55FF}, 60));
    }

    @Test
    void aSmallPictureKeepsTheMeanColour() {
        int[] small = RemoteControlScreenChecks.scaled(new int[] {0xFF0000FF, 0xFF0000FF, 0xFFFF0000, 0xFFFF0000}, 4, 1, 2, 1);
        assertEquals(0xFF0000, small[0]); // red is the lowest byte of the game's pictures
        assertEquals(0x0000FF, small[1]);
        assertEquals(0x7F007F, RemoteControlScreenChecks.scaled(new int[] {0xFF0000FF, 0xFFFF0000}, 2, 1, 1, 1)[0]);
    }
}
