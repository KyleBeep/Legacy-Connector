package legacyconnector.v1_12_2.net.minecraft.client.audio;

import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.item.EntityMinecart;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.init.SoundEvents;
import legacyconnector.v1_12_2.net.minecraft.util.SoundCategory;
import legacyconnector.v1_12_2.net.minecraft.util.math.MathHelper;

/** What the player in a minecart hears of it: silent while it stands, over when the player leaves it. */
public class MovingSoundMinecartRiding extends MovingSound {
    private final EntityPlayer player;
    private final EntityMinecart minecart;

    public MovingSoundMinecartRiding(EntityPlayer playerIn, EntityMinecart minecartIn) {
        super(SoundEvents.ENTITY_MINECART_INSIDE, SoundCategory.NEUTRAL);
        this.player = playerIn;
        this.minecart = minecartIn;
        this.attenuationType = ISound.AttenuationType.NONE;
        this.repeat = true;
        this.repeatDelay = 0;
    }

    @Override
    public void update() {
        Entity riding = player.getRidingEntity();
        boolean same = riding == minecart || riding != null && riding.mcc$entity != null && riding.mcc$entity == minecart.mcc$entity;
        if (Entity.mcc$get$isDead(minecart) || !player.isRiding() || !same) {
            donePlaying = true;
            return;
        }
        double x = Entity.mcc$get$motionX(minecart), z = Entity.mcc$get$motionZ(minecart);
        volume = mcc$volume(MathHelper.sqrt(x * x + z * z));
    }

    static float mcc$volume(float speed) {
        return speed >= 0.01D ? MathHelper.clamp(speed, 0.0F, 1.0F) * 0.75F : 0.0F;
    }
}
