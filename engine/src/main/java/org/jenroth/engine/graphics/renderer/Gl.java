package org.jenroth.engine.graphics.renderer;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;

import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL41C;
import org.lwjgl.opengles.GLES;
import org.lwjgl.opengles.GLES32;
import org.lwjgl.system.Configuration;
import org.lwjgl.system.FunctionProvider;
import org.lwjgl.system.MemoryUtil;
import org.jenroth.library.platform.PlatformOpenGLContext;

/**
 * The GL functions that desktop OpenGL and OpenGL ES share, routed to the API of the current context. LWJGL binds the
 * two separately, and its desktop functions don't load on an OpenGL ES context.
 */
final class Gl {
    private static boolean es;
    private static PlatformOpenGLContext esContext;

    private Gl() {
    }

    /**
     * Loads the functions of the context that is current on this thread.
     *
     * @param context                       The current context.
     * @param openGLES                      Whether it is an OpenGL ES context.
     */
    static void createCapabilities(PlatformOpenGLContext context, boolean openGLES) {
        es = openGLES;
        if (!openGLES) {
            GL.createCapabilities();
            return;
        }

        esContext = context;
        Configuration.OPENGLES_EXPLICIT_INIT.set(true);
        if (GLES.getFunctionProvider() == null) {
            FunctionProvider provider = name -> esContext.getProcAddress(MemoryUtil.memASCII(MemoryUtil.memAddress(name)));
            GLES.create(provider);
        }
        GLES.createCapabilities();
    }

    static void glActiveTexture(int texture) {
        if (es)
            GLES32.glActiveTexture(texture);
        else
            GL41C.glActiveTexture(texture);
    }

    static void glAttachShader(int program, int shader) {
        if (es)
            GLES32.glAttachShader(program, shader);
        else
            GL41C.glAttachShader(program, shader);
    }

    static void glBindBuffer(int target, int buffer) {
        if (es)
            GLES32.glBindBuffer(target, buffer);
        else
            GL41C.glBindBuffer(target, buffer);
    }

    static void glBindFramebuffer(int target, int framebuffer) {
        if (es)
            GLES32.glBindFramebuffer(target, framebuffer);
        else
            GL41C.glBindFramebuffer(target, framebuffer);
    }

    static void glBindTexture(int target, int texture) {
        if (es)
            GLES32.glBindTexture(target, texture);
        else
            GL41C.glBindTexture(target, texture);
    }

    static void glBindVertexArray(int array) {
        if (es)
            GLES32.glBindVertexArray(array);
        else
            GL41C.glBindVertexArray(array);
    }

    static void glBlendFunc(int sfactor, int dfactor) {
        if (es)
            GLES32.glBlendFunc(sfactor, dfactor);
        else
            GL41C.glBlendFunc(sfactor, dfactor);
    }

    static void glBlitFramebuffer(int srcX0, int srcY0, int srcX1, int srcY1, int dstX0, int dstY0, int dstX1,
                                  int dstY1, int mask, int filter) {
        if (es)
            GLES32.glBlitFramebuffer(srcX0, srcY0, srcX1, srcY1, dstX0, dstY0, dstX1, dstY1, mask, filter);
        else
            GL41C.glBlitFramebuffer(srcX0, srcY0, srcX1, srcY1, dstX0, dstY0, dstX1, dstY1, mask, filter);
    }

    static void glBufferData(int target, FloatBuffer data, int usage) {
        if (es)
            GLES32.glBufferData(target, data, usage);
        else
            GL41C.glBufferData(target, data, usage);
    }

    static int glCheckFramebufferStatus(int target) {
        return es ? GLES32.glCheckFramebufferStatus(target) : GL41C.glCheckFramebufferStatus(target);
    }

    static void glClear(int mask) {
        if (es)
            GLES32.glClear(mask);
        else
            GL41C.glClear(mask);
    }

    static void glClearColor(float red, float green, float blue, float alpha) {
        if (es)
            GLES32.glClearColor(red, green, blue, alpha);
        else
            GL41C.glClearColor(red, green, blue, alpha);
    }

    static void glClearDepthf(float depth) {
        if (es)
            GLES32.glClearDepthf(depth);
        else
            GL41C.glClearDepthf(depth);
    }

    static void glCompileShader(int shader) {
        if (es)
            GLES32.glCompileShader(shader);
        else
            GL41C.glCompileShader(shader);
    }

    static int glCreateProgram() {
        return es ? GLES32.glCreateProgram() : GL41C.glCreateProgram();
    }

    static int glCreateShader(int type) {
        return es ? GLES32.glCreateShader(type) : GL41C.glCreateShader(type);
    }

