package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.entity.EntityAccess;
import net.minecraft.world.level.entity.EntityInLevelCallback;
import org.kylebeep.legacyconnector.core.SaveWalk;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A move made while the entities of a chunk are saved reaches the entity sections when the save is over ({@link SaveWalk}). */
@Mixin(targets = "net.minecraft.world.level.entity.PersistentEntitySectionManager$Callback")
public abstract class EntitySaveWalkMoveMixin {
    @Shadow
    @Final
    private EntityAccess entity;

    @Inject(method = "onMove", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$afterTheSave(CallbackInfo ci) {
        EntityInLevelCallback self = (EntityInLevelCallback) (Object) this;
        EntityAccess moved = this.entity;
        // a removed one has left its section already and must not be put into another
        if (SaveWalk.hold(self, () -> {
            if (!(moved instanceof Entity e && e.isRemoved())) self.onMove();
        })) ci.cancel();
    }
}
