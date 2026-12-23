package org.jenroth.engine.graphics.renderer;

import static org.lwjgl.opengl.GL41C.*;
import static org.jenroth.engine.graphics.renderer.Gl.glAttachShader;
import static org.jenroth.engine.graphics.renderer.Gl.glCompileShader;
import static org.jenroth.engine.graphics.renderer.Gl.glCreateProgram;
import static org.jenroth.engine.graphics.renderer.Gl.glCreateShader;
import static org.jenroth.engine.graphics.renderer.Gl.glDeleteProgram;
import static org.jenroth.engine.graphics.renderer.Gl.glDeleteShader;
import static org.jenroth.engine.graphics.renderer.Gl.glGetProgramInfoLog;
import static org.jenroth.engine.graphics.renderer.Gl.glGetProgrami;
import static org.jenroth.engine.graphics.renderer.Gl.glGetShaderInfoLog;
import static org.jenroth.engine.graphics.renderer.Gl.glGetShaderi;
import static org.jenroth.engine.graphics.renderer.Gl.glGetUniformLocation;
import static org.jenroth.engine.graphics.renderer.Gl.glIsShader;
import static org.jenroth.engine.graphics.renderer.Gl.glLinkProgram;
import static org.jenroth.engine.graphics.renderer.Gl.glShaderSource;
import static org.jenroth.engine.graphics.renderer.Gl.glUseProgram;
import static org.jenroth.library.logger.Logger.mmError;
import static org.jenroth.library.logger.Logger.mmInfo;

import java.nio.charset.StandardCharsets;
import java.util.List;

import org.jenroth.library.filesystem.FileSystem;
import org.jenroth.library.preprocessor.Preprocessor;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.string.Format;

/**
 * Class for loading in and building gl shaders.
 *
 * <p>Code derived from: https://learnopengl.com/code_viewer_gh.php?code=includes/learnopengl/shader.h
 */
public final class OpenGLShader implements AutoCloseable {
    private int id = 0;
    private String paths = "";

    public boolean isValid() {
        return id != 0;
    }

    /**
     * Compiles and links a shader program. Errors are logged.
     *
     * @param vertSource                    Vertex shader source.
     * @param fragSource                    Fragment shader source.
     * @param openGLES                      Whether to build for OpenGL ES.
     * @param pwd                           {@code FileSystem} for resolving includes.
     * @return                              Whether the program was built. This shader is unchanged otherwise.
     */
    public boolean load(Blob vertSource, Blob fragSource, boolean openGLES, FileSystem pwd) {
        int vertex = loadShader(vertSource, GL_VERTEX_SHADER, openGLES, pwd);
        if (vertex == 0)
            return false;

        int fragment = loadShader(fragSource, GL_FRAGMENT_SHADER, openGLES, pwd);
        if (fragment == 0) {
            glDeleteShader(vertex);
            return false;
        }

        int result = glCreateProgram();
        glAttachShader(result, vertex);
        glAttachShader(result, fragment);
        glLinkProgram(result);

        // delete the shaders as they're linked into our program now and no longer necessery
        glDeleteShader(vertex);
        glDeleteShader(fragment);

        String errors = compileErrors(result);
        if (!errors.isEmpty()) {
            mmError("Could not link shader program '{}+{}':\n{}", vertSource.displayPath(), fragSource.displayPath(),
                    errors);
            glDeleteProgram(result);
            return false;
        }

        id = result;
        paths = Format.format("{}+{}", vertSource.displayPath(), fragSource.displayPath());
        return true;
    }

    public void release() {
        if (id == 0)
            return;

        glDeleteProgram(id);
        id = 0;
    }

    @Override
    public void close() {
        release();
    }

    public int uniformLocation(String name) {
        assert isValid();

        int location = glGetUniformLocation(id, name);
        if (location == -1)
            mmError("Uniform '{}' not found in shader program '{}'", name, paths);
        return location;
    }

    // No attribLocation() - use vertex buffers.

    public void use() {
        assert isValid();

        glUseProgram(id);
    }

    public void unuse() {
        glUseProgram(0);
    }

    private static String compileErrors(int shader) {
        boolean success;
        String infoLog = "";
        if (glIsShader(shader)) {
            success = glGetShaderi(shader, GL_COMPILE_STATUS) != GL_FALSE;
            if (!success)
                infoLog = glGetShaderInfoLog(shader, 2048);
        } else {
            success = glGetProgrami(shader, GL_LINK_STATUS) != GL_FALSE;
            if (!success)
                infoLog = glGetProgramInfoLog(shader, 2048);
        }

        if (success)
            return "";
        return infoLog.isEmpty() ? "Unknown error" : infoLog;
    }

    private static String preprocess(Blob source, boolean openGLES, FileSystem pwd) {
        // Preprocess source with version and GL_ES define in preamble.
        String preamble = openGLES ? "#version 320 es\n#define GL_ES\n" : "#version 410 core\n";
        Blob result = Preprocessor.preprocess(source, pwd, preamble, List.of("version", "extension"));
        return new String(result.toByteArray(), StandardCharsets.UTF_8);
    }

    private static int loadShader(Blob source, int type, boolean openGLES, FileSystem pwd) {
        assert pwd != null;

        String preprocessedSource;
        try {
            preprocessedSource = preprocess(source, openGLES, pwd);
        } catch (RuntimeException e) {
            mmError("Could not preprocess shader '{}': {}", source.displayPath(), e.getMessage());
            return 0;
        }

        // Compile shader.
        int result = glCreateShader(type);
        glShaderSource(result, preprocessedSource);
        glCompileShader(result);

        String errors = compileErrors(result);
        if (!errors.isEmpty()) {
            mmError("Could not compile shader '{}':\n{}", source.displayPath(), errors);
            glDeleteShader(result);
            return 0;
        }

        mmInfo("Loaded shader '{}'.", source.displayPath());
        return result;
    }
}