    static void glCullFace(int mode) {
        if (es)
            GLES32.glCullFace(mode);
        else
            GL41C.glCullFace(mode);
    }

    static void glDeleteBuffers(int buffer) {
        if (es)
            GLES32.glDeleteBuffers(buffer);
        else
            GL41C.glDeleteBuffers(buffer);
    }

    static void glDeleteFramebuffers(int framebuffer) {
        if (es)
            GLES32.glDeleteFramebuffers(framebuffer);
        else
            GL41C.glDeleteFramebuffers(framebuffer);
    }

    static void glDeleteProgram(int program) {
        if (es)
            GLES32.glDeleteProgram(program);
        else
            GL41C.glDeleteProgram(program);
    }

    static void glDeleteShader(int shader) {
        if (es)
            GLES32.glDeleteShader(shader);
        else
            GL41C.glDeleteShader(shader);
    }

    static void glDeleteTextures(int texture) {
        if (es)
            GLES32.glDeleteTextures(texture);
        else
            GL41C.glDeleteTextures(texture);
    }

    static void glDeleteTextures(int[] textures) {
        if (es)
            GLES32.glDeleteTextures(textures);
        else
            GL41C.glDeleteTextures(textures);
    }

    static void glDeleteVertexArrays(int array) {
        if (es)
            GLES32.glDeleteVertexArrays(array);
        else
            GL41C.glDeleteVertexArrays(array);
    }

    static void glDepthFunc(int func) {
        if (es)
            GLES32.glDepthFunc(func);
        else
            GL41C.glDepthFunc(func);
    }

    static void glDepthMask(boolean flag) {
        if (es)
            GLES32.glDepthMask(flag);
        else
            GL41C.glDepthMask(flag);
    }

    static void glDisable(int target) {
        if (es)
            GLES32.glDisable(target);
        else
            GL41C.glDisable(target);
    }

    static void glDrawArrays(int mode, int first, int count) {
        if (es)
            GLES32.glDrawArrays(mode, first, count);
        else
            GL41C.glDrawArrays(mode, first, count);
    }

    static void glEnable(int target) {
        if (es)
            GLES32.glEnable(target);
        else
            GL41C.glEnable(target);
    }

    static void glEnableVertexAttribArray(int index) {
        if (es)
            GLES32.glEnableVertexAttribArray(index);
        else
            GL41C.glEnableVertexAttribArray(index);
    }

    static void glFramebufferTexture2D(int target, int attachment, int textarget, int texture, int level) {
        if (es)
            GLES32.glFramebufferTexture2D(target, attachment, textarget, texture, level);
        else
            GL41C.glFramebufferTexture2D(target, attachment, textarget, texture, level);
    }

    static void glFrontFace(int mode) {
        if (es)
            GLES32.glFrontFace(mode);
        else
            GL41C.glFrontFace(mode);
    }

    static int glGenBuffers() {
        return es ? GLES32.glGenBuffers() : GL41C.glGenBuffers();
    }

    static void glGenerateMipmap(int target) {
        if (es)
            GLES32.glGenerateMipmap(target);
        else
            GL41C.glGenerateMipmap(target);
    }

    static int glGenFramebuffers() {
        return es ? GLES32.glGenFramebuffers() : GL41C.glGenFramebuffers();
    }

    static int glGenTextures() {
        return es ? GLES32.glGenTextures() : GL41C.glGenTextures();
    }

    static void glGenTextures(int[] textures) {
        if (es)
            GLES32.glGenTextures(textures);
        else
            GL41C.glGenTextures(textures);
    }

    static int glGenVertexArrays() {
        return es ? GLES32.glGenVertexArrays() : GL41C.glGenVertexArrays();
    }

    static int glGetError() {
        return es ? GLES32.glGetError() : GL41C.glGetError();
    }

    static int glGetInteger(int pname) {
        return es ? GLES32.glGetInteger(pname) : GL41C.glGetInteger(pname);
    }

    static int glGetProgrami(int program, int pname) {
        return es ? GLES32.glGetProgrami(program, pname) : GL41C.glGetProgrami(program, pname);
    }

    static String glGetProgramInfoLog(int program, int maxLength) {
        return es ? GLES32.glGetProgramInfoLog(program, maxLength) : GL41C.glGetProgramInfoLog(program, maxLength);
    }

    static int glGetShaderi(int shader, int pname) {
        return es ? GLES32.glGetShaderi(shader, pname) : GL41C.glGetShaderi(shader, pname);
    }

