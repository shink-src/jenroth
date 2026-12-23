package org.jenroth.engine.spells;

import org.jenroth.utility.Flags;
import org.jenroth.utility.IntEnum;

public enum SpellCastFlag implements IntEnum {
    ON_CAST_CastViaScroll(0x0001), // Spell is cast via scroll
    ON_CAST_TargetedCharacter(0x0002), // Targeted spell, target is character
    // 0x0004 unused
    ON_CAST_TargetedActor(0x0008), // Targeted spell, target is actor
    ON_CAST_TargetIsParty(0x0010), // Spell target is whole party
    ON_CAST_NoRecoverySpell(0x0020), // No recovery time after spell cast
    ON_CAST_TargetedTelekinesis(0x0040), // Targeted spell, telekinesis
    ON_CAST_TargetedEnchantment(0x0080), // Targeted spell, target is item in inventory
    ON_CAST_TargetedActorOrCharacter(0x0100), // Targeted spell, target either actor or character
    ON_CAST_TargetedHireling(0x0200), // Targeted spell, target is hireling
    ON_CAST_CastViaQuickSpell(0x0400), // OE addition. Spell is cast via the quick spell key
    ON_CAST_CastViaWand(0x0800); // OE addition. Spell is cast via wand

    /** Cumulative flags indicating that spell is targeted. */
    public static final Flags<SpellCastFlag> ON_CAST_CastingInProgress = Flags.of(
            ON_CAST_TargetedCharacter, ON_CAST_TargetedActor, ON_CAST_TargetedTelekinesis,
            ON_CAST_TargetedEnchantment, ON_CAST_TargetedActorOrCharacter, ON_CAST_TargetedHireling);

    private final int value;

    SpellCastFlag(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static SpellCastFlag of(int value) {
        return IntEnum.of(SpellCastFlag.class, value);
    }
}
