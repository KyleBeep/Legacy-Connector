package org.kylebeep.legacyconnector.mixin;

import java.util.Map;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.resources.model.Material;
import net.minecraft.world.level.block.state.properties.WoodType;
import org.kylebeep.legacyconnector.core.client.LateSigns;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The sign textures of a wood no mod added to the sheets ({@link LateSigns}). */
@Mixin(Sheets.class)
public abstract class SheetsLateWoodMixin {
    @Final
    @Shadow
    public static Map<WoodType, Material> SIGN_MATERIALS;
    @Final
    @Shadow
    public static Map<WoodType, Material> HANGING_SIGN_MATERIALS;

    @Inject(method = "getSignMaterial", at = @At("RETURN"), cancellable = true, require = 0)
    private static void legacyconnector$lateSign(WoodType wood, CallbackInfoReturnable<Material> cir) {
        if (cir.getReturnValue() != null) return;
        LateSigns.addMaterials(wood);
        cir.setReturnValue(SIGN_MATERIALS.get(wood));
    }

    @Inject(method = "getHangingSignMaterial", at = @At("RETURN"), cancellable = true, require = 0)
    private static void legacyconnector$lateHangingSign(WoodType wood, CallbackInfoReturnable<Material> cir) {
        if (cir.getReturnValue() != null) return;
        LateSigns.addMaterials(wood);
        cir.setReturnValue(HANGING_SIGN_MATERIALS.get(wood));
    }
}
