package legacyconnector.v1_12_2.net.minecraftforge.fml.common;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import org.junit.jupiter.api.Test;

class ActiveContainerFromStackTest {
    @Test
    void theOwnerOfThePackageThatAsks() {
        var controller = new LoadController(null);
        assertNull(controller.mcc$fromStack());
        var mod = new DummyModContainer() {
            @Override
            public Object getMod() {
                return this;
            }

            @Override
            public List<String> getOwnedPackages() {
                return List.of(ActiveContainerFromStackTest.class.getPackageName());
            }
        };
        controller.mcc$buildPackageOwners(List.of(mod));
        assertSame(mod, controller.mcc$fromStack());
    }
}
