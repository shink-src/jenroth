package org.jenroth.library.platform;

public interface PlatformOpenGLContext extends PlatformHandle {
    boolean bind();

    boolean unbind();

    long nativeHandle();

    void swapBuffers();

    /**
     * @param name                          Name of an OpenGL function.
     * @return                              Address of the function, or {@code 0} if there is no such function.
     */
    long getProcAddress(String name);
}
