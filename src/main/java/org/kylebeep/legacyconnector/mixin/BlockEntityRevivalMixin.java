package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.level.block.entity.BlockEntity;
import org.kylebeep.legacyconnector.core.drive.BlockEntityRevivals;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The driver's note of a block entity put into the world twice ({@link BlockEntityRevivals}); nothing in a game. */
@Mixin(BlockEntity.class)
public abstract class BlockEntityRevivalMixin {
    @Inject(method = "clearRemoved", at = @At("HEAD"))
    private void legacyconnector$revival(CallbackInfo ci) {
        BlockEntityRevivals.cleared((BlockEntity) (Object) this);
    }
}
