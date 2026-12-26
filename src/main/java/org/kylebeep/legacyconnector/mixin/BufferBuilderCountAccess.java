package org.kylebeep.legacyconnector.mixin;

import com.mojang.blaze3d.vertex.BufferBuilder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** How many vertices a builder has begun ({@code DrawRun}: where the geometry of the next render type starts). */
@Mixin(BufferBuilder.class)
public interface BufferBuilderCountAccess {
    @Accessor("vertices")
    int legacyconnector$vertices();
}
