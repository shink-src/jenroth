package org.jenroth.platform.sdl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.lwjgl.sdl.SDLKeyboard.SDL_TextInputActive;
import static org.lwjgl.sdl.SDLLog.*;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jenroth.library.color.Color;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.image.RgbaImage;
import org.jenroth.library.logger.LogLevel;
import org.jenroth.library.logger.LogSource;
import org.jenroth.library.logger.Logger;
import org.jenroth.library.platform.Platform;
import org.jenroth.library.platform.PlatformOpenGLContext;
import org.jenroth.library.platform.PlatformOpenGLOptions;
import org.jenroth.library.platform.PlatformOpenGLProfile;
import org.jenroth.library.platform.PlatformWindow;
import org.jenroth.library.platform.PlatformWindowMode;

public class SdlPlatformTest {
    private Platform platform;
    private PlatformWindow window;

    @BeforeEach
    void setUp() {
        platform = Platform.createStandardPlatform();
        window = platform.createWindow();
        assumeTrue(window != null, "SDL can't create a window here");
    }

    @AfterEach
    void tearDown() {
        if (window != null)
            window.close();
        platform.close();
    }

    @Test
    void standardPlatformIsSdl() {
        assertTrue(platform instanceof SdlPlatform);
        assertFalse(platform.displayGeometries().isEmpty());
        assertTrue(platform.tickCount() >= 0);
    }

    @Test
    void textInputCanBeToggled() {
        window.setTextInputEnabled(true);
        assertTrue(SDL_TextInputActive(window.nativeHandle()));

        window.setTextInputEnabled(false);
        assertFalse(SDL_TextInputActive(window.nativeHandle()));
    }

    @Test
    void windowProperties() {
        assertFalse(window.isVisible());

        window.setTitle("Jenroth");
        assertEquals("Jenroth", window.title());

        window.resize(new Sizei(320, 240));
        assertEquals(new Sizei(320, 240), window.size());

        window.setResizable(true);
        assertTrue(window.isResizable());
        window.setResizable(false);
        assertFalse(window.isResizable());

        window.setWindowMode(PlatformWindowMode.WINDOW_MODE_BORDERLESS);
        assertEquals(PlatformWindowMode.WINDOW_MODE_BORDERLESS, window.windowMode());
        window.setWindowMode(PlatformWindowMode.WINDOW_MODE_WINDOWED);
        assertEquals(PlatformWindowMode.WINDOW_MODE_WINDOWED, window.windowMode());

        window.setIcon(RgbaImage.solid(new Color(255, 0, 0, 255), 16, 16));
    }

    @Test
    void openGLContext() {
        PlatformOpenGLOptions options = new PlatformOpenGLOptions();
        options.versionMajor = 4;
        options.versionMinor = 1;
        options.profile = PlatformOpenGLProfile.GL_PROFILE_CORE;

        PlatformOpenGLContext context = window.createOpenGLContext(options);
        assumeTrue(context != null, "No OpenGL 4.1 here");

        assertTrue(context.bind());
        assertNotEquals(0, context.getProcAddress("glClear"));
        context.swapBuffers();
        assertTrue(context.unbind());
    }

    @Test
    @SuppressWarnings("try") // The logger only needs to be installed for the duration of the block.
    void sdlLogging() {
        LogSource source = SdlPlatformSharedState.logCategory().source();
        LogLevel level = source.level();
        List<String> messages = new ArrayList<>();
        try (Logger logger = new Logger(LogLevel.LOG_TRACE,
                (category, messageLevel, message) -> messages.add(category.name() + " " + messageLevel + " " + message))) {
            source.setLevel(LogLevel.LOG_TRACE);
            assertEquals(LogLevel.LOG_TRACE, source.level());

            SDL_LogError(SDL_LOG_CATEGORY_APPLICATION, "boom");
            SDL_LogWarn(SDL_LOG_CATEGORY_ASSERT, "failed assertion");
        } finally {
            source.setLevel(level);
        }

        assertEquals(List.of("sdl LOG_ERROR boom", "sdl LOG_CRITICAL failed assertion"), messages);
    }
}
