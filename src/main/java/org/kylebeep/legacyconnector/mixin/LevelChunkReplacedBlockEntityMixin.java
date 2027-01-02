package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Up to 1.16 a block entity that replaced another was validated after the old one was invalidated. 1.21.1 validates the new one first: a mod that keeps
 * something by position (Refined Storage's networks and nodes) had the old one's removal take away what the new one had just registered. A mod's block
 * entity is validated again once the old one is gone.
 */
@Mixin(LevelChunk.class)
public abstract class LevelChunkReplacedBlockEntityMixin {
    @WrapOperation(method = "setBlockEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/entity/BlockEntity;setRemoved()V"))
    private void legacyconnector$oldFirst(BlockEntity old, Operation<Void> original, @Local(argsOnly = true) BlockEntity added) {
        original.call(old);
        if (!added.getClass().getName().startsWith("net.minecraft.")) added.clearRemoved();
    }
}
