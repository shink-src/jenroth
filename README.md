# Jenroth

Jenroth is a Java 25 reimplementation of the *Might and Magic VII: For Blood and Honor* game engine, derived from [OpenEnroth](https://github.com/OpenEnroth/OpenEnroth).

> **Note:** Jenroth does **not** include original *Might and Magic VII* game assets. You must supply a licensed copy of the game data files to play.

## Features

- **Vulkan 1.1+ renderer** (default) with full 4:3 high-resolution 3D rendering (`1280×960` default, `F11` borderless fullscreen toggle) and an **OpenGL 4.1 / OpenGL ES 3.2** fallback.
- **FSR 3 Native AA** (`fsr3_native_aa`, enabled by default) — in-engine Vulkan 1.1 fragment-shader implementation using 8-sample Halton(2,3) jitter, depth-reprojected YCoCg variance-clipped temporal accumulation, and AMD FidelityFX RCAS sharpening (`fsr3_sharpness`).
- **Live GPU texture upscaling** (`texture_upscaling`, enabled by default) — real-time AMD EASU-inspired edge-directed anisotropic Lanczos2 upscaling with LOD-aware mipmap blending and palette-aware alpha-weighted sprite reconstruction.
- **Hardware-accelerated Vulkan ray tracing** (`ray_tracing`, disabled by default) — inline `VK_KHR_ray_query` ray tracing for soft sun and point-light shadows, Fresnel water reflections, ray-traced ambient occlusion, and single-bounce indirect lighting.
- **Hardware-accelerated Vulkan path tracing** (`path_tracing`, disabled by default) — multi-bounce Monte Carlo path tracing (`path_tracing_bounces`) with linear-space next-event estimation, global illumination, dielectric water reflections, ACES filmic tone mapping, and an SVGF spatiotemporal wavelet denoiser (`path_tracing_denoise`, enabled by default) featuring albedo demodulation, 16-bit HDR temporal accumulation, and a 4-pass À-Trous edge-stopping filter.
- **LuaJIT scripting & ImGui overlays** for developer tools and debugging.
- **FFmpeg video playback** (via Bytedeco) and **OpenAL audio**.

## Requirements

- **JDK 25+**
- **Maven 3.9+**
- **GPU** with Vulkan 1.1+ (or OpenGL 4.1 / OpenGL ES 3.2) support
- **Original *Might and Magic VII* game data**
- *(Optional)* `glslc` if you modify Vulkan GLSL shaders under `engine/src/main/resources/shaders/vulkan/`

## Building

```bash
mvn package
```

To build and install all modules into your local Maven repository:

```bash
mvn install
```

To also pre-upscale your *Might and Magic VII* textures and sprites offline during the Maven build (recommended when using `texture_upscaling = jscyl`):

```bash
mvn package -Ppre-upscale -Dmm7.data.path=/path/to/mm7
```

## Running

Use the launcher script for your OS (or run the JAR directly):

- **Windows:** `jenroth.cmd` (supports passing `--data-path` and other flags)
- **Linux / macOS:** `./jenroth.sh` (or double-click `jenroth.command` on macOS)

```bash
java -ea -jar app/target/jenroth-app-0.1.0-SNAPSHOT.jar
```

You can pass the MM7 data folder explicitly or via environment variable:

```bash
java -ea -jar app/target/jenroth-app-0.1.0-SNAPSHOT.jar --data-path /path/to/mm7
# or
JENROTH_MM7_PATH=/path/to/mm7 java -ea -jar app/target/jenroth-app-0.1.0-SNAPSHOT.jar
```

Press **F11** in-game to toggle borderless fullscreen mode.

## Configuration & User Data

Default user data locations:

- **Linux:** `~/.jenroth`
- **Windows:** `%USERPROFILE%\Saved Games\Jenroth`
- **macOS:** `~/Library/Application Support/Jenroth`

Settings are stored in `jenroth.ini` (created on first exit). Key `[graphics]` options:

| Key | Default | Description |
| --- | --- | --- |
| `renderer` | `Vulkan` | `Vulkan`, `OpenGL`, or `OpenGLES` |
| `fsr3_native_aa` | `true` | Enable FSR 3 Native AA on Vulkan |
| `fsr3_sharpness` | `0.5` | RCAS sharpening strength (`0.0` – `1.0`) |
| `texture_upscaling` | `gpu` | Texture upscaling mode: `off`, `gpu` (live edge-directed shader), or `jscyl` (AI ncnn upscaling via `io.github.jscyl` with disk caching); legacy `true`/`false` accepted |
| `jscyl_vulkan` | `true` | Use Vulkan GPU acceleration for `jscyl` ncnn upscaling |
| `jscyl_model` | `""` | Optional custom ncnn model base path (without `.param`/`.bin`); empty uses the Maven-packaged model |
| `ray_tracing` | `false` | Enable hardware-accelerated Vulkan ray tracing (requires `VK_KHR_ray_query`) |
| `path_tracing` | `false` | Enable multi-bounce Vulkan path tracing (takes precedence over `ray_tracing`) |
| `path_tracing_bounces` | `3` | Maximum light bounces per path (`1` – `6`) |
| `path_tracing_denoise` | `true` | Enable SVGF spatiotemporal denoiser for path tracing |
| `vsync` | `false` | Vertical sync |
| `fps_limit` | `60` | Frame rate cap (`0` for unlimited) |

## Module Layout

| Module | Description |
| --- | --- |
| `utility` | Core math, streams, memory, strings, and OS helpers |
| `library` | File systems, config, serialization, logging, LOD/image/sound formats, platform interfaces |
| `platform-lwjgl` | SDL3/LWJGL platform implementation (windowing, input, Vulkan surface, OpenGL context) |
| `core` | Shared time and core engine types |
| `engine` | Game engine, GUI, renderer (`VulkanRenderer` / `OpenGLRenderer`), media, audio, scripting |
| `app` | Runnable launcher (`org.jenroth.app.Jenroth`) |
| `tools` | CLI utilities (`LodTool`, `CodeGen`) |
| `game-tests` | Integration and trace test harness |

## License

Jenroth is licensed under the **GNU Lesser General Public License v3.0** — see [LICENSE](LICENSE).

*Might and Magic VII* and all associated game assets are the property of their respective copyright holders.
