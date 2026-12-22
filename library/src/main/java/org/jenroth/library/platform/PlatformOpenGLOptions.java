package org.jenroth.library.platform;

/** Attributes of the OpenGL context to create, a value of {@code -1} means "platform default". */
public final class PlatformOpenGLOptions {
    public int versionMajor = -1;
    public int versionMinor = -1;
    public PlatformOpenGLProfile profile = PlatformOpenGLProfile.GL_PROFILE_CORE;

    public PlatformVSyncMode vsyncMode = PlatformVSyncMode.GL_VSYNC_ADAPTIVE;
    public boolean doubleBuffered = true;

    public int depthBits = -1;
    public int stencilBits = -1;
}
