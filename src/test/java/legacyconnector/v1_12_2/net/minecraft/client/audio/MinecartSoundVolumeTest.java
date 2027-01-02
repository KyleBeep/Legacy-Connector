package legacyconnector.v1_12_2.net.minecraft.client.audio;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** How loud 1.12.2 played a minecart at a speed. */
class MinecartSoundVolumeTest {
    @Test
    void fromOutside() {
        assertEquals(0.0F, MovingSoundMinecart.mcc$volume(0.005F));
        assertEquals(0.14F, MovingSoundMinecart.mcc$volume(0.2F), 1.0E-6F);
        assertEquals(0.35F, MovingSoundMinecart.mcc$volume(2.0F), 1.0E-6F);
    }

    @Test
    void fromInside() {
        assertEquals(0.0F, MovingSoundMinecartRiding.mcc$volume(0.005F));
        assertEquals(0.3F, MovingSoundMinecartRiding.mcc$volume(0.4F), 1.0E-6F);
        assertEquals(0.75F, MovingSoundMinecartRiding.mcc$volume(2.0F), 1.0E-6F);
    }
}
