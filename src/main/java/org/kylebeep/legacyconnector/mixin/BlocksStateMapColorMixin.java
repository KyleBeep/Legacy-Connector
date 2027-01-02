package org.kylebeep.legacyconnector.mixin;

import java.util.function.Function;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Vanilla's map colour of a waterlogged block also answers a state without that property. A block that copies a vanilla block's properties takes
 * the colour function along: 1.20.2 made the barrier waterloggable, so an old mod's block copying it failed in its own state definition
 * ("Cannot get property waterlogged as it does not exist").
 */
@Mixin(Blocks.class)
public abstract class BlocksStateMapColorMixin {
    @Inject(method = "waterloggedMapColor", at = @At("HEAD"), cancellable = true)
    private static void legacyconnector$withoutTheProperty(MapColor dry, CallbackInfoReturnable<Function<BlockState, MapColor>> cir) {
        cir.setReturnValue(org.kylebeep.legacyconnector.core.WaterloggedMapColor.of(dry));
    }
}
