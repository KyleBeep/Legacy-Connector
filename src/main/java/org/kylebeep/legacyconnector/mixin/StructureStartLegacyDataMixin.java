package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import org.kylebeep.legacyconnector.core.worldgen.LegacyFeatureGuard;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/**
 * A hosted old mod's structure may be vanilla classes only (jigsaw pieces, templates with mobs saved in them): what placing it creates is still the
 * mod's ({@link LegacyFeatureGuard#forData}).
 */
@Mixin(StructureStart.class)
public abstract class StructureStartLegacyDataMixin {
    @Shadow @Final private Structure structure;

    @WrapMethod(method = "placeInChunk")
    private void legacyconnector$asItsMods(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
            BoundingBox box, ChunkPos chunk, Operation<Void> original) {
        ResourceLocation key = level.registryAccess().registryOrThrow(Registries.STRUCTURE).getKey(structure);
        LegacyFeatureGuard.forData(key == null ? null : key.getNamespace(),
                () -> original.call(level, structures, generator, random, box, chunk));
    }
}
