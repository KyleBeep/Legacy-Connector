package org.kylebeep.legacyconnector.v1_19_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.JsonOps;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.SharedConstants;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.RegistrationInfo;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Noises;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_18_2.world.NoiseChunks1182;

/**
 * A generator decoded from a dimension file hands the registries its codec retrieved on to its constructor: the noises to a surface system (which asks
 * for {@code clay_bands_offset} at once) and the biomes to its biome source (which names the ones it listed). Both come from the data being read.
 */
class RetrievedRegistry1192Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.DEDICATED_SERVER);
        if (net.neoforged.fml.loading.LoadingModList.get() == null) {
            net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        }
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    /** The registry a codec's {@code retrieveRegistry} field gives while data is read against {@code lookup}. */
    private static <E> Registry<E> retrieved(ResourceKey<? extends Registry<E>> key, HolderLookup.RegistryLookup<E> lookup) {
        RegistryOps<?> ops = RegistryOps.create(JsonOps.INSTANCE, new RegistryOps.RegistryInfoLookup() {
            @Override
            @SuppressWarnings("unchecked")
            public <T> Optional<RegistryOps.RegistryInfo<T>> lookup(ResourceKey<? extends Registry<? extends T>> asked) {
                if (!asked.equals(key)) return Optional.empty();
                return Optional.of(RegistryOps.RegistryInfo.fromRegistryLookup((HolderLookup.RegistryLookup<T>) lookup));
            }
        });
        return RegistryOps1192.<E>retrieveRegistry(key).codec().parse((RegistryOps<com.google.gson.JsonElement>) ops, new com.google.gson.JsonObject())
                .getOrThrow();
    }

    @Test
    void aSurfaceSystemMadeFromTheRetrievedNoisesFindsTheDataPacksNoises() {
        HolderLookup.RegistryLookup<NormalNoise.NoiseParameters> data = VanillaRegistries.createLookup().lookupOrThrow(Registries.NOISE);
        Registry<NormalNoise.NoiseParameters> noises = retrieved(Registries.NOISE, data);
        assertTrue(noises.asLookup().get(Noises.CLAY_BANDS_OFFSET).isPresent());
        NoiseChunks1182.newSurfaceSystem(noises, Blocks.STONE.defaultBlockState(), 63, 1L, WorldgenRandom.Algorithm.XOROSHIRO);
    }

    @Test
    void anEntryOfTheDataIsNamedByTheRetrievedRegistry() {
        ResourceKey<NormalNoise.NoiseParameters> own = ResourceKey.create(Registries.NOISE, ResourceLocation.fromNamespaceAndPath("walktest", "ripple"));
        NormalNoise.NoiseParameters value = new NormalNoise.NoiseParameters(0, 1.0D);
        MappedRegistry<NormalNoise.NoiseParameters> data = new MappedRegistry<>(Registries.NOISE, com.mojang.serialization.Lifecycle.stable());
        data.register(own, value, RegistrationInfo.BUILT_IN);
        data.freeze();
        Registry<NormalNoise.NoiseParameters> noises = retrieved(Registries.NOISE, data.asLookup());
        assertEquals(own.location(), noises.getKey(value));
        assertEquals(Optional.of(own), noises.getResourceKey(value));
        assertSame(value, noises.holders().findFirst().orElseThrow().value());
        assertEquals(List.of(own.location()), noises.keySet().stream().toList());
    }
}
