package org.kylebeep.legacyconnector.core.client;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.HangingSignRenderer;
import net.minecraft.client.renderer.blockentity.SignRenderer;
import net.minecraft.world.level.block.state.properties.WoodType;

/**
 * Signs of a wood the game did not know when it made its sign models. Since 1.17 the sign renderers hold a model per registered {@link WoodType}; up to
 * 1.16.5 all signs shared one, so a mod could make a wood without registering it, or register it late. Such a sign ended the game when it was drawn or
 * written on. All sign models are the same boxes, so the missing one is made when it is asked for.
 */
public final class LateSigns {
    private static final Map<WoodType, SignRenderer.SignModel> MODELS = new ConcurrentHashMap<>();
    private static final Map<WoodType, HangingSignRenderer.HangingSignModel> HANGING = new ConcurrentHashMap<>();

    private LateSigns() {}

    public static SignRenderer.SignModel model(WoodType wood) {
        return MODELS.computeIfAbsent(wood, w -> SignRenderer.createSignModel(Minecraft.getInstance().getEntityModels(), w));
    }

    public static HangingSignRenderer.HangingSignModel hangingModel(WoodType wood) {
        return HANGING.computeIfAbsent(wood, w -> new HangingSignRenderer.HangingSignModel(
                Minecraft.getInstance().getEntityModels().bakeLayer(ModelLayers.createHangingSignModelName(w))));
    }

    /** The boxes of a sign layer nobody defined, null for any other layer. */
    public static LayerDefinition layer(ModelLayerLocation layer) {
        if (!layer.getLayer().equals("main")) return null;
        String path = layer.getModel().getPath();
        if (path.startsWith("sign/")) return SignRenderer.createSignLayer();
        return path.startsWith("hanging_sign/") ? HangingSignRenderer.createHangingSignLayer() : null;
    }

    /** The wood's textures ({@code entity/signs/<name>}), which the game keeps in a map as well. */
    public static void addMaterials(WoodType wood) {
        if (wood != null) Sheets.addWoodType(wood);
    }
}
