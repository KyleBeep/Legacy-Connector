package org.kylebeep.legacyconnector.v1_19_2.migrate;

import net.minecraft.world.item.TooltipFlag;

/** What a 1.19.2 or older lambda of {@code TooltipFlag} becomes ({@code forward/1.19.2/lib-lambdas.tsv}): those tooltips had no creative flag. */
public interface TooltipFlag1192 extends TooltipFlag {
    @Override
    default boolean isCreative() {
        return false;
    }
}
