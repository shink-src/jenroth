package org.jenroth.core.trace;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import org.jenroth.core.serialization.PlatformKeySerialization;
import org.jenroth.library.config.ConfigPatch;
import org.jenroth.library.config.ConfigPatchEntry;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.library.geometry.Vec3i;
import org.jenroth.library.json.Json;
import org.jenroth.library.json.JsonSerializer;
import org.jenroth.library.json.JsonSerializers;
import org.jenroth.library.json.JsonStructSerializer;
import org.jenroth.library.platform.PlatformEvent;
import org.jenroth.library.platform.PlatformEventType;
import org.jenroth.library.platform.PlatformKeyEvent;
import org.jenroth.library.platform.PlatformModifier;
import org.jenroth.library.platform.PlatformMouseButton;
import org.jenroth.library.platform.PlatformMouseEvent;
import org.jenroth.library.platform.PlatformMoveEvent;
import org.jenroth.library.platform.PlatformResizeEvent;
import org.jenroth.library.platform.PlatformWheelEvent;
import org.jenroth.library.platform.PlatformWindow;
import org.jenroth.library.platform.PlatformWindowEvent;
import org.jenroth.library.serialization.CaseSensitivity;
import org.jenroth.library.serialization.EnumSerializer;
import org.jenroth.library.serialization.FlagsSerializer;
import org.jenroth.utility.OeException;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.string.Transformations;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.NullNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import static org.jenroth.library.platform.PlatformEventType.*;

public class EventTrace {
    public EventTraceHeader header = new EventTraceHeader();
    public List<PlatformEvent> events = new ArrayList<>();

    private static final EnumSerializer<PlatformEventType> EVENT_TYPE =
            EnumSerializer.builder(PlatformEventType.class, CaseSensitivity.CASE_SENSITIVE)
                    .add(EVENT_KEY_PRESS, "keyPress")
                    .add(EVENT_KEY_RELEASE, "keyRelease")
                    .add(EVENT_GAMEPAD_CONNECTED, "gamepadConnected")
                    .add(EVENT_GAMEPAD_DISCONNECTED, "gamepadDisconnected")
                    .add(EVENT_MOUSE_BUTTON_PRESS, "mouseButtonPress")
                    .add(EVENT_MOUSE_BUTTON_RELEASE, "mouseButtonRelease")
                    .add(EVENT_MOUSE_MOVE, "mouseMove")
                    .add(EVENT_MOUSE_WHEEL, "mouseWheel")
                    .add(EVENT_WINDOW_MOVE, "windowMove")
                    .add(EVENT_WINDOW_RESIZE, "windowResize")
                    .add(EVENT_WINDOW_ACTIVATE, "windowActivate")
                    .add(EVENT_WINDOW_DEACTIVATE, "windowDeactivate")
                    .add(EVENT_WINDOW_CLOSE_REQUEST, "windowCloseRequest")
                    .add(EVENT_PAINT, "paint")
                    .build();

    private static final EnumSerializer<PlatformMouseButton> MOUSE_BUTTON =
            EnumSerializer.builder(PlatformMouseButton.class, CaseSensitivity.CASE_SENSITIVE)
                    .add(PlatformMouseButton.BUTTON_NONE, "none")
                    .add(PlatformMouseButton.BUTTON_LEFT, "left")
                    .add(PlatformMouseButton.BUTTON_MIDDLE, "middle")
                    .add(PlatformMouseButton.BUTTON_RIGHT, "right")
                    .build();

    private static final FlagsSerializer<PlatformMouseButton> MOUSE_BUTTONS =
            MOUSE_BUTTON.flags("PlatformMouseButtons");

    private static final FlagsSerializer<PlatformModifier> MODIFIERS =
            EnumSerializer.builder(PlatformModifier.class, CaseSensitivity.CASE_SENSITIVE)
                    .add(PlatformModifier.MOD_SHIFT, "shift")
                    .add(PlatformModifier.MOD_CTRL, "ctrl")
                    .add(PlatformModifier.MOD_ALT, "alt")
                    .add(PlatformModifier.MOD_META, "meta")
                    .add(PlatformModifier.MOD_NUM, "num")
                    .build()
                    .flags("PlatformModifiers");

    private static final JsonStructSerializer<Vec2i> POINT = JsonStructSerializer.builder(Vec2i.class, Vec2i::new)
            .wither("x", Vec2i::x, Vec2i::withX, JsonSerializers.INT)
            .wither("y", Vec2i::y, Vec2i::withY, JsonSerializers.INT)
            .build();

