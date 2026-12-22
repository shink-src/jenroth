package org.jenroth.platform.sdl;

import static org.lwjgl.sdl.SDLLog.*;

import org.jenroth.library.logger.LogLevel;
import org.jenroth.library.logger.LogSource;

final class SdlLogSource implements LogSource {
    @Override
    public LogLevel level() {
        // SDL_LOG_CATEGORY_CUSTOM has no priority of its own, so this returns SDL's default priority.
        return SdlEnumTranslation.translateSdlLogLevel(SDL_GetLogPriority(SDL_LOG_CATEGORY_CUSTOM));
    }

    @Override
    public void setLevel(LogLevel logLevel) {
        int assertPriority = SDL_GetLogPriority(SDL_LOG_CATEGORY_ASSERT);

        // Sets the single default priority inside SDL. Per-category calls would instead build a list of
        // category-priority pairs that SDL then traverses on every log call.
        SDL_SetLogPriorities(SdlEnumTranslation.translatePlatformLogLevel(logLevel));

        SDL_SetLogPriority(SDL_LOG_CATEGORY_ASSERT, assertPriority);
    }
}
