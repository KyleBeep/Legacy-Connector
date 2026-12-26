package org.kylebeep.legacyconnector.v1_7_10.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import com.mojang.blaze3d.vertex.VertexSorting;
import java.nio.ByteBuffer;
import java.util.Arrays;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import org.joml.Vector3f;
import org.kylebeep.legacyconnector.core.perf.Perf;
import org.kylebeep.legacyconnector.mixin.BufferBuilderCountAccess;
import org.kylebeep.legacyconnector.mixin.BufferUploaderAccess;
import org.kylebeep.legacyconnector.mixin.MeshDataIndexAccess;
import org.lwjgl.system.MemoryUtil;

/**
 * One upload for everything a legacy renderer draws in the world. A renderer binds a texture, draws a few boxes, binds the next: each change of the
 * render type ended the batch, which was a buffer upload and a draw of its own (a suit on a display stand: dozens). Here the next type's geometry goes
 * on in the same buffer. The buffer is uploaded once and its parts are drawn one after the other, each with its own type's state and in the order
 * they were asked for, so the picture is that of the single draws.
 *
 * <p>Only the game's own buffer source does this, without a shader pack, and only for types whose state is all their own: a mod's shader program or a
 * clip plane ends the run. So does the renderer's end, a GL change no type carries ({@code RenderContext.beforeChange}), another target, a clear, a
 * read, new matrices or lights, and a texture that is written to ({@code DrawRun*Mixin}, {@code GL11Guard}): {@link #settle}. Render thread only.
 */
public final class DrawRun {
    /** {@code perf.drawRuns}; not final, so that a client scenario can compare the pictures. */
    public static boolean on = Perf.DRAW_RUNS;
    /** For scenarios: the runs drawn, and the draws in them. */
    public static long runs, parts;

    private static MultiBufferSource.BufferSource source;
    private static BufferBuilder builder;
    private static RenderType[] types = new RenderType[32];
    private static int[] starts = new int[32];
    private static int count;
    /** Every type of the run carries the depth mask itself ({@link HeldBatch}). */
    private static boolean carry;
    private static boolean asking;
    private static ByteBufferBuilder indices;

    private DrawRun() {}

    /** Whether geometry of this type can be a part of a run. */
    static boolean fits(RenderType type) {
        return type.mode() == VertexFormat.Mode.QUADS && type.canConsolidateConsecutiveGeometry();
    }

    /** The buffer for a legacy renderer's next type, which goes on in the run where it can. */
    static VertexConsumer next(MultiBufferSource.BufferSource from, RenderType type, boolean carries) {
        VertexConsumer buffer;
        asking = true;
        try {
            buffer = from.getBuffer(type);
        } finally {
            asking = false;
        }
        if (buffer != builder) {
            forget();
            if (buffer instanceof BufferBuilder begun) {
                source = from;
                builder = begun;
                types[0] = type;
                starts[0] = 0;
                count = 1;
                carry = carries;
            }
        } else {
            carry &= carries;
        }
        return buffer;
    }

    public static boolean asking() {
        return asking;
    }

    /** The builder to go on in for {@code type}, or null when what is in {@code pending} has to be drawn first. */
    public static BufferBuilder goOn(BufferBuilder pending, RenderType type) {
        if (pending == null || pending != builder || type.format() != types[count - 1].format()) return null;
        int at = ((BufferBuilderCountAccess) pending).legacyconnector$vertices();
        if ((at & 3) != 0) return null;
        if (at > starts[count - 1]) {
            if (count == types.length) {
                types = Arrays.copyOf(types, count * 2);
                starts = Arrays.copyOf(starts, count * 2);
            }
            count++;
        }
        types[count - 1] = type;
        starts[count - 1] = at;
        return pending;
    }

    /** Whether more than one type waits: one alone is a batch as ever. */
    static boolean waiting() {
        return count > 1;
    }

    /** Whether all that waits can wait over a change of the depth mask. */
    static boolean carriesMasks() {
        return count < 2 || carry;
    }

    /** {@code from} ends {@code ending}: true when that is a run, which {@link #play} draws. */
    public static boolean ends(MultiBufferSource.BufferSource from, BufferBuilder ending) {
        if (builder == null || from != source) return false;
        if (ending == builder) {
            if (count > 1) return true;
            forget();
        } else if (count > 1) {
            from.endLastBatch(); // a batch in a buffer of its own is drawn early: the run was asked for before
        }
        return false;
    }

    /** The renderer is done, its state still set. */
    static void end() {
        if (count > 1) source.endLastBatch();
    }

    /** Before something the types do not carry changes. The state set for what comes stays as it is; cheap when nothing waits. */
    public static void settle() {
        if (count < 2 || !RenderSystem.isOnRenderThread()) return;
        MultiBufferSource.BufferSource from = source;
        GuiHold.keepingState(from::endLastBatch);
        RenderContext.dropBuffers();
    }

