package org.kylebeep.legacyconnector.v1_20_1.migrate;

/** What the game mode answers to for the put-back {@code getPickRange} (MultiPlayerGameModePickRangeLegacy1201Mixin). */
public interface LegacyPickRange {
    float legacyconnector$pickRange();

    /** The reach to aim with: {@code asked} by the hooks where they changed the game's {@code plain}, applied to {@code range} in the same proportion. */
    static double reach(double range, float asked, float plain) {
        return asked == plain || plain <= 0 ? range : range * (asked / plain);
    }
}
