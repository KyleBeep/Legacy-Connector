package org.kylebeep.legacyconnector.compat;

import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.RenderGlobal;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import org.kylebeep.legacyconnector.util.Declared;

/**
 * Where a mod's second world view must be cut off. iChunUtil's world portals look out of the exit portal from a camera behind it, and keep what is
 * behind that portal out of the view by building chunk meshes of their own without those blocks. The layer draws the game's chunk meshes, which
 * hold every block, so the wall the exit portal hangs on covered the whole view. The same cut is made as a plane: the exit portal's.
 */
public final class SecondViewClips {
    private static final String PROXY_PACKAGE = "me.ichun.mods.ichunutil.";
    private static boolean failureLogged;

    private SecondViewClips() {}

    /** {@code {nx, ny, nz, d}}: {@code renderGlobal}'s view keeps world places with {@code n . p + d >= 0}; null: no cut. */
    public static float[] keep(Object renderGlobal) {
        if (!(renderGlobal instanceof RenderGlobal global) || !renderGlobal.getClass().getName().startsWith(PROXY_PACKAGE)) return null;
        try {
            // the proxy's view frustum of the moment is the one it bound for the exit portal
            Map<?, ?> frustums = (Map<?, ?>) Declared.publicField(renderGlobal.getClass(), "usedViewFrustums").get(renderGlobal);
            for (var entry : frustums.entrySet()) {
                if (entry.getValue() != global.viewFrustum) continue;
                Object portal = entry.getKey();
                BlockPos at = (BlockPos) Declared.publicMethod(portal.getClass(), "getPos").invoke(portal);
                EnumFacing face = (EnumFacing) Declared.publicMethod(portal.getClass(), "getFaceOn").invoke(portal);
                return plane(at.getX(), at.getY(), at.getZ(), face.getXOffset(), face.getYOffset(), face.getZOffset());
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            if (!failureLogged) {
                failureLogged = true;
                org.slf4j.LoggerFactory.getLogger("LegacyConnector/SecondView").warn("A portal view's cut could not be read", e);
            }
        }
        return null;
    }

    /**
     * The plane a portal in block {@code (x, y, z)} facing {@code (fx, fy, fz)} lies in: the side of that block away from where it faces. The
     * block itself and everything before it is kept, as the mod's own meshes keep them.
     */
    static float[] plane(int x, int y, int z, int fx, int fy, int fz) {
        int dot = fx * x + fy * y + fz * z;
        // facing down an axis, the side away from the face is the block's far end
        int end = fx + fy + fz < 0 ? 1 : 0;
        return new float[] {fx, fy, fz, -(dot - end)};
    }
}
