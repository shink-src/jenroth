package org.jenroth.engine.evt;

import org.jenroth.core.time.Duration;

public final class EvtEnumFunctions {
    private EvtEnumFunctions() {
    }

    /**
     * @param who                           Characters that a command applies to.
     * @return                              Whether it's one character, picked by their place in the party.
     */
    public static boolean isSingleCharacter(EvtTargetCharacter who) {
        return who.value() >= EvtTargetCharacter.CHOOSE_FIRST_PLAYER.value()
                && who.value() <= EvtTargetCharacter.CHOOSE_LAST_PLAYER.value();
    }

    public static int historyIndex(EvtVariable variable) {
        assert isBetween(variable, EvtVariable.VAR_History_0, EvtVariable.VAR_History_28);
        return variable.value() - EvtVariable.VAR_History_0.value();
    }

    /**
     * @param variable                      Evt variable.
     * @return                              Whether the variable belongs to the party or to the world rather than to a
     *                                      character, so that `Add`, `Subtract` and `Set` change it once whoever they
     *                                      target. Vanilla MM7 changes it once for every character that the command
     *                                      targets.
     */
    public static boolean isPartyVariable(EvtVariable variable) {
        if (isBetween(variable, EvtVariable.VAR_MapPersistentVariable_0, EvtVariable.VAR_MapPersistentDecorVariable_24))
            return true;
        if (isBetween(variable, EvtVariable.VAR_Counter1, EvtVariable.VAR_Counter10))
            return true;
        if (isBetween(variable, EvtVariable.VAR_UnknownTimeEvent0, EvtVariable.VAR_UnknownTimeEvent19))
            return true;
        if (isBetween(variable, EvtVariable.VAR_History_0, EvtVariable.VAR_History_28))
            return true;

        return switch (variable) {
            case VAR_QBits_QuestsDone,
                    VAR_FixedGold,
                    VAR_RandomGold,
                    VAR_FixedFood,
                    VAR_RandomFood,
                    VAR_AutoNotes,
                    VAR_NPCs2,
                    VAR_HiredNPCHasSpeciality,
                    VAR_ReputationInCurrentLocation,
                    VAR_GoldInBank,
                    VAR_NumDeaths,
                    VAR_NumBounties,
                    VAR_PrisonTerms,
                    VAR_ArenaWinsPage,
                    VAR_ArenaWinsSquire,
                    VAR_ArenaWinsKnight,
                    VAR_ArenaWinsLord -> true;
            default -> false;
        };
    }

    /**
     * @param type                          Type of a timer that follows the calendar.
     * @return                              Time between its alarms.
     */
    public static Duration periodForTimerType(EvtTimerType type) {
        return switch (type) {
            case EVT_TIMER_DAILY -> Duration.fromDays(1);
            case EVT_TIMER_WEEKLY -> Duration.fromDays(7);
            case EVT_TIMER_MONTHLY -> Duration.fromDays(28);
            case EVT_TIMER_YEARLY -> Duration.fromYears(1);
            default -> {
                assert false;
                yield new Duration();
            }
        };
    }

    private static boolean isBetween(EvtVariable variable, EvtVariable first, EvtVariable last) {
        return variable.value() >= first.value() && variable.value() <= last.value();
    }
}
