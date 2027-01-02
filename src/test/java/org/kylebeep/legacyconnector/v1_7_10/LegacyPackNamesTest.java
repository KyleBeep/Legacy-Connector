package org.kylebeep.legacyconnector.v1_7_10;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

/** Files of a hero pack whose names have capitals: the whole sounds.json was dropped and the thrusters' flames were the missing texture (#151). */
class LegacyPackNamesTest {
    private static String sounds(String json, String namespace) {
        return new String(LegacyModPacks.convertSounds(json.getBytes(StandardCharsets.UTF_8), namespace), StandardCharsets.UTF_8);
    }

    @Test
    void oneNameWithCapitalsDoesNotCostThePackItsSounds() {
        String out = sounds("{\"snareOh.tentacles\":{\"category\":\"player\",\"sounds\":[\"suits/AbominationBoneArmor\",{\"name\":\"pw:lugerGun\",\"stream\":true}]},"
                + "\"plain\":{\"sounds\":[\"suits/plain\"]}}", "pt");
        assertEquals(JsonParser.parseString("{\"snareoh.tentacles\":{\"sounds\":[\"pt:suits/abominationbonearmor\",{\"name\":\"pw:lugergun\",\"stream\":true}]},"
                + "\"plain\":{\"sounds\":[\"pt:suits/plain\"]}}"), JsonParser.parseString(out));
        assertEquals("sounds/suits/AbominationBoneArmor.ogg", LegacyPackNames.original("pt", "sounds/suits/abominationbonearmor.ogg"));
        assertEquals("sounds/lugerGun.ogg", LegacyPackNames.original("pw", "sounds/lugergun.ogg"));
        assertNull(LegacyPackNames.original("pt", "sounds/suits/plain.ogg"), "a clean name is asked for as it is");
    }

    @Test
    void anIconAndItsAnimationAreFoundUnderThePacksOwnName() {
        LegacyPackNames.remember("pi", "textures/icons/is_boosters_0.png", "textures/icons/IS_boosters_0.png");
        assertEquals("textures/icons/IS_boosters_0.png", LegacyPackNames.original("pi", "textures/icons/is_boosters_0.png"));
        assertEquals("textures/icons/IS_boosters_0.png.mcmeta", LegacyPackNames.original("pi", "textures/icons/is_boosters_0.png.mcmeta"));
        assertNull(LegacyPackNames.original("other", "textures/icons/is_boosters_0.png"));
    }

    @Test
    void aModsAtlasKnowsTheFileOfItsIcon() {
        var atlas = new legacyconnector.v1_7_10.net.minecraft.client.renderer.texture.TextureMap(151151, "textures/icons");
        atlas.registerIcon("pi:IS_flame_0");
        assertEquals("textures/icons/IS_flame_0.png",
                legacyconnector.v1_7_10.net.minecraft.client.renderer.texture.TextureMap.mcc$spriteFiles().get("pi:icons/is_flame_0"));
    }

    @Test
    void aCommaTooManyDoesNotCostAnAnimationItsTexture() {
        byte[] out = LegacyPackNames.mcmeta("{\"animation\":{\"frames\":[{\"index\":0,\"time\":100},1,\n]}}".getBytes(StandardCharsets.UTF_8));
        assertEquals("{\"animation\":{\"frames\":[{\"index\":0,\"time\":100},1]}}", new String(out, StandardCharsets.UTF_8));
    }
}
