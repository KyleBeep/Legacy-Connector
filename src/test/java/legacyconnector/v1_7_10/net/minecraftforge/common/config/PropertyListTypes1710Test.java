package legacyconnector.v1_7_10.net.minecraftforge.common.config;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PropertyListTypes1710Test {
    @Test
    void aSingleValueIsNoList() {
        var number = new Property("n", "3", Property.Type.INTEGER);
        assertFalse(number.isBooleanList());
        assertFalse(number.isIntList());
        assertFalse(number.isDoubleList());
        assertFalse(new Property("b", "true", Property.Type.BOOLEAN).isBooleanList());
    }

    @Test
    void aListAnswersForItsOwnType() {
        var flags = new Property("f", new String[] {"true", "False"}, Property.Type.BOOLEAN);
        assertTrue(flags.isBooleanList());
        assertFalse(flags.isIntList());
        var numbers = new Property("n", new String[] {"1", "2"}, Property.Type.INTEGER);
        assertTrue(numbers.isIntList());
        assertFalse(numbers.isDoubleList());
        assertFalse(new Property("s", new String[] {"1"}, Property.Type.STRING).isIntList());
    }
}
