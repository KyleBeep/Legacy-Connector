package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyArrowEffects;
import org.kylebeep.legacyconnector.v1_20_1.migrate.Round6Compat;
import org.spongepowered.asm.mixin.Mixin;

/**
 * {@code Arrow.setEffectsFromItem(stack)} up to 1.20.4 (1.21.1 reads them in the constructor): put back ({@code E} row of
 * {@code forward/1.20.1/mixin-targets.tsv}) for the hooks of mods; ArrowItemEffectsLegacy1201Mixin calls it where the game did.
 */
@Mixin(value = Arrow.class, priority = 100)
public abstract class ArrowEffectsLegacy1201Mixin implements LegacyArrowEffects {
    public void setEffectsFromItem(ItemStack stack) {
        Round6Compat.arrowEffectsFromItem((Arrow) (Object) this, stack);
    }

    @Override
    public void legacyconnector$effectsFromItem(ItemStack stack) {
        setEffectsFromItem(stack);
    }
}
