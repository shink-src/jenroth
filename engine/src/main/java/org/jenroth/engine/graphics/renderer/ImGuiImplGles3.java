package org.jenroth.engine.graphics.renderer;

import static org.lwjgl.opengles.GLES30.*;

import java.nio.ByteBuffer;

import org.jenroth.utility.OeException;

import imgui.ImDrawData;
import imgui.ImFontAtlas;
import imgui.ImGui;
import imgui.ImVec4;
import imgui.gl3.ImGuiImplGl3;
import imgui.type.ImInt;

/**
 * Dear ImGui renderer for OpenGL ES 3, standing in for {@link ImGuiImplGl3}, which calls desktop OpenGL only.
 *
 * <p>It doesn't advertise vertex offset support, so ImGui keeps every draw list within its 16-bit indices.
 */
final class ImGuiImplGles3 extends ImGuiImplGl3 {
    private static final String VERTEX_SHADER = """
            #version 300 es
            precision highp float;
            layout (location = 0) in vec2 Position;
            layout (location = 1) in vec2 UV;
            layout (location = 2) in vec4 Color;
            uniform mat4 ProjMtx;
            out vec2 Frag_UV;
            out vec4 Frag_Color;
            void main() {
                Frag_UV = UV;
                Frag_Color = Color;
                gl_Position = ProjMtx * vec4(Position.xy, 0, 1);
            }
            """;

    private static final String FRAGMENT_SHADER = """
            #version 300 es
            precision mediump float;
            uniform sampler2D Texture;
            in vec2 Frag_UV;
            in vec4 Frag_Color;
            layout (location = 0) out vec4 Out_Color;
            void main() {
                Out_Color = Frag_Color * texture(Texture, Frag_UV.st);
            }
            """;

    private int program;
    private int projectionLocation;
    private int vao;
    private int vbo;
    private int ebo;
    private int fontTexture;

    @Override
    public boolean init() {
        ImGui.getIO().setBackendRendererName("jenroth_impl_gles3");
        return true;
    }

    @Override
    public void newFrame() {
        if (program == 0)
            createObjects();
    }

    @Override
    public void shutdown() {
        if (program == 0)
            return;

        glDeleteProgram(program);
        glDeleteVertexArrays(vao);
        glDeleteBuffers(vbo);
        glDeleteBuffers(ebo);
        glDeleteTextures(fontTexture);
        ImGui.getIO().getFonts().setTexID(0);
        program = 0;
    }

    @Override
    public void renderDrawData(ImDrawData drawData) {
        int framebufferWidth = (int) (drawData.getDisplaySizeX() * drawData.getFramebufferScaleX());
        int framebufferHeight = (int) (drawData.getDisplaySizeY() * drawData.getFramebufferScaleY());
        if (framebufferWidth <= 0 || framebufferHeight <= 0 || drawData.getCmdListsCount() == 0)
            return;

        SavedState state = SavedState.capture();
        setupState(drawData, framebufferWidth, framebufferHeight);

        float offsetX = drawData.getDisplayPosX();
        float offsetY = drawData.getDisplayPosY();
        float scaleX = drawData.getFramebufferScaleX();
        float scaleY = drawData.getFramebufferScaleY();
        int indexSize = ImDrawData.sizeOfImDrawIdx();
        ImVec4 clip = new ImVec4();

        for (int n = 0; n < drawData.getCmdListsCount(); n++) {
            ByteBuffer vertices = drawData.getCmdListVtxBufferData(n);
            glBufferData(GL_ARRAY_BUFFER, vertices, GL_STREAM_DRAW);
            ByteBuffer indices = drawData.getCmdListIdxBufferData(n);
            glBufferData(GL_ELEMENT_ARRAY_BUFFER, indices, GL_STREAM_DRAW);

            for (int i = 0; i < drawData.getCmdListCmdBufferSize(n); i++) {
                drawData.getCmdListCmdBufferClipRect(clip, n, i);
                float minX = (clip.x - offsetX) * scaleX;
                float minY = (clip.y - offsetY) * scaleY;
                float maxX = (clip.z - offsetX) * scaleX;
                float maxY = (clip.w - offsetY) * scaleY;
                if (maxX <= minX || maxY <= minY)
                    continue;

                // GL's scissor origin is at the bottom left.
                glScissor((int) minX, (int) (framebufferHeight - maxY), (int) (maxX - minX), (int) (maxY - minY));
                glBindTexture(GL_TEXTURE_2D, (int) drawData.getCmdListCmdBufferTextureId(n, i));
                glDrawElements(GL_TRIANGLES, drawData.getCmdListCmdBufferElemCount(n, i),
                        indexSize == 2 ? GL_UNSIGNED_SHORT : GL_UNSIGNED_INT,
                        (long) drawData.getCmdListCmdBufferIdxOffset(n, i) * indexSize);
            }
        }

        state.restore();
    }

    private void setupState(ImDrawData drawData, int framebufferWidth, int framebufferHeight) {
        glEnable(GL_BLEND);
        glBlendEquation(GL_FUNC_ADD);
        glBlendFuncSeparate(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA, GL_ONE, GL_ONE_MINUS_SRC_ALPHA);
        glDisable(GL_CULL_FACE);
        glDisable(GL_DEPTH_TEST);
        glDisable(GL_STENCIL_TEST);
        glEnable(GL_SCISSOR_TEST);
        glViewport(0, 0, framebufferWidth, framebufferHeight);

        float left = drawData.getDisplayPosX();
        float right = left + drawData.getDisplaySizeX();
        float top = drawData.getDisplayPosY();
        float bottom = top + drawData.getDisplaySizeY();
        float[] projection = {
                2 / (right - left), 0, 0, 0,
                0, 2 / (top - bottom), 0, 0,
                0, 0, -1, 0,
                (right + left) / (left - right), (top + bottom) / (bottom - top), 0, 1};

        glUseProgram(program);
        glUniformMatrix4fv(projectionLocation, false, projection);
        glActiveTexture(GL_TEXTURE0);
        glBindVertexArray(vao);
        glBindBuffer(GL_ARRAY_BUFFER, vbo);
        glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, ebo);