    private static final JsonStructSerializer<Sizei> SIZE = JsonStructSerializer.builder(Sizei.class, Sizei::new)
            .wither("w", Sizei::w, Sizei::withW, JsonSerializers.INT)
            .wither("h", Sizei::h, Sizei::withH, JsonSerializers.INT)
            .build();

    private static final JsonStructSerializer<Vec3i> VEC3 = JsonStructSerializer.builder(Vec3i.class, Vec3i::new)
            .wither("x", Vec3i::x, (v, x) -> new Vec3i(x, v.y(), v.z()), JsonSerializers.INT)
            .wither("y", Vec3i::y, (v, y) -> new Vec3i(v.x(), y, v.z()), JsonSerializers.INT)
            .wither("z", Vec3i::z, (v, z) -> new Vec3i(v.x(), v.y(), z), JsonSerializers.INT)
            .build();

    private static final JsonStructSerializer<PlatformEvent> EVENT = eventBuilder(PlatformEvent.class,
            PlatformEvent::new).build();

    private static final JsonStructSerializer<PlatformKeyEvent> KEY_EVENT;

    static {
        PlatformKeySerialization.init();
        KEY_EVENT = eventBuilder(PlatformKeyEvent.class, PlatformKeyEvent::new)
                .member("key", e -> e.key, (e, v) -> e.key = v,
                        JsonSerializers.lexical(PlatformKeySerialization.SERIALIZER))
                .member("mods", e -> e.mods, (e, v) -> e.mods = v, JsonSerializers.lexical(MODIFIERS))
                .member("isAutoRepeat", e -> e.isAutoRepeat, (e, v) -> e.isAutoRepeat = v, JsonSerializers.BOOL)
                .build();
    }

    private static final JsonStructSerializer<PlatformMouseEvent> MOUSE_EVENT =
            eventBuilder(PlatformMouseEvent.class, PlatformMouseEvent::new)
                    .member("button", e -> e.button, (e, v) -> e.button = v, JsonSerializers.lexical(MOUSE_BUTTON))
                    .member("buttons", e -> e.buttons, (e, v) -> e.buttons = v,
                            JsonSerializers.lexical(MOUSE_BUTTONS))
                    .member("pos", e -> e.pos, (e, v) -> e.pos = v, POINT)
                    .member("isDoubleClick", e -> e.isDoubleClick, (e, v) -> e.isDoubleClick = v,
                            JsonSerializers.BOOL)
                    .build();

    private static final JsonStructSerializer<PlatformWheelEvent> WHEEL_EVENT =
            eventBuilder(PlatformWheelEvent.class, PlatformWheelEvent::new)
                    .member("angleDelta", e -> e.angleDelta, (e, v) -> e.angleDelta = v, POINT)
                    .build();

    private static final JsonStructSerializer<PlatformMoveEvent> MOVE_EVENT =
            eventBuilder(PlatformMoveEvent.class, PlatformMoveEvent::new)
                    .member("pos", e -> e.pos, (e, v) -> e.pos = v, POINT)
                    .build();

    private static final JsonStructSerializer<PlatformResizeEvent> RESIZE_EVENT =
            eventBuilder(PlatformResizeEvent.class, PlatformResizeEvent::new)
                    .member("size", e -> e.size, (e, v) -> e.size = v, SIZE)
                    .build();

    private static final JsonStructSerializer<PlatformWindowEvent> WINDOW_EVENT =
            eventBuilder(PlatformWindowEvent.class, PlatformWindowEvent::new).build();

    private static final JsonStructSerializer<PaintEvent> PAINT_EVENT =
            eventBuilder(PaintEvent.class, PaintEvent::new)
                    .member("tickCount", e -> e.tickCount, (e, v) -> e.tickCount = v, JsonSerializers.LONG)
                    .member("randomState", e -> e.randomState, (e, v) -> e.randomState = v, JsonSerializers.INT)
                    .build();

    private static final JsonStructSerializer<ConfigPatchEntry> CONFIG_ENTRY =
            JsonStructSerializer.builder(ConfigPatchEntry.class, () -> new ConfigPatchEntry("", "", ""))
                    .wither("section", ConfigPatchEntry::section,
                            (e, v) -> new ConfigPatchEntry(v, e.key(), e.value()), JsonSerializers.STRING)
                    .wither("key", ConfigPatchEntry::key,
                            (e, v) -> new ConfigPatchEntry(e.section(), v, e.value()), JsonSerializers.STRING)
                    .wither("value", ConfigPatchEntry::value,
                            (e, v) -> new ConfigPatchEntry(e.section(), e.key(), v), JsonSerializers.STRING)
                    .build();

