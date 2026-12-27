package legacyconnector.v1_12_2.net.minecraftforge.event.terraingen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/** The questions a biome's class asked besides its decorator came with Forge of 1.10. */
class DecorateAgain1122Test {
    @Test
    void modsFor18And19DoNotHearThem() {
        for (String version : List.of("1.8", "1.8.8", "1.8.9", "1.9", "1.9.2", "1.9.4")) assertEquals(false, DecorateBiomeEvent.Decorate.mcc$askedAgain(version), version);
        for (String version : List.of("", "1.10", "1.10.2", "1.11.2", "1.12.2")) assertTrue(DecorateBiomeEvent.Decorate.mcc$askedAgain(version), version);
    }

    @Test
    void theDecoratorsOwnQuestionReachesEveryone() {
        var event = new DecorateBiomeEvent.Decorate(null, null, (legacyconnector.v1_12_2.net.minecraft.util.math.ChunkPos) null, null, DecorateBiomeEvent.Decorate.EventType.TREE);
        assertTrue(event.mcc$reaches(DecorateAgain1122Test.class));
    }
}
