package org.kylebeep.legacyconnector.core.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** What an old mod writes into the field of the game's framebuffer, as 1.7.10 and 1.12.2 read it. */
class GamePlaceTest {
    private final List<String> told = new ArrayList<>();
    private final GamePlace<String> place = new GamePlace<>(() -> "game", new GamePlace.Use<>() {
        @Override
        public void stand(String framebuffer) {
            told.add(framebuffer + " stands");
        }

        @Override
        public void leave(String framebuffer) {
            told.add(framebuffer + " leaves");
        }
    });

    @Test
    void oneThatIsThereForAWhileStaysTheMods() {
        String game = place.current();
        place.write("view");
        assertEquals("view", place.current());
        assertFalse(place.isGames());
        place.write(game);
        assertEquals("game", place.current());
        assertTrue(place.isGames());
        GamePlace.frame();
        assertEquals(List.of(), told);
    }

    @Test
    void oneThatStaysIsTheScreenFromTheNextFrame() {
        place.write("gun");
        assertEquals(List.of(), told);
        GamePlace.frame();
        GamePlace.frame();
        place.write("gun");
        GamePlace.frame();
        assertEquals("gun", place.current());
        assertEquals(List.of("gun stands"), told);
    }

    @Test
    void theGamesOwnOneIsTakenBack() {
        String game = place.current();
        place.write("gun");
        GamePlace.frame();
        place.write(game);
        assertEquals("game", place.current());
        GamePlace.frame();
        assertEquals(List.of("gun stands", "gun leaves"), told);
    }

    @Test
    void theOneWrittenLastCounts() {
        place.write("first");
        GamePlace.frame();
        place.write("second");
        assertEquals("second", place.current());
        GamePlace.frame();
        assertEquals(List.of("first stands", "first leaves", "second stands"), told);
    }

    @Test
    void nothingWrittenChangesNothing() {
        place.write(null);
        GamePlace.frame();
        assertEquals("game", place.current());
        assertEquals(List.of(), told);
    }
}
