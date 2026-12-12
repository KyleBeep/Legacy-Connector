package org.kylepitcock.legacyconnector.v1_12_2.bridge;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTBase;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraft.world.chunk.Chunk;
import legacyconnector.v1_12_2.net.minecraftforge.common.MinecraftForge;
import legacyconnector.v1_12_2.net.minecraftforge.common.capabilities.Capability;
import legacyconnector.v1_12_2.net.minecraftforge.common.capabilities.ICapabilityProvider;
import legacyconnector.v1_12_2.net.minecraftforge.common.util.INBTSerializable;
import legacyconnector.v1_12_2.net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.eventbus.api.IEventBus;
import org.slf4j.LoggerFactory;

/** Forge providers belong to the native chunk. Legacy chunk views are short lived. */
public final class ChunkCapabilities1122 {
    // shortcut: only LevelChunks get the saved provider (Forge attaches nothing to proto chunks); others keep an unsaved Data
    private static final Map<ChunkAccess, Data> DATA = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());
    private static final Set<String> REPORTED = ConcurrentHashMap.newKeySet();

    private ChunkCapabilities1122() {}

    public static void register(IEventBus modBus) {
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addGenericListener(LevelChunk.class,
                (net.minecraftforge.event.AttachCapabilitiesEvent<LevelChunk> e) -> {
                    Data data = new Data();
                    DATA.put(e.getObject(), data);
                    e.addCapability(new net.minecraft.resources.ResourceLocation("legacyconnector", "forge_chunk_capabilities_1122"), new Saved(data));
                });
    }

    private static Data data(ChunkAccess chunk) {
        return DATA.computeIfAbsent(chunk, c -> new Data());
    }

    public static boolean listened() {
        return MinecraftForge.EVENT_BUS.mcc$hasListeners(AttachCapabilitiesEvent.class);
    }

    public static Data attach(Chunk view) {
        var chunk = view.mcc$access();
        if (chunk == null || !listened()) return null;
        var data = data(chunk);
        data.attach(view);
        return data;
    }

    /** The client wrapper is transient and owned by the native chunk, avoiding a global retention cycle. */
    public static Chunk clientView(net.minecraft.world.level.chunk.ChunkAccess chunk, java.util.function.Supplier<Chunk> factory) {
        return data(chunk).clientView(factory);
    }

    private static void failed(String operation, ResourceLocation key, Throwable problem) {
        if (REPORTED.add(operation + key))
            LoggerFactory.getLogger("LegacyConnector/ChunkCapabilities").warn("1.12.2 chunk provider {} failed to {}", key, operation, problem);
    }

    public static final class Data {
        private CompoundTag saved = new CompoundTag();
        private Map<ResourceLocation, ICapabilityProvider> providers;
        private Chunk clientView; // not serialized

        private synchronized Chunk clientView(java.util.function.Supplier<Chunk> factory) {
            if (clientView == null) clientView = factory.get();
            return clientView;
        }

        private synchronized void attach(Chunk view) {
            if (providers != null) return;
            providers = Map.of(); // A listener may look up its own chunk while attaching.
            var event = new AttachCapabilitiesEvent<>(Chunk.class, view);
            MinecraftForge.EVENT_BUS.post(event);
            providers = event.getCapabilities();
            for (var entry : providers.entrySet()) {
                var tag = saved.get(entry.getKey().toString());
                if (tag == null || !(entry.getValue() instanceof INBTSerializable<?> serializable)) continue;
                try {
                    restore(serializable, NBTBase.mcc$wrap(tag.copy(), null));
                } catch (RuntimeException | LinkageError ex) {
                    failed("read", entry.getKey(), ex);
                }
            }
        }

        @SuppressWarnings("unchecked")
        private static void restore(INBTSerializable<?> provider, NBTBase tag) {
            ((INBTSerializable<NBTBase>) provider).deserializeNBT(tag);
        }

        public <T> T get(Capability<T> capability, EnumFacing side) {
            for (var entry : providers.entrySet()) {
                try {
                    T value = entry.getValue().getCapability(capability, side);
                    if (value != null) return value;
                } catch (RuntimeException | LinkageError ex) {
                    failed("query", entry.getKey(), ex);
                }
            }
            return null;
        }

        public boolean has(Capability<?> capability, EnumFacing side) {
            for (var entry : providers.entrySet()) {
                try {
                    if (entry.getValue().hasCapability(capability, side)) return true;
                } catch (RuntimeException | LinkageError ex) {
                    failed("query", entry.getKey(), ex);
                }
            }
            return false;
        }

        private synchronized CompoundTag save() {
            var tag = saved.copy();
            if (providers != null) for (var entry : providers.entrySet()) {
                if (!(entry.getValue() instanceof INBTSerializable<?> serializable)) continue;
                try {
                    var value = serializable.serializeNBT();
                    if (value != null) tag.put(entry.getKey().toString(), value.mcc$modern().copy());
                } catch (RuntimeException | LinkageError ex) {
                    failed("write", entry.getKey(), ex);
                }
            }
            saved = tag;
            return tag.isEmpty() ? null : tag;
        }
    }

    private record Saved(Data data) implements ICapabilitySerializable<CompoundTag> {
        @Override public <T> LazyOptional<T> getCapability(net.minecraftforge.common.capabilities.Capability<T> cap, Direction side) {
            return LazyOptional.empty();
        }

        @Override public CompoundTag serializeNBT() {
            CompoundTag tag = data.save();
            return tag == null ? new CompoundTag() : tag;
        }

        @Override public void deserializeNBT(CompoundTag tag) {
            data.saved = tag.copy();
        }
    }
}
