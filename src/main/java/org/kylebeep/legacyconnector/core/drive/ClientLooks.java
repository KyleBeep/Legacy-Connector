package org.kylebeep.legacyconnector.core.drive;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;

/**
 * What the driver looks at in a client and a server cannot see: tooltips, baked models and their sprites, the missing texture on the picture, and
 * which key bindings are the mods'.
 */
final class ClientLooks {
    private static final int MOST_STATES = 32;
    /** So many places where a solid square of the missing texture's magenta fits are a picture of it. */
    private static final int MISSING_PLACES = 4;
    /** The side of that square in GUI pixels: half a square of the missing sprite drawn as an item, and wider than any stroke of a text. */
    private static final int SQUARE = 3;

    private ClientLooks() {}

    /** Tooltip, tooltip picture and model of one item. False when its tooltip threw: drawing it would end the game. */
    static boolean item(DriveReport report, ResourceLocation id) {
        Minecraft mc = Minecraft.getInstance();
        Item item = BuiltInRegistries.ITEM.get(id);
        ItemStack stack;
        try {
            stack = new ItemStack(item);
            stack.getHoverName().getString();
            stack.getTooltipLines(Item.TooltipContext.of(mc.level), mc.player, TooltipFlag.ADVANCED);
            stack.getTooltipImage();
        } catch (RuntimeException | LinkageError e) {
            failed(report, id, "client tooltip", e);
            return false;
        }
        try {
            BakedModel model = mc.getItemRenderer().getModel(stack, mc.level, mc.player, 0);
            boolean missing = model == mc.getModelManager().getMissingModel();
            report.observed("item-model", id.getNamespace(), id.toString(), missing ? "no model" : null);
            if (missing || model.isCustomRenderer()) return true;
            String sprite = null;
            for (BakedModel pass : model.getRenderPasses(stack, false)) {
                if (sprite == null) sprite = missingSprite(pass, null, ModelData.EMPTY);
            }
            report.observed("item-texture", id.getNamespace(), id.toString(), sprite);
        } catch (RuntimeException | LinkageError e) {
            failed(report, id, "client item model", e);
        }
        return true;
    }

    /** The models of a block's states. Their sprites are looked at where the block stands ({@link #placed}): without its data a model may lie. */
    static void block(DriveReport report, ResourceLocation id) {
        Minecraft mc = Minecraft.getInstance();
        Block block = BuiltInRegistries.BLOCK.get(id);
        try {
            String noModel = null;
            boolean drawn = false;
            for (BlockState state : block.getStateDefinition().getPossibleStates().stream().limit(MOST_STATES).toList()) {
                if (state.getRenderShape() != RenderShape.MODEL) continue;
                drawn = true;
                if (mc.getBlockRenderer().getBlockModel(state) == mc.getModelManager().getMissingModel()) noModel = "no model for " + state.getValues().values();
            }
            if (drawn) report.observed("block-model", id.getNamespace(), id.toString(), noModel);
        } catch (RuntimeException | LinkageError e) {
            failed(report, id, "client block model", e);
        }
    }

    /** The sprites of the model of the block as it stands in the world, with the data its block entity gives the renderer. */
    static void placed(DriveReport report, ResourceLocation id, BlockPos at) {
        Minecraft mc = Minecraft.getInstance();
        try {
            BlockState state = mc.level.getBlockState(at);
            if (!BuiltInRegistries.BLOCK.getKey(state.getBlock()).equals(id) || state.getRenderShape() != RenderShape.MODEL) return;
            BakedModel model = mc.getBlockRenderer().getBlockModel(state);
            ModelData data = model.getModelData(mc.level, at, state, mc.level.getModelData(at));
            report.observed("block-texture", id.getNamespace(), id.toString(), missingSprite(model, state, data));
        } catch (RuntimeException | LinkageError e) {
            failed(report, id, "client block model", e);
        }
    }

    private static void failed(DriveReport report, ResourceLocation id, String step, Throwable t) {
        String line = report.failed(id.getNamespace(), id.toString(), step, t);
        if (line != null) Drive.LOG.warn(line, t);
    }

