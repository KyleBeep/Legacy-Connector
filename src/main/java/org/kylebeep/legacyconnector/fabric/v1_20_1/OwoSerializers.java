package org.kylebeep.legacyconnector.fabric.v1_20_1;

import io.netty.buffer.Unpooled;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamDecoder;
import net.minecraft.network.codec.StreamEncoder;
import net.minecraft.resources.ResourceLocation;

/**
 * owo-lib up to 0.11's {@code PacketBufSerializer.register(type, writer, reader)}: one global registry of how a type goes into a packet, used by every
 * channel. owo-lib for 1.21.1 writes with {@code Endec}s, which each channel looks up in a builder of its own, so a registration is put into the shared
 * builder, into every channel there is and into every channel the mod creates later. owo-lib is reached by reflection: the layer has no dependency on it.
 */
public final class OwoSerializers {
    /** The type's endec, by type, in the order registered. */
    private static final Map<Class<?>, Object> ENDECS = new LinkedHashMap<>();

    private OwoSerializers() {}

    public static synchronized <T> void register(Class<T> type, StreamEncoder<FriendlyByteBuf, T> writer, StreamDecoder<FriendlyByteBuf, T> reader) {
        try {
            ClassLoader loader = type.getClassLoader() != null ? type.getClassLoader() : OwoSerializers.class.getClassLoader();
            Object bytes = owo(loader, "io.wispforest.owo.serialization.endec.MinecraftEndecs").getField("PACKET_BYTE_BUF").get(null);
            Function<FriendlyByteBuf, T> read = reader::decode;
            Function<T, FriendlyByteBuf> written = value -> {
                FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
                writer.encode(buffer, value);
                return buffer;
            };
            Object endec = owo(loader, "io.wispforest.endec.Endec").getMethod("xmap", Function.class, Function.class).invoke(bytes, read, written);
            ENDECS.put(type, endec);
            Class<?> builders = owo(loader, "io.wispforest.endec.impl.ReflectiveEndecBuilder");
            add(builders.getField("SHARED_INSTANCE").get(null), type, endec);
            Field channels = owo(loader, "io.wispforest.owo.network.OwoNetChannel").getDeclaredField("REGISTERED_CHANNELS");
            channels.setAccessible(true);
            for (Object channel : ((Map<?, ?>) channels.get(null)).values()) add(builder(channel), type, endec);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot register the packet serializer of " + type.getName() + " with owo-lib", e);
        }
    }

    public static Object create(ResourceLocation id) {
        return channel("create", id);
    }

    public static Object createOptional(ResourceLocation id) {
        return channel("createOptional", id);
    }

    private static synchronized Object channel(String factory, ResourceLocation id) {
        try {
            ClassLoader loader = OwoSerializers.class.getClassLoader();
            Object channel = owo(loader, "io.wispforest.owo.network.OwoNetChannel").getMethod(factory, ResourceLocation.class).invoke(null, id);
            for (var registered : ENDECS.entrySet()) add(builder(channel), registered.getKey(), registered.getValue());
            return channel;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot create the owo-lib channel " + id, e);
        }
    }

    private static Class<?> owo(ClassLoader loader, String name) throws ClassNotFoundException {
        return Class.forName(name, true, loader);
    }

    private static Object builder(Object channel) throws ReflectiveOperationException {
        return channel.getClass().getMethod("builder").invoke(channel);
    }

    private static void add(Object builder, Class<?> type, Object endec) throws ReflectiveOperationException {
        for (Method m : builder.getClass().getMethods()) {
            if (m.getName().equals("register") && m.getParameterCount() == 2 && m.getParameterTypes()[1] == Class.class) {
                try {
                    m.invoke(builder, endec, type);
                } catch (java.lang.reflect.InvocationTargetException e) {
                    // the builder has this type already (the shared one behind two channels): the first registration stays
                    if (!(e.getCause() instanceof IllegalStateException)) throw e;
                }
                return;
            }
        }
        throw new NoSuchMethodException("ReflectiveEndecBuilder.register(Endec, Class)");
    }
}
