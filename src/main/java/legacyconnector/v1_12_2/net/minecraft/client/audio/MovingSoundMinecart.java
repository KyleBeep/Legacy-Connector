package legacyconnector.v1_12_2.net.minecraft.client.audio;

import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.item.EntityMinecart;
import legacyconnector.v1_12_2.net.minecraft.init.SoundEvents;
import legacyconnector.v1_12_2.net.minecraft.util.SoundCategory;
import legacyconnector.v1_12_2.net.minecraft.util.math.MathHelper;

/** The rolling sound of a minecart: follows the cart, louder the faster it goes, over when the cart is gone. */
public class MovingSoundMinecart extends MovingSound {
    private final EntityMinecart minecart;

    public MovingSoundMinecart(EntityMinecart minecartIn) {
        super(SoundEvents.ENTITY_MINECART_RIDING, SoundCategory.NEUTRAL);
        this.minecart = minecartIn;
        this.repeat = true;
        this.repeatDelay = 0;
    }

    @Override
    public void update() {
        if (Entity.mcc$get$isDead(minecart)) {
            donePlaying = true;
            return;
        }
        xPosF = (float) Entity.mcc$get$posX(minecart);
        yPosF = (float) Entity.mcc$get$posY(minecart);
        zPosF = (float) Entity.mcc$get$posZ(minecart);
        double x = Entity.mcc$get$motionX(minecart), z = Entity.mcc$get$motionZ(minecart);
        volume = mcc$volume(MathHelper.sqrt(x * x + z * z));
    }

    static float mcc$volume(float speed) {
        return speed >= 0.01D ? MathHelper.clamp(speed, 0.0F, 0.5F) * 0.7F : 0.0F;
    }
}
