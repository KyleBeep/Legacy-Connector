package legacyconnector.v1_12_2.net.minecraftforge.fml.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class Branding1122Test {
    @Test
    void readsThePacksBrandingFile() {
        assertTrue(Loader.mcc$branding(null).isEmpty());
        var file = new ByteArrayInputStream("fmlbranding=My Pack 1.0\n".getBytes(StandardCharsets.UTF_8));
        assertEquals("My Pack 1.0", Loader.mcc$branding(file).get("fmlbranding"));
    }
}
