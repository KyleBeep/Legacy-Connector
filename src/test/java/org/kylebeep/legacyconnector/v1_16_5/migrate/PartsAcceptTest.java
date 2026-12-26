package org.kylebeep.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import org.junit.jupiter.api.Test;

class PartsAcceptTest {
    /** A mod's model base that keeps the parts made for it, as 1.15 and 1.16 gave them to it. */
    public static class Keeping extends Model {
        final List<ModelPart> kept = new ArrayList<>();

        public Keeping() {
            super(null);
        }

        public void accept(ModelPart part) {
            kept.add(part);
        }

        @Override
        public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, int colour) {
        }
    }

    public static class Concrete extends Keeping {
    }

    @Test
    void aPartMadeForAModelIsGivenToItsAccept() {
        Concrete model = new Concrete();
        ModelPart made = Parts1165.create(model, 4, 8);
        assertEquals(1, model.kept.size());
        assertSame(made, model.kept.get(0));
    }
}
