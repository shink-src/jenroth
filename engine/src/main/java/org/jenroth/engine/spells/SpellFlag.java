package org.jenroth.engine.spells;

import org.jenroth.utility.IntEnum;

/**
 * @see https://github.com/GrayFace/MMExtension/blob/4d6600f164315f38157591d7f0307a86594c22ef/Scripts/Structs/01%20common%20structs.lua#L1785C15-L1785C28
 */
public enum SpellFlag implements IntEnum {
    /** 'M' in spells.txt. Flag seems to be properly set, but is never used by the engine. */
    SPELL_CASTABLE_BY_MONSTER(1),

    /** 'E' in spells.txt. Also seems to be properly set, but is never used by the engine. */
    SPELL_CASTABLE_BY_EVENT(2),

    /** 'C' or 'X' in spells.txt. Makes the quick spell castable by shift+clicking an actor. E.g. heal isn't shift+click
     * castable (because it targets a character, not an actor), while fire bolt is. 'X' had a flag of its own in the
     * original engine, and the shift+click check read it exactly like 'C'. No MM7 or MM8 spell sets 'X', and MM6's
     * spells.txt has no Stats column at all. */
    SPELL_SHIFT_CLICK_CASTABLE(4);

    private final int value;

    SpellFlag(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static SpellFlag of(int value) {
        return IntEnum.of(SpellFlag.class, value);
    }
}