        int stride = ImDrawData.sizeOfImDrawVert();
        glEnableVertexAttribArray(0);
        glEnableVertexAttribArray(1);
        glEnableVertexAttribArray(2);
        glVertexAttribPointer(0, 2, GL_FLOAT, false, stride, 0L);
        glVertexAttribPointer(1, 2, GL_FLOAT, false, stride, 8L);
        glVertexAttribPointer(2, 4, GL_UNSIGNED_BYTE, true, stride, 16L);
    }

    private void createObjects() {
        int vertex = compile(GL_VERTEX_SHADER, VERTEX_SHADER);
        int fragment = compile(GL_FRAGMENT_SHADER, FRAGMENT_SHADER);
        program = glCreateProgram();
        glAttachShader(program, vertex);
        glAttachShader(program, fragment);
        glLinkProgram(program);
        glDeleteShader(vertex);
        glDeleteShader(fragment);
        if (glGetProgrami(program, GL_LINK_STATUS) == GL_FALSE)
            throw new OeException("ImGui shader program failed to link: {}", glGetProgramInfoLog(program));
        projectionLocation = glGetUniformLocation(program, "ProjMtx");

        int lastTexture = glGetInteger(GL_TEXTURE_BINDING_2D);
        vao = glGenVertexArrays();
        vbo = glGenBuffers();
        ebo = glGenBuffers();

        ImFontAtlas fonts = ImGui.getIO().getFonts();
        ImInt width = new ImInt();
        ImInt height = new ImInt();
        ByteBuffer pixels = fonts.getTexDataAsRGBA32(width, height);
        fontTexture = glGenTextures();
        glBindTexture(GL_TEXTURE_2D, fontTexture);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
        glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA, width.get(), height.get(), 0, GL_RGBA, GL_UNSIGNED_BYTE, pixels);
        fonts.setTexID(fontTexture);
        glBindTexture(GL_TEXTURE_2D, lastTexture);
    }

    private static int compile(int type, String source) {
        int shader = glCreateShader(type);
        glShaderSource(shader, source);
        glCompileShader(shader);
        if (glGetShaderi(shader, GL_COMPILE_STATUS) == GL_FALSE)
            throw new OeException("ImGui shader failed to compile: {}", glGetShaderInfoLog(shader));
        return shader;
    }

    /** The GL state that drawing ImGui changes. */
    private record SavedState(int program, int activeTexture, int texture, int arrayBuffer, int vao, int[] viewport,
                              int[] scissor, int blendSrcRgb, int blendDstRgb, int blendSrcAlpha, int blendDstAlpha,
                              boolean blend, boolean cullFace, boolean depthTest, boolean stencilTest,
                              boolean scissorTest) {
        static SavedState capture() {
            int activeTexture = glGetInteger(GL_ACTIVE_TEXTURE);
            glActiveTexture(GL_TEXTURE0);
            int[] viewport = new int[4];
            glGetIntegerv(GL_VIEWPORT, viewport);
            int[] scissor = new int[4];
            glGetIntegerv(GL_SCISSOR_BOX, scissor);
            return new SavedState(glGetInteger(GL_CURRENT_PROGRAM), activeTexture,
                    glGetInteger(GL_TEXTURE_BINDING_2D), glGetInteger(GL_ARRAY_BUFFER_BINDING),
                    glGetInteger(GL_VERTEX_ARRAY_BINDING), viewport, scissor,
                    glGetInteger(GL_BLEND_SRC_RGB), glGetInteger(GL_BLEND_DST_RGB),
                    glGetInteger(GL_BLEND_SRC_ALPHA), glGetInteger(GL_BLEND_DST_ALPHA),
                    glIsEnabled(GL_BLEND), glIsEnabled(GL_CULL_FACE), glIsEnabled(GL_DEPTH_TEST),
                    glIsEnabled(GL_STENCIL_TEST), glIsEnabled(GL_SCISSOR_TEST));
        }

        void restore() {
            glUseProgram(program);
            glBindTexture(GL_TEXTURE_2D, texture);
            glActiveTexture(activeTexture);
            glBindVertexArray(vao);
            glBindBuffer(GL_ARRAY_BUFFER, arrayBuffer);
            glBlendFuncSeparate(blendSrcRgb, blendDstRgb, blendSrcAlpha, blendDstAlpha);
            setEnabled(GL_BLEND, blend);
            setEnabled(GL_CULL_FACE, cullFace);
            setEnabled(GL_DEPTH_TEST, depthTest);
            setEnabled(GL_STENCIL_TEST, stencilTest);
            setEnabled(GL_SCISSOR_TEST, scissorTest);
            glViewport(viewport[0], viewport[1], viewport[2], viewport[3]);
            glScissor(scissor[0], scissor[1], scissor[2], scissor[3]);
        }

        private static void setEnabled(int capability, boolean enabled) {
            if (enabled)
                glEnable(capability);
            else
                glDisable(capability);
        }
    }
}
