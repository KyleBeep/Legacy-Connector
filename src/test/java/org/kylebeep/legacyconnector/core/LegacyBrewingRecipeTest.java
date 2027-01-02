package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.SharedConstants;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionBrewing;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.brewing.RegisterBrewingRecipesEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.fabric.v1_20_1.LegacyBrewingRecipeRegistry;

class LegacyBrewingRecipeTest {
    @BeforeAll
    static void boot() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void aRecipeRegisteredAtInitIsInALaterBuild() {
        LegacyBrewingRecipeRegistry.registerPotionRecipe(Potions.AWKWARD.value(), Ingredient.of(Items.STICK), Potions.LUCK.value());
        var builder = new PotionBrewing.Builder(FeatureFlags.DEFAULT_FLAGS);
        builder.addContainer(Items.POTION);
        NeoForge.EVENT_BUS.start();
        NeoForge.EVENT_BUS.post(new RegisterBrewingRecipesEvent(builder, null));
        ItemStack awkward = PotionContents.createItemStack(Items.POTION, Potions.AWKWARD);
        ItemStack out = builder.build().mix(new ItemStack(Items.STICK), awkward);
        assertTrue(out.get(DataComponents.POTION_CONTENTS).is(Potions.LUCK), out.toString());
    }
}
