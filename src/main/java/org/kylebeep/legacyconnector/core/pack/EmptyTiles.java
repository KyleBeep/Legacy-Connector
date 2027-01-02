package org.kylebeep.legacyconnector.core.pack;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.BitSet;
import java.util.Collection;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.imageio.ImageIO;

/**
 * The see-through tiles of a 1.4.7 and older sprite sheet. The loader cuts a sheet into one file per tile and leaves the fully transparent ones out; a
 * mod that draws one anyway (Thaumic Bees: an empty capsule is the empty liquid's tile with the capsule over it, two render passes) drew nothing there,
 * not the missing texture (#721). The game's own two sheets had see-through tiles too, which mods named for a block that is not to be seen (an invisible
 * pressure plate, a clock that its own renderer draws, #937). A model that names such a tile gets an empty picture for it.
 */
public final class EmptyTiles {
    private EmptyTiles() {}

    private static final String FOLDER = "assets/legacy147/textures/blocks/";
    private static final Pattern TILE = Pattern.compile("legacy147:blocks/([^/]+)/([0-9]{1,3})");

    /** The fully see-through tiles of Minecraft 1.2.5's and 1.4.7's {@code /terrain.png}. */
    private static final BitSet TERRAIN = tiles(180, 181);
    /** The same of {@code /gui/items.png} (1.2.5). */
    private static final BitSet ITEMS = tiles(102, 118, 119, 120, 134, 144, 145, 146, 147, 148, 150, 152, 160, 161, 162, 163, 164, 166, 168, 176, 177,
            178, 179, 180, 182, 183, 184, 186, 187, 192, 193, 194, 195, 196, 197, 198, 199, 200, 201, 202, 203, 208, 209, 210, 211, 212, 213, 214, 215, 216,
            217, 218, 219, 220, 221, 222, 223, 224, 225, 226, 227, 228, 229, 230, 231, 232, 233, 234, 235, 236, 237, 238, 239);

    private static BitSet tiles(int... indices) {
        BitSet out = new BitSet(256);
        for (int i : indices) out.set(i);
        return out;
    }

    private static volatile byte[] picture;

    /**
     * The file to give an empty picture for the texture a model names, or null: {@code texture} is a tile of a sheet of which {@code shipped} (the asset
     * paths the mods bring) holds other tiles but not this one, or an empty tile of the game's own sheet that no jar drew into.
     */
    public static String missing(String texture, Collection<String> shipped) {
        Matcher m = TILE.matcher(texture);
        if (!m.matches() || Integer.parseInt(m.group(2)) > 255) return null;
        String sheet = FOLDER + m.group(1) + "/", file = sheet + m.group(2) + ".png";
        int tile = Integer.parseInt(m.group(2));
        boolean games = m.group(1).equals("terrain_png") && TERRAIN.get(tile) || m.group(1).equals("gui_items_png") && ITEMS.get(tile);
        if (shipped.contains(file) || !games && shipped.stream().noneMatch(p -> p.startsWith(sheet))) return null;
        return file;
    }

    /** A transparent 16x16 PNG. */
    public static byte[] picture() {
        byte[] out = picture;
        if (out == null) {
            try {
                ByteArrayOutputStream png = new ByteArrayOutputStream();
                ImageIO.write(new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB), "png", png);
                picture = out = png.toByteArray();
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
        return out;
    }
}
