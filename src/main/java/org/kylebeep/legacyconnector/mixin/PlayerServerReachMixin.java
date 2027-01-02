package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.kylebeep.legacyconnector.core.host.ServerReach;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A server player's clicks reach as far as an old mod's server said ({@link ServerReach}); the client is not told. */
@Mixin(Player.class)
public abstract class PlayerServerReachMixin {
    @ModifyReturnValue(method = "blockInteractionRange", at = @At("RETURN"))
    private double legacyconnector$serverReach(double range) {
        return (Object) this instanceof ServerPlayer player ? ServerReach.range(player, range) : range;
    }
}
