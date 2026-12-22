# Porting conventions

This is the rulebook for porting OpenEnroth's C++ sources to Java. The C++ tree stays untouched and is the reference.
Behaviour must match the C++ code, including its quirks. `HACKING.md` naming and style rules apply to Java too.

## Building

```powershell
$env:JAVA_HOME = 'D:\Dev\scoop\apps\temurin25-jdk\current'   # Any JDK 25 works.
& 'D:\Dev\scoop\apps\maven\current\bin\mvn.cmd' -f java\pom.xml verify
```

`mvn -pl engine -am verify` builds one module and what it depends on. Windows natives are the default, Linux and macOS
natives are picked by OS profiles.

## Modules and packages

| C++ | Maven module | Java package |
|---|---|---|
| `src/Utility` | `utility` | `org.jenroth.utility[.memory\|.streams\|.string\|.math\|.system]` |
| `src/Library/<X>` | `library` | `org.jenroth.library.<x>` |
| `src/Library/Platform/Sdl` | `platform-lwjgl` | `org.jenroth.platform.sdl` |
| `src/Core/<X>` | `core` | `org.jenroth.core.<x>` |
| `src/Engine/<...>` | `engine` | `org.jenroth.engine.<...>` |
| `src/GUI`, `src/Application`, `src/Arcomage`, `src/Io`, `src/Media`, `src/Scripting` | `engine` | `org.jenroth.<gui\|application\|arcomage\|io\|media\|scripting>` |
| `src/Bin/Jenroth` | `app` | `org.jenroth.app` |
| `src/Bin/LodTool`, `src/Bin/CodeGen` | `tools` | `org.jenroth.tools.<lodtool\|codegen>` |
| `test/Testing`, `test/Bin/GameTest` | `game-tests` | `org.jenroth.testing`, `org.jenroth.gametest` |
| `resources/shaders`, `resources/scripts` | `engine` | `src/main/resources/shaders`, `.../scripts` |
| `resources/data`, `resources/images` | `engine` | packaged from `java/resources` |
| `test/Data` | - | `java/test/Data` |

Package names are the C++ directory names in lower case. `Library/FileSystem/Memory` is
`org.jenroth.library.filesystem.memory`.

## Files and names

* A header and source pair becomes one top-level class named after the primary type, `Actor.h` and `Actor.cpp` become
  `Actor.java`. Extra types in the header become their own files, unless they're small and only used by the primary
  type, then they nest.
* A header of free functions becomes a `final` class with static methods, named after the file. A namespace like `ascii`
  becomes a class `Ascii`.
* Keep class, method, field and enum constant names exactly as in C++, including the odd ones. Renaming is for later.
  When a name would shadow a `java.lang` or `java.util` type, prefix it, `Exception` is `OeException` and `Random.h` is
  `EngineRandom`.
* Keep the `//----- (0x...)` offset markers.

## Globals

A global declared in `X.h` is a `public static` field of the class for `X.h`, under the same name, like `Party.pParty`,
`Engine.engine`, `Renderer.render` or `IndoorLocation.pIndoor`. Use `import static` so that call sites read like the C++
ones. A function-local `static` becomes a private static field named `<function>_<name>`.

## Integers, floats and overflow

| C++ | Java field or variable |
|---|---|
| `int8_t`, `int16_t`, `int`, `int64_t` | `byte`, `short`, `int`, `long` |
| `uint8_t`, `uint16_t` | `int`, masked with `& 0xFF` or `& 0xFFFF` wherever C++ would wrap |
| `uint32_t` used as bits, ids or flags | `int`, with `Integer.compareUnsigned` and friends where order matters |
| `uint32_t` used as a number, like gold | `long` |
| `uint64_t` | `long` with `Long.compareUnsigned` and friends |
| `char` in binary data | `byte` |

Signed fields keep their C++ width, so that compound assignment (`hp += 5`) truncates the same way. Signed division,
`%` and `>>` behave the same in both languages. A C++ `>>` on an unsigned value is `>>>`.

Keep `float` math in `float`. If C++ promotes to `double` through a double literal or a `double` function, do the same.
`std::round` rounds halves away from zero and `Math.round` doesn't, use `MathUtils.round`. `static_cast<int>(f)` is
`(int) f`. Use `utility.math.TrigTableLookup` wherever C++ uses `TrigLut`, never `Math.sin` or `Math.cos` as a
replacement.

## Enums

Java enums implement `IntEnum` and carry the C++ value:

```java
public enum DamageType implements IntEnum {
    DAMAGE_FIRE(0),
    DAMAGE_AIR(1);

    private final int _value;
    DamageType(int value) { _value = value; }
    @Override public int value() { return _value; }

    public static DamageType of(int value) { return IntEnum.of(DamageType.class, value); }
}
```

`std::to_underlying(x)` is `x.value()` and `static_cast<DamageType>(i)` is `DamageType.of(i)`. Never use `ordinal()`
for a C++ value. `using enum X;` becomes `import static` at the use site.

When C++ casts arbitrary numbers into the enum, so that values without a name are legal (`SoundId` is one), use a
`record SoundId(int value) implements IntEnum` instead. It has a nested `Values` class with the `int` constants, for
`switch` labels, and a `public static final SoundId` constant for each of them.

## Serialized names

