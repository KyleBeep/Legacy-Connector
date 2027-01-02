package legacyconnector.v1_12_2.net.minecraft.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class AgeableSize1122Test {
    @Test
    void aLaterSizeWaitsForTheNextScale() throws ReflectiveOperationException {
        var field = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        field.setAccessible(true);
        var animal = (Animal) ((sun.misc.Unsafe) field.get(null)).allocateInstance(Animal.class);
        animal.setSize(1.0F, 2.0F);
        assertEquals(1.0F, Entity.mcc$get$width(animal));
        assertEquals(2.0F, Entity.mcc$get$height(animal));
        animal.setSize(3.0F, 4.0F);
        assertEquals(1.0F, Entity.mcc$get$width(animal));
        animal.setScale(0.5F);
        assertEquals(1.5F, Entity.mcc$get$width(animal));
        assertEquals(2.0F, Entity.mcc$get$height(animal));
    }

    private static final class Animal extends EntityAgeable {
        private Animal() {
            super((legacyconnector.v1_12_2.net.minecraft.world.World) null);
        }

        @Override
        public EntityAgeable createChild(EntityAgeable ageable) {
            return null;
        }
    }
}
