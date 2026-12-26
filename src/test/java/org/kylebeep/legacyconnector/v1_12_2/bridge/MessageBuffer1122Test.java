package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

import io.netty.buffer.ByteBuf;
import legacyconnector.v1_12_2.net.minecraft.network.PacketBuffer;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import legacyconnector.v1_12_2.net.minecraftforge.fml.relauncher.Side;
import org.junit.jupiter.api.Test;

class MessageBuffer1122Test {
    public static final class Casting implements IMessage {
        @Override
        public void fromBytes(ByteBuf buf) {}

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeInt(7);
            ((PacketBuffer) buf).writeVarInt(300);
        }
    }

    /** Forge's codec gave messages a PacketBuffer: Refined Storage writes its screens' values with a cast. */
    @Test
    void aMessageMayCastItsBuffer() {
        var channel = new NetworkBridge1122.Channel("test");
        channel.register(3, Casting.class, (message, context) -> null, Side.CLIENT);
        assertArrayEquals(new byte[] {0, 0, 0, 7, (byte) 0xAC, 2}, channel.encode(new Casting()).data());
    }
}
