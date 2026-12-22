package org.jenroth.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.jenroth.engine.data.TileVariant;
import org.jenroth.engine.data.Tileset;
import org.jenroth.engine.evt.EvtOpcode;
import org.jenroth.engine.evt.EvtTargetCharacter;
import org.jenroth.engine.evt.EvtVariable;
import org.jenroth.engine.graphics.FaceAttribute;
import org.jenroth.engine.graphics.renderer.RendererType;
import org.jenroth.engine.objects.ActorAttribute;
import org.jenroth.engine.objects.ChestFlag;
import org.jenroth.engine.objects.Mastery;
import org.jenroth.engine.random.RandomEngineType;
import org.jenroth.gui.WindowType;
import org.jenroth.io.InputAction;
import org.jenroth.library.serialization.Serialization;
import org.jenroth.utility.IntEnum;

class SerializersTest {
    private static final List<Class<? extends IntEnum>> TYPES = List.of(InputAction.class, MapStartPoint.class,
            EvtOpcode.class, EvtTargetCharacter.class, EvtVariable.class, FaceAttribute.class, PartyAlignment.class,
            RendererType.class, ActorAttribute.class, RandomEngineType.class, ChestFlag.class, Mastery.class,
            Tileset.class, TileVariant.class, WindowType.class);

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void serializedNamesDeserializeToTheSameValue() {
        for (Class<? extends IntEnum> type : TYPES) {
            int serialized = 0;
            for (IntEnum value : type.getEnumConstants()) {
                var name = Serialization.trySerialize(value);
                if (name.isEmpty())
                    continue;
                serialized++;
                IntEnum parsed = (IntEnum) Serialization.fromString((Class) type, name.get());
                assertEquals(value.value(), parsed.value(), type.getSimpleName() + " " + name.get());
            }
            assertTrue(serialized > 0, type.getSimpleName());
        }
    }
}
