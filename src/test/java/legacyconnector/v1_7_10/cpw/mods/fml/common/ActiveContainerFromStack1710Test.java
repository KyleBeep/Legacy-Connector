package legacyconnector.v1_7_10.cpw.mods.fml.common;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import org.junit.jupiter.api.Test;

class ActiveContainerFromStack1710Test {
    @Test
    void theOwnerOfThePackageThatAsks() {
        var controller = new LoadController();
        assertNull(controller.mcc$fromStack(List.of(new DummyModContainer())));
        var mod = new DummyModContainer() {
            @Override
            public List<String> getOwnedPackages() {
                return List.of(ActiveContainerFromStack1710Test.class.getPackageName());
            }
        };
        assertSame(mod, controller.mcc$fromStack(List.of(new DummyModContainer(), mod)));
    }
}
