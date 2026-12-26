package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.function.BooleanSupplier;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.thread.BlockableEventLoop;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import org.kylebeep.legacyconnector.core.UnloadingChunk;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A hosted tile entity that is written with its chunk finds that chunk instead of loading it again ({@link UnloadingChunk}). */
@Mixin(ServerChunkCache.class)
public abstract class ServerChunkCacheUnloadingMixin {
    @Shadow
    @Final
    public ServerLevel level;

    @Inject(method = "getChunk(IILnet/minecraft/world/level/chunk/status/ChunkStatus;Z)Lnet/minecraft/world/level/chunk/ChunkAccess;", at = @At("HEAD"),
            cancellable = true, require = 0)
    private void legacyconnector$stillThere(int x, int z, ChunkStatus status, boolean load, CallbackInfoReturnable<ChunkAccess> cir) {
        if (UnloadingChunk.writing() && status == ChunkStatus.FULL && UnloadingChunk.at(this.level, ChunkPos.asLong(x, z)) instanceof LevelChunk chunk) cir.setReturnValue(chunk);
    }

    @Inject(method = "getChunkNow", at = @At("HEAD"), cancellable = true, require = 0)
    private void legacyconnector$stillThereNow(int x, int z, CallbackInfoReturnable<LevelChunk> cir) {
        if (UnloadingChunk.writing() && UnloadingChunk.at(this.level, ChunkPos.asLong(x, z)) instanceof LevelChunk chunk) cir.setReturnValue(chunk);
    }

    @Inject(method = "hasChunk", at = @At("HEAD"), cancellable = true, require = 0)
    private void legacyconnector$isStillThere(int x, int z, CallbackInfoReturnable<Boolean> cir) {
        if (UnloadingChunk.writing() && UnloadingChunk.at(this.level, ChunkPos.asLong(x, z)) != null) cir.setReturnValue(true);
    }

    /** While the server waits for another chunk, tasks of others run that did not ask as this tile entity. */
    @WrapOperation(method = "getChunk(IILnet/minecraft/world/level/chunk/status/ChunkStatus;Z)Lnet/minecraft/world/level/chunk/ChunkAccess;", require = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerChunkCache$MainThreadExecutor;managedBlock(Ljava/util/function/BooleanSupplier;)V"))
    private void legacyconnector$others(@Coerce BlockableEventLoop<?> tasks, BooleanSupplier done, Operation<Void> original) {
        if (UnloadingChunk.writing()) UnloadingChunk.asking(false, () -> original.call(tasks, done));
        else original.call(tasks, done);
    }
}
