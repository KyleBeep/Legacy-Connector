package org.kylebeep.legacyconnector.v1_13_2.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.world.level.Level;
import org.junit.jupiter.api.Test;

/** The cells of 1.13's sheet of particles by their pictures (compared pixel by pixel with 1.14.4's files). */
class Particle1132Test {
    /** The two constructors with the type a translated mod class calls them with (the later stages narrow the level only for the game's own class). */
    @Test
    void theConstructorsTakeAnyLevel() throws NoSuchMethodException {
        Particle1132.class.getDeclaredConstructor(Level.class, double.class, double.class, double.class);
        Particle1132.class.getDeclaredConstructor(Level.class, double.class, double.class, double.class, double.class, double.class, double.class);
    }

    @Test
    void theCellsOfTheSheet() {
        assertEquals("generic_0", Particle1132.cellName(0));
        assertEquals("generic_7", Particle1132.cellName(7));
        assertEquals("flame", Particle1132.cellName(48));
        assertEquals("heart", Particle1132.cellName(80));
        assertEquals("effect_3", Particle1132.cellName(131));
        assertEquals("spark_4", Particle1132.cellName(164));
        assertEquals("sga_z", Particle1132.cellName(250));
        assertEquals("generic_0", Particle1132.cellName(255));
    }
}
