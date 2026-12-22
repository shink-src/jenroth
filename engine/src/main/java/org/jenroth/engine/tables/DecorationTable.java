package org.jenroth.engine.tables;

import java.util.ArrayList;
import java.util.List;

import org.jenroth.engine.data.DecorationData;
import org.jenroth.engine.data.DecorationId;
import org.jenroth.utility.string.Ascii;

public final class DecorationTable {
    public static DecorationTable pDecorationTable = null;

    public List<DecorationData> decorations = new ArrayList<>(); // TODO(captainurist): IndexedArray.

    /**
     * @param name                          Internal name of a decoration, case-insensitive.
     * @return                              Id of the decoration with the given name, or `DECORATION_NULL` if there is
     *                                      no such decoration.
     */
    public DecorationId decorationId(String name) {
        if (name.isEmpty())
            return DecorationId.DECORATION_NULL;

        for (int i = 1; i < decorations.size(); ++i)
            if (Ascii.noCaseEquals(name, decorations.get(i).internalName))
                return DecorationId.of(i);

        return DecorationId.DECORATION_NULL;
    }

    public DecorationData decoration(DecorationId id) {
        return decorations.get(id.value());
    }
}
