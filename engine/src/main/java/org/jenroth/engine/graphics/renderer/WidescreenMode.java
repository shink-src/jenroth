package org.jenroth.engine.graphics.renderer;

import static org.jenroth.library.serialization.CaseSensitivity.CASE_INSENSITIVE;

import org.jenroth.library.serialization.EnumSerializer;
import org.jenroth.utility.IntEnum;

public enum WidescreenMode implements IntEnum {
    WIDESCREEN_CLASSIC_4_3(0),
    WIDESCREEN_ANCHORED_HUD(1),
    WIDESCREEN_FLOATING_HUD(2);

    public static final EnumSerializer<WidescreenMode> SERIALIZER =
            EnumSerializer.builder(WidescreenMode.class, CASE_INSENSITIVE)
                .add(WIDESCREEN_CLASSIC_4_3, "classic")
                .add(WIDESCREEN_CLASSIC_4_3, "classic_4_3")
                .add(WIDESCREEN_CLASSIC_4_3, "4:3")
                .add(WIDESCREEN_CLASSIC_4_3, "off")
                .add(WIDESCREEN_ANCHORED_HUD, "anchored_hud")
                .add(WIDESCREEN_ANCHORED_HUD, "1a")
                .add(WIDESCREEN_ANCHORED_HUD, "anchored")
                .add(WIDESCREEN_ANCHORED_HUD, "native")
                .add(WIDESCREEN_FLOATING_HUD, "floating_hud")
                .add(WIDESCREEN_FLOATING_HUD, "1b")
                .add(WIDESCREEN_FLOATING_HUD, "floating")
                .add(WIDESCREEN_FLOATING_HUD, "minimal")
                .register();

    private final int value;

    WidescreenMode(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static WidescreenMode of(int value) {
        return IntEnum.of(WidescreenMode.class, value);
    }
}
