package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ChargedProjectiles;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * 1.19.2's {@code CrossbowItem.getShootingPower(stack)}: 1.21.1 asks it of the loaded projectiles alone, so a mod's hook that makes a crossbow shoot
 * faster (an enchantment on the stack) has nothing to hook. The old method is put back ({@code E} row of {@code forward/1.20.1/mixin-targets.tsv}) and a
 * player's shot takes its answer where a hook changed it.
 */
@Mixin(value = CrossbowItem.class, priority = 100)
public abstract class CrossbowShootingPowerLegacy1192Mixin {
    private static float getShootingPower(ItemStack stack) {
        ChargedProjectiles loaded = stack.getOrDefault(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY);
        return loaded.contains(Items.FIREWORK_ROCKET) ? 1.6F : 3.15F;
    }

    /** 1.19.2's question of a loaded crossbow, which the same hooks ask. */
    private static boolean containsChargedProjectile(ItemStack stack, Item ammo) {
        return stack.getOrDefault(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY).contains(ammo);
    }

    @ModifyExpressionValue(method = "use", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/CrossbowItem;getShootingPower(Lnet/minecraft/world/item/component/ChargedProjectiles;)F"), require = 0)
    private float legacyconnector$legacyShootingPower(float power, @Local ItemStack stack) {
        ChargedProjectiles loaded = stack.getOrDefault(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY);
        float plain = loaded.contains(Items.FIREWORK_ROCKET) ? 1.6F : 3.15F;
        float own = getShootingPower(stack);
        return own == plain ? power : own;
    }
}
