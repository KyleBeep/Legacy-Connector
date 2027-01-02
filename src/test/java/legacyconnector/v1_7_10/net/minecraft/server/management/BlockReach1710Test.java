package legacyconnector.v1_7_10.net.minecraft.server.management;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.GameType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.AServerPlayer;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.core.host.ServerReach;

/**
 * Forge 1.7.10's {@code blockReachDistance}: a field of the server, 5.0, that answers what was written into it and that no client learns of (#941:
 * written into the synced attribute it reached the client, for every item, and stayed in the player's save).
 */
class BlockReach1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.living();
    }

    private static ServerPlayer player(GameType mode) throws ReflectiveOperationException {
        var player = AServerPlayer.of(BlocksLevel.of(Map.of()), mode);
        Allocated.set(player, LivingEntity.class, "attributes", new AttributeMap(AttributeSupplier.builder().add(Attributes.BLOCK_INTERACTION_RANGE).build()));
        return player;
    }

    private static ItemInWorldManager manager(ServerPlayer player) throws ReflectiveOperationException {
        var manager = Allocated.of(ItemInWorldManager.class);
        Allocated.set(manager, ItemInWorldManager.class, "mcc$own", player);
        return manager;
    }

    @Test
    void theReachAnswersWhatWasSetAndTheClientsAttributeStays() throws ReflectiveOperationException {
        var player = player(GameType.SURVIVAL);
        var range = player.getAttribute(Attributes.BLOCK_INTERACTION_RANGE);
        double plain = range.getValue();
        var manager = manager(player);
        assertEquals(5.0, manager.getBlockReachDistance());
        assertEquals(plain, ServerReach.range(player, range.getValue()), "nothing set: the game's own");
        // a pike of twice the reach, as its mod's server handler sets it before each click, then the bare hand
        manager.setBlockReachDistance(10.0);
        assertEquals(10.0, manager.getBlockReachDistance());
        assertEquals(plain, range.getValue());
        assertEquals(plain, range.getBaseValue());
        assertEquals(10.0, ServerReach.range(player, range.getValue()));
        manager.setBlockReachDistance(5.0);
        assertEquals(5.0, ServerReach.range(player, range.getValue()));
    }

    @Test
    void creativeAndOtherModsModifiers() throws ReflectiveOperationException {
        var player = player(GameType.CREATIVE);
        var range = player.getAttribute(Attributes.BLOCK_INTERACTION_RANGE);
        // the half block the game gives a creative player is no part of the legacy number
        range.addTransientModifier(new AttributeModifier(ResourceLocation.withDefaultNamespace("creative_mode_block_range"), 0.5, AttributeModifier.Operation.ADD_VALUE));
        var manager = manager(player);
        manager.setBlockReachDistance(manager.getBlockReachDistance() + 3.5);
        assertEquals(8.5, manager.getBlockReachDistance());
        assertEquals(8.5, ServerReach.range(player, range.getValue()));
        range.addTransientModifier(new AttributeModifier(ResourceLocation.parse("test:long_arms"), 2.0, AttributeModifier.Operation.ADD_VALUE));
        assertEquals(10.5, ServerReach.range(player, range.getValue()), "beside another mod's modifier");
    }

    @Test
    void aNewPlayerStartsWithoutIt() throws ReflectiveOperationException {
        var old = player(GameType.SURVIVAL);
        manager(old).setBlockReachDistance(10.0);
        assertEquals(5.0, manager(player(GameType.SURVIVAL)).getBlockReachDistance());
    }
}