    private static final JsonSerializer<List<ConfigPatchEntry>> CONFIG_ENTRIES = JsonSerializers.list(CONFIG_ENTRY);

    private static final JsonStructSerializer<EventTraceCharacterState> CHARACTER_STATE =
            JsonStructSerializer.builder(EventTraceCharacterState.class, EventTraceCharacterState::new)
                    .member("hp", s -> s.hp, (s, v) -> s.hp = v, JsonSerializers.INT)
                    .member("mp", s -> s.mp, (s, v) -> s.mp = v, JsonSerializers.INT)
                    .member("might", s -> s.might, (s, v) -> s.might = v, JsonSerializers.INT)
                    .member("intelligence", s -> s.intelligence, (s, v) -> s.intelligence = v, JsonSerializers.INT)
                    .member("personality", s -> s.personality, (s, v) -> s.personality = v, JsonSerializers.INT)
                    .member("endurance", s -> s.endurance, (s, v) -> s.endurance = v, JsonSerializers.INT)
                    .member("accuracy", s -> s.accuracy, (s, v) -> s.accuracy = v, JsonSerializers.INT)
                    .member("speed", s -> s.speed, (s, v) -> s.speed = v, JsonSerializers.INT)
                    .member("luck", s -> s.luck, (s, v) -> s.luck = v, JsonSerializers.INT)
                    .member("equipment", s -> s.equipment, (s, v) -> s.equipment = v,
                            JsonSerializers.list(JsonSerializers.STRING))
                    .member("backpack", s -> s.backpack, (s, v) -> s.backpack = v,
                            JsonSerializers.list(JsonSerializers.STRING))
                    .build();

    private static final JsonStructSerializer<EventTraceGameState> GAME_STATE =
            JsonStructSerializer.builder(EventTraceGameState.class, EventTraceGameState::new)
                    .member("locationName", s -> s.locationName, (s, v) -> s.locationName = v, JsonSerializers.STRING)
                    .member("partyPosition", s -> s.partyPosition, (s, v) -> s.partyPosition = v, VEC3)
                    .member("characters", s -> s.characters, (s, v) -> s.characters = v,
                            JsonSerializers.list(CHARACTER_STATE))
                    .build();

    private static final JsonStructSerializer<EventTraceHeader> HEADER =
            JsonStructSerializer.builder(EventTraceHeader.class, EventTraceHeader::new)
                    .member("saveFileSize", h -> h.saveFileSize, (h, v) -> h.saveFileSize = v, JsonSerializers.INT)
                    .member("config", h -> h.config.entries(), (h, v) -> h.config = ConfigPatch.fromEntries(v),
                            CONFIG_ENTRIES)
                    .member("startState", h -> h.startState, (h, v) -> h.startState = v, GAME_STATE)
                    .member("endState", h -> h.endState, (h, v) -> h.endState = v, GAME_STATE)
                    .member("afterLoadRandomState", h -> h.afterLoadRandomState, (h, v) -> h.afterLoadRandomState = v,
                            JsonSerializers.INT)
                    .build();

    private static <T extends PlatformEvent> JsonStructSerializer.Builder<T> eventBuilder(Class<T> type,
                                                                                          Supplier<T> constructor) {
        return JsonStructSerializer.builder(type, constructor)
                .member("type", e -> e.type, (e, v) -> e.type = v, JsonSerializers.lexical(EVENT_TYPE));
    }

    /**
     * Normalizes trace json text for comparison - unifies line endings and drops trailing newlines.
     *
     * @param text                          Trace json text.
     * @return                              Normalized json text.
     */
    public static String normalizeJson(String text) {
        // Traces saved by a Windows editor can have CRLF line endings.
        String result = Transformations.replaceAll(text, "\r\n", "\n");

        // Also drop trailing newlines. Vim always adds a newline, but retracing removes it.
        int end = result.length();
        while (end > 0 && result.charAt(end - 1) == '\n')
            end--;

        return result.substring(0, end);
    }

    public static Blob toJsonBlob(EventTrace trace) {
        ObjectNode json = JsonNodeFactory.instance.objectNode();
        json.set("header", HEADER.toJson(trace.header));
        ArrayNode events = json.putArray("trace");
        for (PlatformEvent event : trace.events)
            events.add(eventToJson(event));
        return Blob.fromString(Json.dump(json, 4));
    }

