package org.kylebeep.legacyconnector.core.host;

import com.google.common.collect.MapMaker;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import org.kylebeep.legacyconnector.core.LegacyMods;

/**
 * The server's own block reach of Forge before 1.12.2 ({@code ItemInWorldManager.blockReachDistance}, 1.9 to 1.11.2's field of
 * {@code PlayerInteractionManager}): how far the server accepts a player's clicks. The client never learned it (it had 4.5 blocks, 5 in creative, and
 * what a mod's own code made of that). The modern block-interaction-range attribute is synced and saved, so a mod that wrote the held weapon's
 * reach into it made the client reach that far with every item, multiplied the factor twice where the mod's client applies it too, and left it in the
 * player's saved data (#941). The number is kept here instead, and only {@code Player.blockInteractionRange} of a server player reads it.
 */
public final class ServerReach {
    /** What the client had outside creative: the modern attribute's default. */
    private static final double CLIENT = 4.5D;
    private static final ResourceLocation CREATIVE = ResourceLocation.withDefaultNamespace("creative_mode_block_range");
    private static final String RESTORED = "legacyconnector_reach_restored";
    /** Weak keys compare by identity: a respawned player, which takes its predecessor's id and so equals it, starts without one, as a new manager did. */
    private static final Map<ServerPlayer, Double> SET = new MapMaker().weakKeys().makeMap();

    private ServerReach() {}

    /** The reach a legacy mod set for this player, or null. */
    public static Double of(ServerPlayer player) {
        return SET.isEmpty() ? null : SET.get(player);
    }

    public static void set(ServerPlayer player, double reach) {
        SET.put(player, Math.max(0.0D, Math.min(reach, 1024.0D)));
    }

    /** The range the server checks a player's clicks with: the game's own, with the legacy number in the place of the client's base reach. */
    public static double range(ServerPlayer player, double game) {
        Double legacy = of(player);
        if (legacy == null) return game;
        AttributeInstance attribute = player.getAttribute(Attributes.BLOCK_INTERACTION_RANGE);
        var creative = attribute == null ? null : attribute.getModifier(CREATIVE);
        return range(game, creative == null ? 0.0D : creative.amount(), legacy);
    }

    static double range(double game, double creative, double legacy) {
        // what other mods add on top stays; a legacy number was the same in creative mode
        return Math.max(0.0D, game - creative - CLIENT + legacy);
    }

    /**
     * Older builds of the layer wrote the legacy number into the attribute's base value, which is saved with the player: put the game's own back,
     * once for each player of a world with 1.7.10 mods.
     */
    public static void onLogin(net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !LegacyMods.hasFamily("1.7.10")) return;
        restore(player.getPersistentData(), player.getAttribute(Attributes.BLOCK_INTERACTION_RANGE));
    }

    static void restore(CompoundTag data, AttributeInstance range) {
        CompoundTag persisted = data.getCompound(Player.PERSISTED_NBT_TAG);
        if (persisted.getBoolean(RESTORED) || range == null) return;
        persisted.putBoolean(RESTORED, true);
        data.put(Player.PERSISTED_NBT_TAG, persisted);
        double own = range.getAttribute().value().getDefaultValue();
        if (range.getBaseValue() == own) return;
        org.slf4j.LoggerFactory.getLogger("LegacyConnector").info("Block reach of a player put back from {} to {} (an old mod's server reach had been saved into it)",
                range.getBaseValue(), own);
        range.setBaseValue(own);
    }
}
