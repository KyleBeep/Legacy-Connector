package org.kylepitcock.legacyconnector.forge;

import com.mojang.logging.LogUtils;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

/**
 * Forge 1.20.1 port: entry point of the runtime mod. Starts empty (Phase 1, docs/port-forge1201/PLAN.md); the NeoForge runtime under
 * src/main/java joins it file by file as each part is ported (see ported-sources.txt).
 */
@Mod(LegacyConnectorForge.MOD_ID)
public final class LegacyConnectorForge {
    public static final String MOD_ID = "legacyconnector";
    private static final Logger LOG = LogUtils.getLogger();

    public LegacyConnectorForge() {
        LOG.info("Legacy Connector (Forge 1.20.1 port) runtime loaded");
        org.kylepitcock.legacyconnector.forge.compat.event.TickEvents.install();
        org.kylepitcock.legacyconnector.forge.compat.capabilities.RegisterCapabilitiesEvent.install();
        org.kylepitcock.legacyconnector.core.network.LegacyNetwork.register();
        org.kylepitcock.legacyconnector.forge.compat.event.BlockDropsEvent.install(
                net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus());
    }
}
