package org.kylebeep.legacyconnector.core.client;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.event.ScreenEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** A mod's picture in place of the game's loading screen closes when the game's would have. */
class LoadingStandInTest {
    @BeforeAll
    static void game() {
        GameForTests.boot();
    }

    private static Screen picture() {
        return new Screen(Component.literal("a mod's picture")) {};
    }

    @Test
    void itIsOverWhenTheGroundIsThereOrAfterHalfAMinute() {
        assertFalse(LoadingStandIn.over(false, 29_000));
        assertTrue(LoadingStandIn.over(true, 0));
        assertTrue(LoadingStandIn.over(false, 30_001));
    }

    @Test
    void onlyAPictureForTheLoadingScreenCounts() {
        ReceivingLevelScreen loading = new ReceivingLevelScreen(() -> false, ReceivingLevelScreen.Reason.OTHER);
        Screen other = picture(), after = picture(), instead = picture();
        LoadingStandIn.answered(new ScreenEvent.Opening(null, other), picture());
        LoadingStandIn.answered(new ScreenEvent.Opening(loading, loading), after);
        assertFalse(LoadingStandIn.isUp(after), "what a mod opens when the loading screen closes stays");
        LoadingStandIn.answered(new ScreenEvent.Opening(other, loading), instead);
        assertTrue(LoadingStandIn.isUp(instead));
        assertFalse(LoadingStandIn.isUp(other));
        assertFalse(LoadingStandIn.isUp(null));
        assertTrue(LoadingStandIn.loading(instead));
        assertFalse(LoadingStandIn.loading(other), "another screen came after it");
    }

    @Test
    void withoutAScreenThePlayerWaitsToo() {
        ReceivingLevelScreen first = new ReceivingLevelScreen(() -> false, ReceivingLevelScreen.Reason.OTHER);
        ReceivingLevelScreen loading = new ReceivingLevelScreen(() -> false, ReceivingLevelScreen.Reason.OTHER);
        LoadingStandIn.answered(new ScreenEvent.Opening(first, loading), null);
        assertTrue(LoadingStandIn.loading(null));
        assertTrue(LoadingStandIn.loading(picture()), "whatever the player opens meanwhile");
    }

    @Test
    void aCancelledLoadingScreenLeavesNone() {
        ReceivingLevelScreen first = new ReceivingLevelScreen(() -> false, ReceivingLevelScreen.Reason.OTHER);
        var event = new ScreenEvent.Opening(first, new ReceivingLevelScreen(() -> false, ReceivingLevelScreen.Reason.OTHER));
        assertTrue(LoadingStandIn.withheld(event), "the modern game's first loading screen would stay for half a minute");
        assertNull(event.getNewScreen());
        Screen own = picture();
        assertFalse(LoadingStandIn.withheld(new ScreenEvent.Opening(own, new ReceivingLevelScreen(() -> false, ReceivingLevelScreen.Reason.OTHER))));
        assertTrue(LoadingStandIn.isUp(own), "the screen before stays until the ground is there");
        assertFalse(LoadingStandIn.withheld(new ScreenEvent.Opening(null, picture())), "any other screen is just cancelled");
    }

    /** NetHandlerPlayClient.handleJoinGame and handleRespawn of 1.7.10 and 1.12.2. */
    @Test
    void oldClientsOpenedItOnJoiningAndInAnotherDimension() {
        assertTrue(LoadingStandIn.arrives(true, 500), "another dimension");
        assertTrue(LoadingStandIn.arrives(false, 0), "joining");
        assertFalse(LoadingStandIn.arrives(false, 500), "after a death in the same dimension");
    }
}