    /** What to say when a side of the model is drawn with the missing texture, else null. */
    private static String missingSprite(BakedModel model, BlockState state, ModelData data) {
        RandomSource random = RandomSource.create(42);
        for (int i = 0; i <= Direction.values().length; i++) {
            Direction side = i == Direction.values().length ? null : Direction.values()[i];
            for (BakedQuad quad : model.getQuads(state, side, random, data, null)) {
                if (quad.getSprite().contents().name().equals(MissingTextureAtlasSprite.getLocation())) {
                    return "a face with the missing texture" + (side == null ? "" : " (" + side.getName() + ")");
                }
            }
        }
        return null;
    }

    /**
     * Whether a pixel (0xAABBGGRR, as {@link NativeImage} has it) is the missing texture's magenta: no green and red like blue, also where the
     * world's light darkens and tints it.
     */
    static boolean magenta(int abgr) {
        int r = abgr & 0xFF, g = abgr >> 8 & 0xFF, b = abgr >> 16 & 0xFF;
        return g <= 12 && r >= 64 && b >= 64 && Math.abs(r - b) <= 24;
    }

    /**
     * Whether the missing texture is on this part of the picture: solid squares of its magenta, as its checkerboard has them and a purple text has
     * not.
     */
    static boolean missingOn(NativeImage image, int left, int top, int width, int height, int guiScale) {
        int x0 = Math.max(0, left), y0 = Math.max(0, top);
        int w = Math.min(image.getWidth(), left + width) - x0, h = Math.min(image.getHeight(), top + height) - y0;
        return squares(w, h, (x, y) -> magenta(image.getPixelRGBA(x0 + x, y0 + y)), SQUARE * Math.max(1, guiScale), MISSING_PLACES) >= MISSING_PLACES;
    }

    /** In how many places a square of {@code side} set pixels ends; no more than {@code enough} are counted. */
    static int squares(int width, int height, java.util.function.BiPredicate<Integer, Integer> set, int side, int enough) {
        if (width <= 0 || height <= 0) return 0;
        int[] above = new int[width + 1], here = new int[width + 1];
        int count = 0;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                // the side of the largest square of set pixels that ends here
                here[x + 1] = set.test(x, y) ? 1 + Math.min(here[x], Math.min(above[x], above[x + 1])) : 0;
                if (here[x + 1] >= side && ++count >= enough) return count;
            }
            int[] swap = above;
            above = here;
            here = swap;
        }
        return count;
    }

    /** Whether the mod's own class, below the game's and the layer's, declares one of these methods. */
    static boolean overrides(Class<?> type, String... names) {
        try {
            for (Class<?> c = type; c != null; c = c.getSuperclass()) {
                String in = c.getName();
                if (in.startsWith("net.minecraft.") || in.startsWith("net.neoforged.") || in.startsWith("legacyconnector.")
                        || in.startsWith("org.kylebeep.") || in.startsWith("java.")) return false;
                for (var method : c.getDeclaredMethods()) {
                    for (String name : names) if (method.getName().equals(name)) return true;
                }
            }
            return false;
        } catch (LinkageError e) {
            return true; // unknown: as if it did
        }
    }

    /** The key bindings that are not the game's own, and not the layer's. */
    static List<KeyMapping> modKeys(Options options) {
        List<KeyMapping> own = new ArrayList<>();
        try {
            for (var field : Options.class.getDeclaredFields()) {
                if (field.getType() != KeyMapping.class && field.getType() != KeyMapping[].class) continue;
                field.setAccessible(true);
                Object value = field.get(options);
                if (value instanceof KeyMapping key) own.add(key);
                else if (value instanceof KeyMapping[] keys) own.addAll(List.of(keys));
            }
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
        List<KeyMapping> mods = new ArrayList<>();
        for (KeyMapping key : options.keyMappings) {
            if (!own.contains(key) && !key.getName().contains("legacyconnector") && !key.getName().startsWith("key.jei.")) mods.add(key);
        }
        return mods;
    }

    /** One press or release of a key of the keyboard, as the window reports it. */
    static void key(InputConstants.Key key, boolean down) {
        Minecraft mc = Minecraft.getInstance();
        if (key.getType() == InputConstants.Type.MOUSE) {
            if (down) KeyMapping.click(key);
            KeyMapping.set(key, down);
            return;
        }
        mc.keyboardHandler.keyPress(mc.getWindow().getWindow(), key.getValue(), 0, down ? InputConstants.PRESS : InputConstants.RELEASE, 0);
    }
}
