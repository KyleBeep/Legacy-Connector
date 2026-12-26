package org.kylebeep.legacyconnector.mixin;

import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexBuffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** The two halves of the game's immediate draw: one upload for several draws ({@code DrawRun}). */
@Mixin(BufferUploader.class)
public interface BufferUploaderAccess {
    @Invoker("upload")
    static VertexBuffer legacyconnector$upload(MeshData mesh) {
        throw new AssertionError();
    }

    @Invoker("bindImmediateBuffer")
    static void legacyconnector$bind(VertexBuffer buffer) {
        throw new AssertionError();
    }
}
