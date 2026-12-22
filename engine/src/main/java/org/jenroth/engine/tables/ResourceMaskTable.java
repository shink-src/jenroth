package org.jenroth.engine.tables;

import java.util.HashMap;
import java.util.Map;

import org.jenroth.engine.data.ResourceMask;
import org.jenroth.library.json.Json;
import org.jenroth.library.json.JsonSerializers;
import org.jenroth.library.json.JsonStructSerializer;

/**
 * Masks that override what the game data says about an image's transparency, keyed by lowercase resource name.
 */
public final class ResourceMaskTable {
    public Map<String, ResourceMask> bitmaps = new HashMap<>();
    public Map<String, ResourceMask> icons = new HashMap<>();

    public static final JsonStructSerializer<ResourceMaskTable> JSON =
            JsonStructSerializer.builder(ResourceMaskTable.class, ResourceMaskTable::new)
                .member("bitmaps", table -> table.bitmaps, (table, value) -> table.bitmaps = value,
                        JsonSerializers.map(Json.serializer(ResourceMask.class)))
                .member("icons", table -> table.icons, (table, value) -> table.icons = value,
                        JsonSerializers.map(Json.serializer(ResourceMask.class)))
                .register();
}
