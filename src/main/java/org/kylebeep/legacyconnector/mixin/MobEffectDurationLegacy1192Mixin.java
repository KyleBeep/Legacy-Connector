package org.kylebeep.legacyconnector.mixin;

import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.StringUtil;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffectUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 1.19.2's {@code MobEffectUtil.formatDuration(effect, factor)} answered a {@code String}; 1.21.1's answers a {@code Component}. The old method is put
 * back for the hooks of mods ({@code E} row of {@code forward/1.20.1/mixin-targets.tsv}: another duration to show, another factor) and the game's
 * text becomes theirs where it differs from what the method answers without them.
 */
@Mixin(value = MobEffectUtil.class, priority = 100)
public abstract class MobEffectDurationLegacy1192Mixin {
    private static String formatDuration(MobEffectInstance effect, float factor) {
        return effect.isInfiniteDuration() ? "**:**" : StringUtil.formatTickDuration(Mth.floor(effect.getDuration() * factor), 20.0F);
    }

    @Inject(method = "formatDuration(Lnet/minecraft/world/effect/MobEffectInstance;FF)Lnet/minecraft/network/chat/Component;", at = @At("RETURN"),
            cancellable = true, require = 0)
    private static void legacyconnector$legacyDuration(MobEffectInstance effect, float factor, float ticksPerSecond,
            CallbackInfoReturnable<Component> cir) {
        String plain = effect.isInfiniteDuration() ? "**:**" : StringUtil.formatTickDuration(Mth.floor(effect.getDuration() * factor), 20.0F);
        String own = formatDuration(effect, factor);
        if (own != null && !own.equals(plain)) cir.setReturnValue(Component.literal(own));
    }
}