`MM_DEFINE_ENUM_SERIALIZATION_FUNCTIONS(T, ...)` becomes a `public static final EnumSerializer<T> SERIALIZER` in `T`,
built with `.register()`. When the C++ definition lives outside the file of `T`, as for `PlatformKey` in `Core`, the
serializer goes into the matching class with an empty `init()` method, and classes that serialize `T` through
`Serialization` call it from their static initializer.

## Flags, segments and indexed arrays

* `MM_DECLARE_FLAGS(EngineFlags, EngineFlag)` becomes an enum `EngineFlag implements IntEnum` whose values are the
  bits, plus `Flags<EngineFlag>` wherever C++ says `EngineFlags`. `Flags` is immutable, `flags |= X` is
  `flags = flags.with(X)`, `flags &= ~X` is `flags = flags.without(X)` and `flags & X` is `flags.has(X)`.
* `Segment<T>` is `Segment<T>` from `utility`, an inclusive range.
* `IndexedArray<T, First, Last>` is `IndexedArray<K, V>` from `utility`, indexed by enum or int.

## Value types and structs

* Small value types (`Vec3f`, `Color`, `Pid`, `Duration`, `Time`, `Recti`) are records, so assigning them copies them
  like in C++. A C++ mutation `pos.x += 1` becomes `pos = pos.withX(pos.x() + 1)`.
* Big structs (`Actor`, `Character`, `SpriteObject`, `BLVFace`) are mutable classes. Every place where C++ copies one by
  value needs an explicit `copy()` call. A C++ reference or pointer to an element is a plain Java reference.
* `std::vector` and `std::deque` are `ArrayList`, or primitive arrays when fixed-size. `std::array<T, N>` is `T[]`
  filled with objects. `std::map` is `TreeMap`. A `std::unordered_map` that is ever iterated is a `LinkedHashMap`.
* Out parameters become a returned record. `std::optional<T>` return values are `Optional<T>`, optional fields are
  nullable references.

## Strings

`std::string` holding UTF-8 is `String`. Bytes from game files are decoded with the encoding that C++ uses for them,
see `utility.string.Encoding`. `split` keeps empty chunks, see `utility.string.Split`. Case folding in `ascii` is ASCII
only, never use `String.toLowerCase()` for it.

`fmt::format("{} of {:02}", a, b)` is `Format.format("{} of {:02}", a, b)` and the logger takes the same format strings.

## Binary data

Game files are little-endian. `library.binary.BinaryReader` and `BinaryWriter` replace `memcpy` into packed structs.
Every packed C++ struct becomes a class with a `SIZE` constant equal to its `static_assert(sizeof(...))`, a
`static read(BinaryReader)` and a `write(BinaryWriter)`. A test checks that `read` consumes exactly `SIZE` bytes and
that `write` reproduces them. `snapshot` and `reconstruct` functions keep their names.

`Blob` is immutable bytes plus a `displayPath`. `subBlob` shares the memory.

## Random numbers

Only `library.random` engines and the `grng`/`vrng` globals. Never `java.util.Random`, `ThreadLocalRandom` or
`Math.random()`. `MersenneTwisterRandomEngine` reproduces `std::mt19937`, so saved games and traces stay deterministic.
Call the engine in the same order as C++. Java evaluates operands left to right, while C++ leaves the order of function
arguments unspecified, so when two random calls sit in one C++ argument list, check the C++ behaviour and order them.

## Errors

`throw Exception("...{}", x)` is `throw new OeException("...{}", x)`. All errors are unchecked. A C++ `assert` is a Java
`assert`, and the launcher and tests enable assertions, as C++ builds keep them in release. RAII becomes
try-with-resources. `std::unique_ptr` is a plain reference, call `close()` if it owns native resources.

## Third-party libraries

| C++ | Java |
|---|---|
| SDL3 | LWJGL `org.lwjgl.sdl` in `platform-lwjgl`, behind `library.platform` interfaces |
| OpenGL, glad | LWJGL `org.lwjgl.opengl` |
| OpenAL | LWJGL `org.lwjgl.openal` |
| FFmpeg | `org.bytedeco.ffmpeg` (LGPL build) |
| LuaJIT, sol2 | LuaJava with LuaJIT (`party.iroiro.luajava`) |
| Dear ImGui | `imgui-java`, which includes SDL3 and OpenGL3 backends |
| glm | JOML |
| nlohmann json | Jackson |
| zlib | `java.util.zip` |
| libpng | `javax.imageio` |
| CLI11 | picocli |
| spdlog | `library.logger` |
| cmrc | classpath resources |
| googletest | JUnit 5 |

## Tests

`Tests/Foo_ut.cpp` becomes `src/test/java/.../FooTest.java` in the matching package, with one `@Test` per `TEST`, named
like the C++ test. `EXPECT_EQ` is `assertEquals`. Tests never depend on game data. Anything that does lives in
`game-tests` and reads the data path from `JENROTH_MM7_PATH`.

## Unported code and parallel work

A class or method that isn't ported yet is never faked. Where code must reference it, declare the signature in its
owning class and throw `NotPortedException`, then record it as `partial` in PORTING_STATUS.md. Own the packages of your
workstream, and keep changes to other packages small and additive. Update only your own rows of PORTING_STATUS.md.
