package org.kylebeep.legacyconnector.v1_20_1.migrate;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;

/**
 * The armour piece whose layer is being drawn. 1.20.1's {@code HumanoidArmorLayer.renderModel} took the item and whether it is drawn with the inner
 * (leggings) model; 1.21.1's takes the model, colour and texture only. The game asks NeoForge for the layer's texture with both right before that call
 * ({@code ClientHooksArmorTextureMixin} notes them), and mods' hooks of the old method get them back from here (mixin-targets.tsv). Render thread only.
 */
public final class ArmorPieceDrawn {
    private ArmorPieceDrawn() {}

    private static ArmorItem item;
    private static boolean inner;
    private static boolean foil;

    public static void note(ItemStack drawn, boolean innerModel) {
        item = drawn.getItem() instanceof ArmorItem a ? a : null;
        foil = drawn.hasFoil();
        inner = innerModel;
    }

    /** The piece, or null when what was drawn last is no armour item. */
    public static ArmorItem item() {
        return item;
    }

    public static boolean inner() {
        return inner;
    }

    /** 1.18.2's {@code foil} argument: whether the drawn stack glints (1.21.1 draws the glint after the layers). */
    public static boolean foil() {
        return foil;
    }

    /** The old {@code HumanoidModel} argument; null for a model of a mod's own that is none (1.18.2 drew no such model here). */
    public static HumanoidModel<?> humanoid(Model model) {
        return model instanceof HumanoidModel<?> h ? h : null;
    }

    /** The model a hook left in the old argument, else the one the game draws with. */
    public static Model model(Model drawn, HumanoidModel<?> left) {
        return left == null || left == drawn ? drawn : left;
    }

    /** 1.18.2's texture suffix argument: "overlay" for the undyed second draw of a dyeable piece, else null. */
    public static String overlayOf(ResourceLocation texture) {
        return texture.getPath().endsWith("_overlay.png") ? "overlay" : null;
    }

    /**
     * {@code Operation} of 1.18.2's {@code renderModel(pose, buffers, light, item, foil, model, inner, red, green, blue, overlay)} on a layer over the
     * wrapped 1.21.1 call: {@code model}, {@code color} and {@code texture} are what the game draws with, each kept where the handler passes it back
     * unchanged. The item, the flags and the suffix have no place in the new call.
     */
    public static Operation<Void> armorDraw(Operation<Void> original, Model model, int color, ResourceLocation texture) {
        return args -> original.call(args[0], args[1], args[2], args[3], model(model, (HumanoidModel<?>) args[6]),
                MixinTargetCompat.withBlue(MixinTargetCompat.withGreen(MixinTargetCompat.withRed(color, (Float) args[8]), (Float) args[9]), (Float) args[10]),
                texture);
    }
}
