package org.jenroth.engine.tables;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.jenroth.engine.data.MaskMode;
import org.jenroth.engine.data.ResourceMask;
import org.jenroth.library.color.Color;
import org.jenroth.library.json.Json;
import org.jenroth.library.serialization.Serialization;
import org.jenroth.utility.OeException;

class ResourceMaskTableTest {
    @Test
    void readsModesAndColors() {
        ResourceMaskTable table = Json.fromJson(Json.parse("""
                {"bitmaps": {"a": "none", "b": "#fc00fc"}, "icons": {"c.pcx": "Zero"}}
                """), ResourceMaskTable.class);

        assertEquals(new ResourceMask(MaskMode.MASK_NONE, new Color()), table.bitmaps.get("a"));
        assertEquals(new ResourceMask(MaskMode.MASK_COLOR, new Color(0xfc, 0x00, 0xfc)), table.bitmaps.get("b"));
        assertEquals(new ResourceMask(MaskMode.MASK_ZERO, new Color()), table.icons.get("c.pcx"));
    }

    @Test
    void rejectsColorModeWithoutColor() {
        assertThrows(OeException.class, () -> Serialization.fromString(ResourceMask.class, "color"));
        assertEquals("#010203",
                Serialization.toString(new ResourceMask(MaskMode.MASK_COLOR, new Color(1, 2, 3))));
    }
}
