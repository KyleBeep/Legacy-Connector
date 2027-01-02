package org.kylebeep.legacyconnector.v1_6_4.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** {@code Block.blockIndexInTexture} of a vanilla block whose sheet tile is named after its texture, not after the block (#940). */
class VanillaTile147Test {
    /** Planks and sandstone have another name in the sheet than their textures have in later releases: a mod's chair drew the missing texture (#937). */
    @Test
    void theBlockIdGivesTheNumberTheGamesBlockHeld() {
        assertEquals(4, SpriteSheets147.vanillaBlockTile(5)); // planks
        assertEquals(192, SpriteSheets147.vanillaBlockTile(24)); // sandstone
        assertEquals(1, SpriteSheets147.vanillaBlockTile(1));
        assertEquals(224, SpriteSheets147.vanillaBlockTile(112));
        assertEquals(212, SpriteSheets147.vanillaBlockTile(124));
        assertEquals(-1, SpriteSheets147.vanillaBlockTile(0));
        assertEquals(-1, SpriteSheets147.vanillaBlockTile(133));
    }

    @Test
    void theTextureNamesTheTileWhereTheBlockNameDoesNot() {
        assertEquals(36, SpriteSheets147.terrainIndexOf("mossy_cobblestone", "cobblestone_mossy"));
        assertEquals(1, SpriteSheets147.terrainIndexOf("stone", "stone"));
        assertEquals(-1, SpriteSheets147.terrainIndexOf("no_such_block", null));
    }
}
