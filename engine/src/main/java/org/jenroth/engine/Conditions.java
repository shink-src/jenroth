package org.jenroth.engine;

import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.objects.Condition.*;
import static org.jenroth.engine.objects.ItemEnchantment.*;
import static org.jenroth.engine.objects.ItemId.*;

import java.util.List;

import org.jenroth.engine.objects.Condition;
import org.jenroth.engine.objects.ItemEnchantment;
import org.jenroth.engine.objects.ItemId;
import org.jenroth.engine.objects.Mastery;
import org.jenroth.engine.objects.OeCharacter;
import org.jenroth.engine.spells.SpellBuff;
import org.jenroth.utility.Flags;
import org.jenroth.utility.IndexedArray;
import org.jenroth.utility.IntEnum;
import org.jenroth.utility.Segment;

public final class Conditions {
    private enum ConditionFlag implements IntEnum {
        AFFECTED_BY_PROTECTION_FROM_MAGIC(0x1),
        REQUIRES_GM_PROTECTION_FROM_MAGIC(0x2);

        private final int value;

        ConditionFlag(int value) {
            this.value = value;
        }

        @Override
        public int value() {
            return value;
        }
    }

    private record ConditionTableEntry(Flags<ConditionFlag> flags, ItemEnchantment enchantment, ItemId[] items) {}

    private static ConditionTableEntry entry(Flags<ConditionFlag> flags) {
        return entry(flags, ITEM_ENCHANTMENT_NULL);
    }

    private static ConditionTableEntry entry(Flags<ConditionFlag> flags, ItemEnchantment enchantment, ItemId... items) {
        ItemId[] result = {ITEM_NULL, ITEM_NULL, ITEM_NULL};
        System.arraycopy(items, 0, result, 0, items.length);
        return new ConditionTableEntry(flags, enchantment, result);
    }

    private static final Flags<ConditionFlag> NO_FLAGS = Flags.none();
    private static final Flags<ConditionFlag> PROTECTABLE =
            Flags.of(ConditionFlag.AFFECTED_BY_PROTECTION_FROM_MAGIC);
    private static final Flags<ConditionFlag> PROTECTABLE_BY_GM = Flags.of(
            ConditionFlag.AFFECTED_BY_PROTECTION_FROM_MAGIC, ConditionFlag.REQUIRES_GM_PROTECTION_FROM_MAGIC);

    private static final IndexedArray<Condition, ConditionTableEntry> conditionArray =
            IndexedArray.<Condition, ConditionTableEntry>builder(Segment.of(CONDITION_CURSED, CONDITION_ZOMBIE))
                    // hint: condname, protfrommagic, enchantment, ...
                    .put(CONDITION_CURSED, entry(NO_FLAGS))
                    .put(CONDITION_WEAK, entry(PROTECTABLE))
                    .put(CONDITION_SLEEP, entry(NO_FLAGS, ITEM_ENCHANTMENT_OF_ALARMS, ITEM_ARTIFACT_YORUBA))
                    .put(CONDITION_FEAR, entry(NO_FLAGS))
                    .put(CONDITION_DRUNK, entry(NO_FLAGS))
                    .put(CONDITION_INSANE, entry(NO_FLAGS, ITEM_ENCHANTMENT_OF_SANITY,
                            ITEM_ARTIFACT_YORUBA, ITEM_ARTIFACT_CLOAK_OF_THE_SHEEP))
                    .put(CONDITION_POISON_WEAK, entry(PROTECTABLE, ITEM_ENCHANTMENT_OF_ANTIDOTES,
                            ITEM_ARTIFACT_YORUBA, ITEM_ARTIFACT_CLOAK_OF_THE_SHEEP))
                    .put(CONDITION_DISEASE_WEAK, entry(PROTECTABLE, ITEM_ENCHANTMENT_OF_IMMUNITY,
                            ITEM_ARTIFACT_YORUBA, ITEM_ARTIFACT_CLOAK_OF_THE_SHEEP))
                    .put(CONDITION_POISON_MEDIUM, entry(PROTECTABLE, ITEM_ENCHANTMENT_OF_ANTIDOTES,
                            ITEM_ARTIFACT_YORUBA, ITEM_ARTIFACT_CLOAK_OF_THE_SHEEP))
                    .put(CONDITION_DISEASE_MEDIUM, entry(PROTECTABLE, ITEM_ENCHANTMENT_OF_IMMUNITY,
                            ITEM_ARTIFACT_YORUBA, ITEM_ARTIFACT_CLOAK_OF_THE_SHEEP))
                    .put(CONDITION_POISON_SEVERE, entry(PROTECTABLE, ITEM_ENCHANTMENT_OF_ANTIDOTES,
                            ITEM_ARTIFACT_YORUBA, ITEM_ARTIFACT_CLOAK_OF_THE_SHEEP))
                    .put(CONDITION_DISEASE_SEVERE, entry(PROTECTABLE, ITEM_ENCHANTMENT_OF_IMMUNITY,
                            ITEM_ARTIFACT_YORUBA, ITEM_ARTIFACT_CLOAK_OF_THE_SHEEP))
                    .put(CONDITION_PARALYZED, entry(PROTECTABLE, ITEM_ENCHANTMENT_OF_FREEDOM,
                            ITEM_ARTIFACT_YORUBA, ITEM_ARTIFACT_CLOAK_OF_THE_SHEEP, ITEM_ARTIFACT_GHOULSBANE))
                    .put(CONDITION_UNCONSCIOUS, entry(NO_FLAGS))
                    .put(CONDITION_DEAD, entry(PROTECTABLE_BY_GM))
                    .put(CONDITION_PETRIFIED, entry(PROTECTABLE, ITEM_ENCHANTMENT_OF_MEDUSA,
                            ITEM_ARTIFACT_YORUBA, ITEM_ARTIFACT_CLOAK_OF_THE_SHEEP, ITEM_RELIC_KELEBRIM))
                    .put(CONDITION_ERADICATED, entry(PROTECTABLE_BY_GM))
                    .put(CONDITION_ZOMBIE, entry(NO_FLAGS))
                    .build();

