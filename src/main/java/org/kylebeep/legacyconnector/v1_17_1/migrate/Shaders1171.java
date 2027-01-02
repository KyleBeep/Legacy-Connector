package org.kylebeep.legacyconnector.v1_17_1.migrate;

import com.mojang.blaze3d.shaders.Shader;

/** Client only: a mod's own {@code IShaderManager} of 1.16 and older. */
public final class Shaders1171 {
    private Shaders1171() {}

    /** What the game's link step did until 1.17: both programs of the shader attached. */
    public static void attachToProgram(Object own) {
        Shader shader = (Shader) own;
        shader.getFragmentProgram().attachToShader(shader);
        shader.getVertexProgram().attachToShader(shader);
    }
}
