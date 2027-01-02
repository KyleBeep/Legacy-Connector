package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_18_2.migrate.LegacyTranslatableComponent1182;

/** An old mod's translatable text takes null, an enum and any other object as its text. */
class TranslationArgsTest {
    private enum Side { LEFT }

    private static Object[] given() {
        return new Object[] {null, Side.LEFT, ResourceLocation.parse("a:b"), 3, true, "s"};
    }

    private static final Object[] SENT = {"null", "LEFT", "a:b", 3, true, "s"};

    @Test
    void theGameTakesWhatIsMadeOfThem() {
        Object[] args = TranslationArgs.sendable(given());
        assertArrayEquals(SENT, args);
        new TranslatableContents("k", null, args); // throws for an argument it does not know
        // an array of a narrower type takes the text too
        assertArrayEquals(new Object[] {"a:b"}, TranslationArgs.sendable(new ResourceLocation[] {ResourceLocation.parse("a:b")}));
    }

    private static Object[] argsOf(net.minecraft.network.chat.Component made) {
        return ((TranslatableContents) made.getContents()).getArgs();
    }

    @Test
    void theShimsTextsOf1710And1122() {
        assertArrayEquals(SENT, argsOf(new legacyconnector.v1_7_10.net.minecraft.util.ChatComponentTranslation("k", given()).mcc$toModern()));
        assertArrayEquals(SENT, argsOf(new legacyconnector.v1_12_2.net.minecraft.util.text.TextComponentTranslation("k", given()).mcc$modern()));
    }

    @Test
    void theTranslatableComponentOfUpTo1182() {
        assertArrayEquals(SENT, new LegacyTranslatableComponent1182("k", given()).getArgs());
    }
}