    private static void forget() {
        source = null;
        builder = null;
        Arrays.fill(types, 0, count, null);
        count = 0;
    }

    /** Draws the run. */
    public static void play() {
        BufferBuilder built = builder;
        int n = count;
        RenderType[] type = Arrays.copyOf(types, n);
        int[] start = Arrays.copyOf(starts, n + 1);
        forget(); // what the types' states do below is no reason to draw it again
        MeshData mesh = built.build();
        if (mesh == null) return;
        MeshData.DrawState state = mesh.drawState();
        start[n] = state.vertexCount();
        runs++;
        parts += n;
        // a batch held over a glDepthMask leaves the mask it finds, each type of the run would leave it on
        HeldBatch held = RenderContext.state().held;
        boolean putBack = held.held(), mask = GlStateManager.DEPTH.mask;
        held.given(null, false);
        if (DrawStats.ON) {
            DrawStats.uploaded();
            org.kylebeep.legacyconnector.client.WorldLastCount.drawn(state.vertexCount());
        }
        org.kylebeep.legacyconnector.client.WorldLastDepth.using();
        sort(mesh, type, start);
        VertexBuffer buffer = BufferUploaderAccess.legacyconnector$upload(mesh);
        VertexFormat.IndexType index = buffer.sequentialIndices != null ? buffer.sequentialIndices.type() : buffer.indexType;
        ShaderInstance last = null;
        for (int i = 0; i < n; i++) {
            int vertices = start[i + 1] - start[i];
            if (vertices <= 0) continue;
            type[i].setupRenderState();
            ShaderInstance shader = RenderSystem.getShader();
            if (last != null && last != shader) last.clear();
            last = shader;
            if (shader != null) {
                BufferUploaderAccess.legacyconnector$bind(buffer);
                shader.setDefaultUniforms(state.mode(), RenderSystem.getModelViewMatrix(), RenderSystem.getProjectionMatrix(), Minecraft.getInstance().getWindow());
                shader.apply();
                GlStateManager._drawElements(state.mode().asGLMode, vertices / 4 * 6, index.asGLType, (long) (start[i] / 4 * 6) * index.bytes);
            }
            type[i].clearRenderState();
        }
        if (last != null) last.clear();
        if (putBack) RenderSystem.depthMask(mask);
    }

    /** The parts whose types sort their quads by distance get them sorted, each part in itself. */
    private static void sort(MeshData mesh, RenderType[] type, int[] start) {
        boolean[] sorted = new boolean[type.length];
        boolean any = false;
        for (int i = 0; i < type.length; i++) any |= sorted[i] = type[i].sortOnUpload() && start[i + 1] - start[i] > 4;
        if (!any) return;
        VertexFormat format = mesh.drawState().format();
        int[] order = order(mesh.vertexBuffer(), format.getVertexSize(), format.getOffset(VertexFormatElement.POSITION), start, sorted, RenderSystem.getVertexSorting());
        VertexFormat.IndexType index = mesh.drawState().indexType();
        if (indices == null) indices = new ByteBufferBuilder(1 << 14);
        long at = indices.reserve(order.length * 6 * index.bytes);
        for (int quad : order) {
            for (int corner = 0; corner < 6; corner++) {
                int vertex = quad * 4 + (corner < 3 ? corner : corner == 5 ? 0 : corner - 1);
                if (index == VertexFormat.IndexType.SHORT) MemoryUtil.memPutShort(at, (short) vertex);
                else MemoryUtil.memPutInt(at, vertex);
                at += index.bytes;
            }
        }
        ((MeshDataIndexAccess) (Object) mesh).legacyconnector$setIndexBuffer(indices.build());
    }

    /** The quads in the order to draw them: as they are, but for the parts that are {@code sorted}. {@code start}: each part's first vertex, then the end. */
    static int[] order(ByteBuffer vertices, int size, int position, int[] start, boolean[] sorted, VertexSorting sorting) {
        int[] order = new int[start[sorted.length] / 4];
        for (int i = 0; i < order.length; i++) order[i] = i;
        for (int part = 0; part < sorted.length; part++) {
            if (!sorted[part]) continue;
            int first = start[part] / 4;
            Vector3f[] centres = new Vector3f[(start[part + 1] - start[part]) / 4];
            for (int i = 0; i < centres.length; i++) {
                int a = (first + i) * 4 * size + position, c = a + 2 * size; // two opposite corners, as the game does
                centres[i] = new Vector3f((vertices.getFloat(a) + vertices.getFloat(c)) / 2.0F, (vertices.getFloat(a + 4) + vertices.getFloat(c + 4)) / 2.0F,
                        (vertices.getFloat(a + 8) + vertices.getFloat(c + 8)) / 2.0F);
            }
            int[] by = sorting.sort(centres);
            for (int i = 0; i < by.length; i++) order[first + i] = first + by[i];
        }
        return order;
    }
}
