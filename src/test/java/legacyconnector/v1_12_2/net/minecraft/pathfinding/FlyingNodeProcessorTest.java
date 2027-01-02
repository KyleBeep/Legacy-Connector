package legacyconnector.v1_12_2.net.minecraft.pathfinding;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import org.junit.jupiter.api.Test;

/** The kinds 1.12.2 gave the air above a block for a flying mob. */
class FlyingNodeProcessorTest {
    @Test
    void airAboveHarmIsHarm() {
        assertEquals(PathNodeType.DAMAGE_FIRE, FlyingNodeProcessor.mcc$over(PathNodeType.LAVA, false));
        assertEquals(PathNodeType.DAMAGE_FIRE, FlyingNodeProcessor.mcc$over(PathNodeType.DAMAGE_FIRE, false));
        assertEquals(PathNodeType.DAMAGE_FIRE, FlyingNodeProcessor.mcc$over(PathNodeType.BLOCKED, true));
        assertEquals(PathNodeType.DAMAGE_CACTUS, FlyingNodeProcessor.mcc$over(PathNodeType.DAMAGE_CACTUS, false));
        assertEquals(PathNodeType.DAMAGE_OTHER, FlyingNodeProcessor.mcc$over(PathNodeType.DAMAGE_OTHER, false));
    }

    @Test
    void airAboveASolidBlockIsAPlaceToStand() {
        assertEquals(PathNodeType.WALKABLE, FlyingNodeProcessor.mcc$over(PathNodeType.BLOCKED, false));
        assertEquals(PathNodeType.OPEN, FlyingNodeProcessor.mcc$over(PathNodeType.WALKABLE, false));
        assertEquals(PathNodeType.OPEN, FlyingNodeProcessor.mcc$over(PathNodeType.WATER, false));
        assertInstanceOf(WalkNodeProcessor.class, new FlyingNodeProcessor());
    }
}
