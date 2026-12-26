package legacyconnector.v1_7_10.net.minecraft.client.renderer.tileentity;

import legacyconnector.v1_7_10.net.minecraft.client.gui.FontRenderer;
import legacyconnector.v1_7_10.net.minecraft.client.model.ModelSign;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntity;
import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntitySign;
import legacyconnector.v1_7_10.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_7_10.org.lwjgl.opengl.GL11;

/** 1.7.10's sign renderer: the board, with the stick of a standing one, and the lines on it. Mods extend it for signs of their own. */
public class TileEntitySignRenderer extends TileEntitySpecialRenderer {
    private static final ResourceLocation field_147513_b = new ResourceLocation("textures/entity/sign.png");
    private final ModelSign model = new ModelSign();

    public void renderTileEntityAt(TileEntitySign sign, double x, double y, double z, float partialTicks) {
        GL11.glPushMatrix();
        float size = 0.6666667F;
        if (sign.getBlockType() == Blocks.standing_sign) {
            GL11.glTranslatef((float) x + 0.5F, (float) y + 0.75F * size, (float) z + 0.5F);
            GL11.glRotatef(-(sign.getBlockMetadata() * 360 / 16.0F), 0.0F, 1.0F, 0.0F);
            model.signStick.showModel = true;
        } else {
            int side = sign.getBlockMetadata();
            float turn = side == 2 ? 180.0F : side == 4 ? 90.0F : side == 5 ? -90.0F : 0.0F;
            GL11.glTranslatef((float) x + 0.5F, (float) y + 0.75F * size, (float) z + 0.5F);
            GL11.glRotatef(-turn, 0.0F, 1.0F, 0.0F);
            GL11.glTranslatef(0.0F, -0.3125F, -0.4375F);
            model.signStick.showModel = false;
        }
        bindTexture(field_147513_b);
        GL11.glPushMatrix();
        GL11.glScalef(size, -size, -size);
        model.renderSign();
        GL11.glPopMatrix();
        FontRenderer font = func_147498_b();
        float scale = 0.016666668F * size;
        GL11.glTranslatef(0.0F, 0.5F * size, 0.07F * size);
        GL11.glScalef(scale, -scale, scale);
        GL11.glNormal3f(0.0F, 0.0F, -1.0F * scale);
        GL11.glDepthMask(false);
        for (int i = 0; i < sign.signText.length; i++) {
            String line = sign.signText[i];
            if (i == sign.lineBeingEdited) line = "> " + line + " <";
            font.drawString(line, -font.getStringWidth(line) / 2, i * 10 - sign.signText.length * 5, 0);
        }
        GL11.glDepthMask(true);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        GL11.glPopMatrix();
    }

    @Override
    public void renderTileEntityAt(TileEntity tile, double x, double y, double z, float partialTicks) {
        renderTileEntityAt((TileEntitySign) tile, x, y, z, partialTicks);
    }
}
