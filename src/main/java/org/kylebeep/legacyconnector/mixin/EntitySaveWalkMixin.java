package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.level.entity.EntityAccess;
import net.minecraft.world.level.entity.EntitySection;
import net.minecraft.world.level.entity.PersistentEntitySectionManager;
import org.kylebeep.legacyconnector.core.SaveWalk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Stream;

/** Saving (and unloading) the entities of a chunk survives a mod that moves, adds or removes entities from its save code ({@link SaveWalk}). */
@Mixin(PersistentEntitySectionManager.class)
public abstract class EntitySaveWalkMixin<T extends EntityAccess> {
    @WrapMethod(method = "storeChunkSections")
    private boolean legacyconnector$holdMoves(long chunk, Consumer<T> then, Operation<Boolean> original) {
        return SaveWalk.holding(() -> original.call(chunk, then));
    }

    /** In place of the game's {@code flatMap}, which asks {@code shouldBeSaved} while it walks the section's own list. */
    @WrapOperation(method = "storeChunkSections", at = @At(value = "INVOKE",
            target = "Ljava/util/stream/Stream;flatMap(Ljava/util/function/Function;)Ljava/util/stream/Stream;"))
    private Stream<T> legacyconnector$walkACopy(Stream<EntitySection<T>> sections, Function<?, ?> mapper, Operation<Stream<T>> original) {
        return SaveWalk.entities(sections, EntitySection::getEntities, EntityAccess::shouldBeSaved);
    }
}
