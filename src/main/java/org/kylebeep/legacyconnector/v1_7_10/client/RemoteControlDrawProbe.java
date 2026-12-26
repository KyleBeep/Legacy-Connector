package org.kylebeep.legacyconnector.v1_7_10.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.Entity;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * What an entity's renderer writes, without looking at the screen: the entity is rendered once more into buffers that only count. For each render
 * type: the vertices, where they are relative to the entity's feet, their alpha, colour and texture coordinates. No line at all means the renderer
 * wrote nothing; a very small or far off box, or alpha 0, says why nothing showed. (Excluded from release jars with the control channel.)
 */
final class RemoteControlDrawProbe {
    private RemoteControlDrawProbe() {}

    private static final class Written implements VertexConsumer {
        int vertices;
        final float[] low = {Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE}, high = {-Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};
        final float[] uvLow = {Float.MAX_VALUE, Float.MAX_VALUE}, uvHigh = {-Float.MAX_VALUE, -Float.MAX_VALUE};
        int alphaLow = 255, alphaHigh, colourLow = 255, colourHigh;
        boolean notANumber;

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            vertices++;
            float[] at = {x, y, z};
            for (int i = 0; i < 3; i++) {
                notANumber |= Float.isNaN(at[i]) || Float.isInfinite(at[i]);
                low[i] = Math.min(low[i], at[i]);
                high[i] = Math.max(high[i], at[i]);
            }
            return this;
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            alphaLow = Math.min(alphaLow, a);
            alphaHigh = Math.max(alphaHigh, a);
            colourLow = Math.min(colourLow, Math.min(r, Math.min(g, b)));
            colourHigh = Math.max(colourHigh, Math.max(r, Math.max(g, b)));
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            uvLow[0] = Math.min(uvLow[0], u);
            uvLow[1] = Math.min(uvLow[1], v);
            uvHigh[0] = Math.max(uvHigh[0], u);
            uvHigh[1] = Math.max(uvHigh[1], v);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            return this;
        }
    }

    /** One line about what the renderer of {@code entity} writes. */
    static String describe(Minecraft mc, Entity entity) {
        Map<String, Written> types = new LinkedHashMap<>();
        MultiBufferSource buffers = type -> types.computeIfAbsent(type.toString(), k -> new Written());
        String failed = "";
        try {
            mc.getEntityRenderDispatcher().render(entity, 0, 0, 0, entity.getYRot(), 1.0F, new PoseStack(), buffers, 0xF000F0);
        } catch (Throwable t) {
            failed = " threw " + t;
        }
        StringBuilder line = new StringBuilder();
        types.forEach((type, w) -> {
            int cut = type.indexOf(":CompositeState");
            line.append(" | ").append(cut > 0 ? type.substring(0, cut) : type).append(" vertices=").append(w.vertices);
            if (w.vertices == 0) return;
            line.append(String.format(java.util.Locale.ROOT, " box=%.2f,%.2f,%.2f..%.2f,%.2f,%.2f alpha=%d..%d colour=%d..%d uv=%.3f,%.3f..%.3f,%.3f%s",
                    w.low[0], w.low[1], w.low[2], w.high[0], w.high[1], w.high[2], w.alphaLow, w.alphaHigh, w.colourLow, w.colourHigh,
                    w.uvLow[0], w.uvLow[1], w.uvHigh[0], w.uvHigh[1], w.notANumber ? " NOT-A-NUMBER" : ""));
        });
        return (types.isEmpty() ? " wrote nothing" : line.toString()) + failed;
    }
}
