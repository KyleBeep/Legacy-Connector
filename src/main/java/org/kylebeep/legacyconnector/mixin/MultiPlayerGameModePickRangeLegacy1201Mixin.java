package org.kylebeep.legacyconnector.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyPickRange;
import org.spongepowered.asm.mixin.Mixin;

/**
 * {@code MultiPlayerGameMode.getPickRange()} up to 1.20.4 (1.21.1 asks the player's interaction range attributes): put back ({@code E} row of
 * {@code forward/1.20.1/mixin-targets.tsv}) for mods that change the reach there; GameRendererPickRangeLegacy1201Mixin aims with their answer.
 */
@Mixin(value = MultiPlayerGameMode.class, priority = 100)
public abstract class MultiPlayerGameModePickRangeLegacy1201Mixin implements LegacyPickRange {
    public float getPickRange() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player == null ? 4.5F : (float) player.blockInteractionRange();
    }

    @Override
    public float legacyconnector$pickRange() {
        return getPickRange();
    }
}
