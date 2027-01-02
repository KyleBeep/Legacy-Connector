package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.ItemStack;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyArrowEffects;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A shot arrow takes its item's effects through the put-back {@code setEffectsFromItem}, as 1.20.1's {@code createArrow} did. */
@Mixin(ArrowItem.class)
public abstract class ArrowItemEffectsLegacy1201Mixin {
    @ModifyReturnValue(method = "createArrow", at = @At("RETURN"), require = 0)
    private AbstractArrow legacyconnector$effectsFromItem(AbstractArrow arrow, net.minecraft.world.level.Level level, ItemStack ammo) {
        if (arrow instanceof LegacyArrowEffects effects) effects.legacyconnector$effectsFromItem(ammo);
        return arrow;
    }
}
