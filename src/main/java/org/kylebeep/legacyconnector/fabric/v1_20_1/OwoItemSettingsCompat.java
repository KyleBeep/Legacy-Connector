package org.kylebeep.legacyconnector.fabric.v1_20_1;

import net.fabricmc.fabric.api.item.v1.EquipmentSlotProvider;
import net.fabricmc.fabric.impl.item.FabricItemInternals;
import net.minecraft.world.item.Item;

/** {@code OwoItemSettings.equipmentSlot}, gone with owo-lib for 1.21.1: Fabric API keeps the setting for any item's settings. */
public final class OwoItemSettingsCompat {
    private OwoItemSettingsCompat() {}

    public static Item.Properties equipmentSlot(Item.Properties settings, EquipmentSlotProvider provider) {
        FabricItemInternals.computeExtraData(settings).equipmentSlot(provider);
        return settings;
    }
}
