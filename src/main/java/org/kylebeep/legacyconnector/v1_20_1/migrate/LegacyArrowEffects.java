package org.kylebeep.legacyconnector.v1_20_1.migrate;

import net.minecraft.world.item.ItemStack;

/** What an arrow answers to for the put-back {@code setEffectsFromItem} (ArrowEffectsLegacy1201Mixin). */
public interface LegacyArrowEffects {
    void legacyconnector$effectsFromItem(ItemStack stack);
}
