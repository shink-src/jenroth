package org.jenroth.engine.graphics.renderer;

import static org.lwjgl.opengl.GL41C.*;
import static org.jenroth.engine.graphics.renderer.Gl.glBindBuffer;
import static org.jenroth.engine.graphics.renderer.Gl.glBindVertexArray;
import static org.jenroth.engine.graphics.renderer.Gl.glBufferData;
import static org.jenroth.engine.graphics.renderer.Gl.glDeleteBuffers;
import static org.jenroth.engine.graphics.renderer.Gl.glDeleteVertexArrays;
import static org.jenroth.engine.graphics.renderer.Gl.glEnableVertexAttribArray;
import static org.jenroth.engine.graphics.renderer.Gl.glGenBuffers;
import static org.jenroth.engine.graphics.renderer.Gl.glGenVertexArrays;
import static org.jenroth.engine.graphics.renderer.Gl.glVertexAttribPointer;

import java.nio.FloatBuffer;
import java.util.Arrays;
import java.util.List;

import org.lwjgl.system.MemoryUtil;

/**
 * Wrapper for an OpenGL VAO/VBO pair.
 *
 * <p>Usage:
 * <pre>{@code
 * OpenGLVertexBuffer<MyVertex> buffer = new OpenGLVertexBuffer<>();
 * buffer.reset(GL_DYNAMIC_DRAW, MyVertex.LAYOUT);
 * buffer.update(vertices);
 * buffer.bind();
 * glDrawArrays(GL_TRIANGLES, 0, vertices.size());
 * }</pre>
 *
 * @param <V>                           Vertex type. All attributes are floats, tightly packed.
 */
public final class OpenGLVertexBuffer<V extends OpenGLVertexBuffer.Vertex> implements AutoCloseable {
    public interface Vertex {
        /**
         * @param out                       Buffer to append the vertex attributes to, in shader location order.
         */
        void write(FloatBuffer out);
    }

    private int vao = 0;
    private int vbo = 0;
    private int usage = GL_DYNAMIC_DRAW;
    private int floatsPerVertex = 0;
    private FloatBuffer data = null;

    /**
     * Initializes the VAO/VBO with the specified attribute layout.
     *
     * @param usage                         {@code GL_STATIC_DRAW}, {@code GL_DYNAMIC_DRAW}, etc.
     * @param attributeSizes                Number of floats in each vertex attribute, in shader location order.
     */
    public void reset(int usage, int... attributeSizes) {
        assert attributeSizes.length > 0 : "At least one attribute required";

        if (vao != 0)
            reset();

        this.usage = usage;
        floatsPerVertex = Arrays.stream(attributeSizes).sum();

        vao = glGenVertexArrays();
        vbo = glGenBuffers();

        glBindVertexArray(vao);
        glBindBuffer(GL_ARRAY_BUFFER, vbo);

        int offset = 0;
        for (int location = 0; location < attributeSizes.length; location++) {
            glVertexAttribPointer(location, attributeSizes[location], GL_FLOAT, false,
                    floatsPerVertex * Float.BYTES, (long) offset * Float.BYTES);
            glEnableVertexAttribArray(location);
            offset += attributeSizes[location];
        }

        glBindBuffer(GL_ARRAY_BUFFER, 0);
        glBindVertexArray(0);
    }

    /**
     * Releases OpenGL resources.
     */
    public void reset() {
        if (vbo != 0) {
            glDeleteBuffers(vbo);
            vbo = 0;
        }
        if (vao != 0) {
            glDeleteVertexArrays(vao);
            vao = 0;
        }
        if (data != null) {
            MemoryUtil.memFree(data);
            data = null;
        }
    }

    @Override
    public void close() {
        reset();
    }

    /**
     * Uploads vertex data to the buffer.
     */
    public void update(List<? extends V> data) {
        FloatBuffer out = stagingBuffer(data.size());
        for (V vertex : data)
            vertex.write(out);
        upload(out, data.size());
    }

    public void update(V[] data, int offset, int count) {
        FloatBuffer out = stagingBuffer(count);
        for (int i = offset; i < offset + count; i++)
            data[i].write(out);
        upload(out, count);
    }

    /**
     * Binds the VAO for drawing.
     */
    public void bind() {
        glBindVertexArray(vao);
    }

    /**
     * Unbinds any VAO.
     */
    public static void unbind() {
        glBindVertexArray(0);
    }

    /**
     * @return                              Whether the buffer has been initialized.
     */
    public boolean isValid() {
        return vao != 0;
    }

    private FloatBuffer stagingBuffer(int vertexCount) {
        int floats = vertexCount * floatsPerVertex;
        if (data == null || data.capacity() < floats) {
            if (data != null)
                MemoryUtil.memFree(data);
            data = MemoryUtil.memAllocFloat(Math.max(floats, 64));
        }
        return data.clear();
    }

    private void upload(FloatBuffer data, int vertexCount) {
        data.flip();
        assert data.remaining() == vertexCount * floatsPerVertex : "Vertex doesn't match the buffer layout";
        glBindBuffer(GL_ARRAY_BUFFER, vbo);
        glBufferData(GL_ARRAY_BUFFER, data, usage);
        glBindBuffer(GL_ARRAY_BUFFER, 0);
    }
}
