package org.jenroth.engine.data;

import static org.jenroth.engine.data.MaskMode.MASK_COLOR;
import static org.jenroth.engine.data.MaskMode.MASK_DEFAULT;

import java.util.Optional;

import org.jenroth.library.color.Color;
import org.jenroth.library.json.Json;
import org.jenroth.library.json.JsonSerializers;
import org.jenroth.library.serialization.Serialization;
import org.jenroth.library.serialization.StringSerializer;

/**
 * @param mode                              How the transparent pixels are picked.
 * @param color                             Only used with `MASK_COLOR`.
 */
public record ResourceMask(MaskMode mode, Color color) {
    public static final StringSerializer<ResourceMask> SERIALIZER =
            StringSerializer.of("ResourceMask", ResourceMask::serialize, ResourceMask::tryDeserialize);

    static {
        Serialization.register(ResourceMask.class, SERIALIZER);
        Json.register(ResourceMask.class, JsonSerializers.lexical(SERIALIZER));
    }

    public ResourceMask() {
        this(MASK_DEFAULT, new Color());
    }

    private static String serialize(ResourceMask src) {
        return src.mode == MASK_COLOR ? Serialization.toString(src.color) : Serialization.toString(src.mode);
    }

    private static Optional<ResourceMask> tryDeserialize(String src) {
        Optional<MaskMode> mode = MaskMode.SERIALIZER.tryDeserialize(src);
        if (mode.isPresent()) {
            if (mode.get() == MASK_COLOR)
                return Optional.empty(); // A bare "color" has no color to mask.
            return Optional.of(new ResourceMask(mode.get(), new Color()));
        }

        return Color.SERIALIZER.tryDeserialize(src).map(color -> new ResourceMask(MASK_COLOR, color));
    }
}
