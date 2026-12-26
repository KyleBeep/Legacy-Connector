package org.kylebeep.legacyconnector.v1_7_10.client;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** What {@link RemoteControlScreens} concludes from its pictures and counts; plain numbers in, so it is tested without a game. */
final class RemoteControlScreenChecks {
    private RemoteControlScreenChecks() {}

    /** A slot as the screen has it: its place relative to the window, and whether it shows. */
    record SlotAt(int x, int y, boolean active) {}

    /** A rectangle in pixels of the picture; the right and lower edges are outside it. */
    record Area(int x0, int y0, int x1, int y1) {
        Area within(int w, int h) {
            return new Area(Math.clamp(x0, 0, w), Math.clamp(y0, 0, h), Math.clamp(x1, 0, w), Math.clamp(y1, 0, h));
        }

        int size() {
            return Math.max(0, x1 - x0) * Math.max(0, y1 - y0);
        }
    }

    private static int apart(int p, int q) {
        return Math.abs((p & 255) - (q & 255)) + Math.abs((p >> 8 & 255) - (q >> 8 & 255)) + Math.abs((p >> 16 & 255) - (q >> 16 & 255));
    }

    /**
     * How much of the area the screen painted, 0 to 1: the pixels that look neither like the world nor like the world darkened behind an empty screen.
     */
    static double painted(int[] shot, int[] world, int[] dark, int w, Area area) {
        Area a = area.within(w, shot.length / w);
        if (a.size() == 0) return 0;
        int n = 0;
        for (int y = a.y0; y < a.y1; y++) {
            for (int x = a.x0; x < a.x1; x++) {
                int i = y * w + x;
                if (apart(shot[i], world[i]) > 24 && apart(shot[i], dark[i]) > 24) n++;
            }
        }
        return (double) n / a.size();
    }

    /** The pixels of the area that have another colour in the second picture. */
    static int changed(int[] before, int[] after, int w, Area area) {
        Area a = area.within(w, before.length / w);
        int n = 0;
        for (int y = a.y0; y < a.y1; y++)
            for (int x = a.x0; x < a.x1; x++) if (apart(before[y * w + x], after[y * w + x]) > 24) n++;
        return n;
    }

    /** The pixels with the missing texture's magenta, as bright as it is drawn flat (F800F8) or on the side of a block model. */
    static int magenta(int[] shot) {
        int n = 0;
        for (int p : shot) {
            int x = p >> 16 & 255, y = p >> 8 & 255, z = p & 255;
            if (y < 4 && x > 100 && Math.abs(x - z) < 4) n++;
        }
        return n;
    }

    /**
     * What is wrong with where the slots are, or "". Mods hide slots by moving them far away, and put upgrade slots into tabs beside the window: only when most
     * of the slots that are on the screen lie outside the window, or on top of each other, the window and its slots do not belong together.
     */
    static String slots(List<SlotAt> slots, int left, int top, int width, int height, int screenWidth, int screenHeight) {
        int shown = 0, outside = 0;
        Map<Long, Integer> places = new HashMap<>();
        for (SlotAt s : slots) {
            int x = left + s.x + 8, y = top + s.y + 8;
            if (!s.active || x < 0 || y < 0 || x >= screenWidth || y >= screenHeight) continue;
            shown++;
            if (s.x + 8 < 0 || s.y + 8 < 0 || s.x + 8 >= width || s.y + 8 >= height) outside++;
            places.merge((long) s.x << 32 | s.y & 0xFFFFFFFFL, 1, Integer::sum);
        }
        if (!slots.isEmpty() && shown == 0) return "NO-SLOT-SHOWN";
        if (outside * 2 > shown) return "SLOTS-OUTSIDE";
        if (shown >= 4 && places.size() * 2 < shown) return "SLOTS-STACKED";
        return "";
    }

    /** What happened to a number of items that should have stayed the same. */
    static String kept(String step, int before, int after) {
        return after == before ? "" : after < before ? step + "-LOST" : step + "-DOUBLED";
    }

    /** A picture scaled down, each point the mean of what it covers, so thin lines and small slots still show. Colours in: ABGR, out: RGB. */
    static int[] scaled(int[] shot, int w, int h, int tw, int th) {
        int[] small = new int[tw * th];
        for (int y = 0; y < th; y++) {
            int y0 = y * h / th, y1 = Math.max(y0 + 1, (y + 1) * h / th);
            for (int x = 0; x < tw; x++) {
                int x0 = x * w / tw, x1 = Math.max(x0 + 1, (x + 1) * w / tw), r = 0, g = 0, b = 0, n = 0;
                for (int j = y0; j < y1; j++) {
                    for (int i = x0; i < x1; i++) {
                        int p = shot[j * w + i];
                        r += p & 255;
                        g += p >> 8 & 255;
                        b += p >> 16 & 255;
                        n++;
                    }
                }
                small[y * tw + x] = r / n << 16 | g / n << 8 | b / n;
            }
        }
        return small;
    }
}
