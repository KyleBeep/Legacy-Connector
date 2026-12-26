package org.kylebeep.legacyconnector.core.client;

/**
 * LWJGL 2's count of the mouse movement: {@code Mouse.getDX()}/{@code getDY()} answer what the mouse moved since anyone last asked, and the old game asked once
 * every frame it turned the player. So a mod that starts to ask (flight steering that takes the mouse over while boosting) gets one frame of movement, not
 * everything since it last asked, and what a mod took before the game asked does not turn the player as well. Whole pixels are handed out, the rest stays counted.
 */
public final class MouseMotion {
    /** The one count of the game, shared by every legacy version's {@code Mouse} and {@code MouseHelper}. */
    public static final MouseMotion GAME = new MouseMotion();
    /** {@code Mouse.getEventDX()}: the movement events report takes nothing from the count above. */
    private static final MouseMotion EVENTS = new MouseMotion();

    private double lastX = Double.NaN;
    private double lastY = Double.NaN;
    private boolean grabbed;
    private boolean tookX;
    private boolean tookY;

    /** A mod asks for the movement to the right. */
    public int takeX(double x, double y, boolean grabbed) {
        follow(x, y, grabbed);
        tookX = true;
        int d = (int) (x - lastX);
        lastX += d;
        return d;
    }

    /** A mod asks for the movement upwards. */
    public int takeY(double x, double y, boolean grabbed) {
        follow(x, y, grabbed);
        tookY = true;
        int d = (int) (lastY - y);
        lastY -= d;
        return d;
    }

    /** The game turns the player: it takes what no mod took. {@link #tookX}/{@link #tookY} say what it must leave. */
    public void turn(double x, double y, boolean grabbed) {
        follow(x, y, grabbed);
        if (!tookX) lastX = x;
        if (!tookY) lastY = y;
    }

    public boolean tookX() {
        return tookX;
    }

    public boolean tookY() {
        return tookY;
    }

    /** The game is done with this frame's movement. */
    public void endTurn() {
        tookX = false;
        tookY = false;
    }

    /** {@code Mouse.setGrabbed} dropped what was counted. */
    public void reset() {
        lastX = Double.NaN;
        lastY = Double.NaN;
        endTurn();
    }

    /** Grabbing and freeing the cursor put it into the middle of the window, which is no movement. */
    private void follow(double x, double y, boolean grabbed) {
        if (!Double.isNaN(lastX) && grabbed == this.grabbed) return;
        this.grabbed = grabbed;
        lastX = x;
        lastY = y;
    }

    /** The game's cursor, apart so that a dedicated server can load the class above. */
    public static final class Client {
        private Client() {}

        private static net.minecraft.client.MouseHandler mouse() {
            return net.minecraft.client.Minecraft.getInstance().mouseHandler;
        }

        public static int dx() {
            var m = mouse();
            return m == null ? 0 : GAME.takeX(m.xpos(), m.ypos(), m.isMouseGrabbed());
        }

        public static int dy() {
            var m = mouse();
            return m == null ? 0 : GAME.takeY(m.xpos(), m.ypos(), m.isMouseGrabbed());
        }

        public static int eventDx() {
            var m = mouse();
            return m == null ? 0 : EVENTS.takeX(m.xpos(), m.ypos(), m.isMouseGrabbed());
        }

        public static int eventDy() {
            var m = mouse();
            return m == null ? 0 : EVENTS.takeY(m.xpos(), m.ypos(), m.isMouseGrabbed());
        }
    }
}