    static String glGetShaderInfoLog(int shader, int maxLength) {
        return es ? GLES32.glGetShaderInfoLog(shader, maxLength) : GL41C.glGetShaderInfoLog(shader, maxLength);
    }

    static String glGetString(int name) {
        return es ? GLES32.glGetString(name) : GL41C.glGetString(name);
    }

    static int glGetUniformLocation(int program, CharSequence name) {
        return es ? GLES32.glGetUniformLocation(program, name) : GL41C.glGetUniformLocation(program, name);
    }

    static boolean glIsShader(int shader) {
        return es ? GLES32.glIsShader(shader) : GL41C.glIsShader(shader);
    }

    static void glLinkProgram(int program) {
        if (es)
            GLES32.glLinkProgram(program);
        else
            GL41C.glLinkProgram(program);
    }

    static void glReadPixels(int x, int y, int width, int height, int format, int type, IntBuffer pixels) {
        if (es)
            GLES32.glReadPixels(x, y, width, height, format, type, pixels);
        else
            GL41C.glReadPixels(x, y, width, height, format, type, pixels);
    }

    static void glScissor(int x, int y, int width, int height) {
        if (es)
            GLES32.glScissor(x, y, width, height);
        else
            GL41C.glScissor(x, y, width, height);
    }

    static void glShaderSource(int shader, CharSequence source) {
        if (es)
            GLES32.glShaderSource(shader, source);
        else
            GL41C.glShaderSource(shader, source);
    }

    static void glTexImage2D(int target, int level, int internalformat, int width, int height, int border,
                             int format, int type, int[] pixels) {
        if (es)
            GLES32.glTexImage2D(target, level, internalformat, width, height, border, format, type, pixels);
        else
            GL41C.glTexImage2D(target, level, internalformat, width, height, border, format, type, pixels);
    }

    static void glTexImage2D(int target, int level, int internalformat, int width, int height, int border,
                             int format, int type, ByteBuffer pixels) {
        if (es)
            GLES32.glTexImage2D(target, level, internalformat, width, height, border, format, type, pixels);
        else
            GL41C.glTexImage2D(target, level, internalformat, width, height, border, format, type, pixels);
    }

    static void glTexImage3D(int target, int level, int internalformat, int width, int height, int depth, int border,
                             int format, int type, ByteBuffer pixels) {
        if (es)
            GLES32.glTexImage3D(target, level, internalformat, width, height, depth, border, format, type, pixels);
        else
            GL41C.glTexImage3D(target, level, internalformat, width, height, depth, border, format, type, pixels);
    }

    static void glTexParameteri(int target, int pname, int param) {
        if (es)
            GLES32.glTexParameteri(target, pname, param);
        else
            GL41C.glTexParameteri(target, pname, param);
    }

    static void glTexSubImage3D(int target, int level, int xoffset, int yoffset, int zoffset, int width, int height,
                                int depth, int format, int type, int[] pixels) {
        if (es)
            GLES32.glTexSubImage3D(target, level, xoffset, yoffset, zoffset, width, height, depth, format, type,
                    pixels);
        else
            GL41C.glTexSubImage3D(target, level, xoffset, yoffset, zoffset, width, height, depth, format, type,
                    pixels);
    }

    static void glUniform1f(int location, float v0) {
        if (es)
            GLES32.glUniform1f(location, v0);
        else
            GL41C.glUniform1f(location, v0);
    }

    static void glUniform1i(int location, int v0) {
        if (es)
            GLES32.glUniform1i(location, v0);
        else
            GL41C.glUniform1i(location, v0);
    }

    static void glUniform3f(int location, float v0, float v1, float v2) {
        if (es)
            GLES32.glUniform3f(location, v0, v1, v2);
        else
            GL41C.glUniform3f(location, v0, v1, v2);
    }

    static void glUniformMatrix4fv(int location, boolean transpose, FloatBuffer value) {
        if (es)
            GLES32.glUniformMatrix4fv(location, transpose, value);
        else
            GL41C.glUniformMatrix4fv(location, transpose, value);
    }

    static void glUseProgram(int program) {
        if (es)
            GLES32.glUseProgram(program);
        else
            GL41C.glUseProgram(program);
    }

    static void glVertexAttribPointer(int index, int size, int type, boolean normalized, int stride, long pointer) {
        if (es)
            GLES32.glVertexAttribPointer(index, size, type, normalized, stride, pointer);
        else
            GL41C.glVertexAttribPointer(index, size, type, normalized, stride, pointer);
    }

    static void glViewport(int x, int y, int width, int height) {
        if (es)
            GLES32.glViewport(x, y, width, height);
        else
            GL41C.glViewport(x, y, width, height);
    }
}