    private static final List<Condition> conditionImportancyTableDefault = List.of(
        CONDITION_ERADICATED,
        CONDITION_PETRIFIED,
        CONDITION_DEAD,
        CONDITION_ZOMBIE,
        CONDITION_UNCONSCIOUS,
        CONDITION_SLEEP,
        CONDITION_PARALYZED,
        CONDITION_DISEASE_SEVERE,
        CONDITION_POISON_SEVERE,
        CONDITION_DISEASE_MEDIUM,
        CONDITION_POISON_MEDIUM,
        CONDITION_DISEASE_WEAK,
        CONDITION_POISON_WEAK,
        CONDITION_INSANE,
        CONDITION_DRUNK,
        CONDITION_FEAR,
        CONDITION_WEAK,
        CONDITION_CURSED
    );

    private static final List<Condition> conditionImportancyTableAlternative = List.of(
        CONDITION_ERADICATED,
        CONDITION_DEAD,
        CONDITION_PETRIFIED,
        CONDITION_UNCONSCIOUS,
        CONDITION_PARALYZED,
        CONDITION_SLEEP,
        CONDITION_WEAK,
        CONDITION_CURSED,
        CONDITION_DISEASE_SEVERE,
        CONDITION_POISON_SEVERE,
        CONDITION_DISEASE_MEDIUM,
        CONDITION_POISON_MEDIUM,
        CONDITION_DISEASE_WEAK,
        CONDITION_POISON_WEAK,
        CONDITION_INSANE,
        CONDITION_DRUNK,
        CONDITION_FEAR,
        CONDITION_ZOMBIE
    );

    private Conditions() {}

    private static boolean blockConditionWithProtectionFromMagic(ConditionTableEntry entry) {
        if (!entry.flags().has(ConditionFlag.AFFECTED_BY_PROTECTION_FROM_MAGIC))
            return false;

        SpellBuff protectionBuff = pParty.pPartyBuffs.get(PartyBuff.PARTY_BUFF_PROTECTION_FROM_MAGIC);
        if (!protectionBuff.active())
            return false;

        if (entry.flags().has(ConditionFlag.REQUIRES_GM_PROTECTION_FROM_MAGIC)
                && protectionBuff.skillMastery.value() < Mastery.MASTERY_GRANDMASTER.value())
            return false;

        assert protectionBuff.power != 0; // Otherwise the decrement below would go negative.

        --protectionBuff.power;
        if (protectionBuff.power < 1)
            protectionBuff.reset();
        return true;
    }

    /**
     * Wards off a condition with Protection from Magic, spending one of its charges, or with a worn item.
     *
     * @param character                 Character about to receive the condition, who must not have it yet.
     * @param condition                 Condition being set.
     * @return                          Whether the condition was blocked.
     */
    public static boolean blockCondition(OeCharacter character, Condition condition) {
        assert !character.conditions.has(condition);

        ConditionTableEntry entry = conditionArray.get(condition);
        if (blockConditionWithProtectionFromMagic(entry))
            return true;

        if (entry.enchantment() != ITEM_ENCHANTMENT_NULL && character.wearsEnchantedItem(entry.enchantment()))
            return true;

        for (ItemId itemId : entry.items())
            if (itemId != ITEM_NULL && character.wearsItem(itemId))
                return true;

        return false;
    }

    public static List<Condition> conditionImportancyTable() {
        if (engine.config.gameplay.AlternativeConditionPriorities.value()) {
            return conditionImportancyTableAlternative;
        } else {
            return conditionImportancyTableDefault;
        }
    }
}