    /**
     * @param blob                          Trace json.
     * @param window                        Window to set in the window events of the trace.
     * @return                              Parsed trace.
     * @throws OeException                  If {@code blob} isn't a valid trace.
     */
    public static EventTrace fromJsonBlob(Blob blob, PlatformWindow window) {
        JsonNode json = Json.parse(blob);
        if (!json.isObject())
            throw new OeException("Cannot deserialize json value '{}' as type EventTrace", Json.dump(json));

        EventTrace result = new EventTrace();
        if (json.has("header"))
            result.header = HEADER.fromJson(json.get("header"));
        if (json.has("trace")) {
            JsonNode events = json.get("trace");
            if (!events.isArray())
                throw new OeException("Cannot deserialize json value '{}' as event array", Json.dump(events));
            for (JsonNode element : events)
                result.events.add(eventFromJson(element));
        }

        for (PlatformEvent event : result.events)
            if (event instanceof PlatformWindowEvent windowEvent)
                windowEvent.window = window;

        return result;
    }

    public static boolean isTraceable(PlatformEvent event) {
        return serializerFor(event.type) != null;
    }

    public static PlatformEvent cloneEvent(PlatformEvent event) {
        assert isTraceable(event);

        PlatformEvent result = switch (event) {
            case PlatformKeyEvent key -> {
                PlatformKeyEvent copy = new PlatformKeyEvent();
                copy.key = key.key;
                copy.mods = key.mods;
                copy.isAutoRepeat = key.isAutoRepeat;
                yield copy;
            }
            case PlatformMouseEvent mouse -> {
                PlatformMouseEvent copy = new PlatformMouseEvent();
                copy.button = mouse.button;
                copy.buttons = mouse.buttons;
                copy.pos = mouse.pos;
                copy.rel = mouse.rel;
                copy.isDoubleClick = mouse.isDoubleClick;
                yield copy;
            }
            case PlatformWheelEvent wheel -> {
                PlatformWheelEvent copy = new PlatformWheelEvent();
                copy.angleDelta = wheel.angleDelta;
                yield copy;
            }
            case PlatformMoveEvent move -> {
                PlatformMoveEvent copy = new PlatformMoveEvent();
                copy.pos = move.pos;
                yield copy;
            }
            case PlatformResizeEvent resize -> {
                PlatformResizeEvent copy = new PlatformResizeEvent();
                copy.size = resize.size;
                yield copy;
            }
            case PaintEvent paint -> {
                PaintEvent copy = new PaintEvent();
                copy.tickCount = paint.tickCount;
                copy.randomState = paint.randomState;
                yield copy;
            }
            default -> new PlatformWindowEvent();
        };
        result.type = event.type;
        if (result instanceof PlatformWindowEvent copy)
            copy.window = ((PlatformWindowEvent) event).window;
        return result;
    }

    /** Gamepad, text input and native events aren't traced. */
    private static JsonStructSerializer<? extends PlatformEvent> serializerFor(PlatformEventType type) {
        return switch (type) {
            case EVENT_KEY_PRESS, EVENT_KEY_RELEASE -> KEY_EVENT;
            case EVENT_MOUSE_BUTTON_PRESS, EVENT_MOUSE_BUTTON_RELEASE, EVENT_MOUSE_MOVE -> MOUSE_EVENT;
            case EVENT_MOUSE_WHEEL -> WHEEL_EVENT;
            case EVENT_WINDOW_MOVE -> MOVE_EVENT;
            case EVENT_WINDOW_RESIZE -> RESIZE_EVENT;
            case EVENT_WINDOW_ACTIVATE, EVENT_WINDOW_DEACTIVATE, EVENT_WINDOW_CLOSE_REQUEST -> WINDOW_EVENT;
            case EVENT_PAINT -> PAINT_EVENT;
            default -> null;
        };
    }

    @SuppressWarnings("unchecked")
    private static JsonNode eventToJson(PlatformEvent event) {
        JsonStructSerializer<? extends PlatformEvent> serializer = event == null ? null : serializerFor(event.type);
        if (serializer == null)
            return NullNode.getInstance();
        return ((JsonStructSerializer<PlatformEvent>) serializer).toJson(event);
    }

    private static PlatformEvent eventFromJson(JsonNode json) {
        PlatformEventType type = EVENT.fromJson(json).type;
        JsonStructSerializer<? extends PlatformEvent> serializer = serializerFor(type);
        if (serializer == null)
            throw new OeException("Cannot deserialize json value '{}' as a traced event", Json.dump(json));
        return serializer.fromJson(json);
    }
}
