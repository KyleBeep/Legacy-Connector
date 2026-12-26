package org.kylebeep.legacyconnector.mixin;

import com.mojang.blaze3d.shaders.Uniform;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.nio.FloatBuffer;
import java.nio.IntBuffer;

/**
 * Minecraft up to 1.16 wrote only as many numbers as a shader uniform declares ({@code set(int, int, int, int)} on a one-int uniform, the usual way
 * to set a mode in mods of 1.12.2); 1.21.1 writes them all and throws {@code IndexOutOfBoundsException}, which ended the renderer using the shader.
 * A write wider than the uniform keeps the numbers that fit; any other write is left to the game.
 */
@Mixin(Uniform.class)
public abstract class ShortUniformWriteMixin {
    @Shadow @Final private int count;
    @Shadow @Final private IntBuffer intValues;
    @Shadow @Final private FloatBuffer floatValues;

    @Shadow
    private void markDirty() {}

    private void legacyconnector$fit(CallbackInfo ci, int... values) {
        if (intValues == null || count >= values.length) return;
        for (int i = 0; i < count; i++) intValues.put(i, values[i]);
        markDirty();
        ci.cancel();
    }

    private void legacyconnector$fit(CallbackInfo ci, float... values) {
        if (floatValues == null || count >= values.length) return;
        for (int i = 0; i < count; i++) floatValues.put(i, values[i]);
        markDirty();
        ci.cancel();
    }

    @Inject(method = "set(II)V", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$ints2(int x, int y, CallbackInfo ci) {
        legacyconnector$fit(ci, new int[] {x, y});
    }

    @Inject(method = "set(III)V", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$ints3(int x, int y, int z, CallbackInfo ci) {
        legacyconnector$fit(ci, new int[] {x, y, z});
    }

    @Inject(method = "set(IIII)V", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$ints4(int x, int y, int z, int w, CallbackInfo ci) {
        legacyconnector$fit(ci, new int[] {x, y, z, w});
    }

    @Inject(method = "set(FF)V", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$floats2(float x, float y, CallbackInfo ci) {
        legacyconnector$fit(ci, new float[] {x, y});
    }

    @Inject(method = "set(FFF)V", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$floats3(float x, float y, float z, CallbackInfo ci) {
        legacyconnector$fit(ci, new float[] {x, y, z});
    }

    @Inject(method = "set(FFFF)V", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$floats4(float x, float y, float z, float w, CallbackInfo ci) {
        legacyconnector$fit(ci, new float[] {x, y, z, w});
    }
}
