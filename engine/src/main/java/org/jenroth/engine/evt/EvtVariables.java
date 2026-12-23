package org.jenroth.engine.evt;

import static org.jenroth.engine.Localization.localization;
import static org.jenroth.engine.Mm7Data.npcIdToDismissAfterDialogue;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.evt.EvtEnumFunctions.historyIndex;
import static org.jenroth.engine.evt.EvtOpcode.EVENT_Add;
import static org.jenroth.engine.evt.EvtOpcode.EVENT_Compare;
import static org.jenroth.engine.evt.EvtOpcode.EVENT_OnCanShowDialogItemCmp;
import static org.jenroth.engine.evt.EvtOpcode.EVENT_Set;
import static org.jenroth.engine.evt.EvtOpcode.EVENT_Subtract;
import static org.jenroth.engine.graphics.LocationFunctions.currentLocationInfo;
import static org.jenroth.engine.random.EngineRandom.grng;
import static org.jenroth.engine.tables.AutonoteTable.pAutonoteTxt;
import static org.jenroth.engine.tables.AwardTable.pAwards;
import static org.jenroth.engine.tables.HistoryTable.pHistoryTable;
import static org.jenroth.engine.tables.NPCStats.pNPCStats;
import static org.jenroth.engine.tables.QuestTable.pQuestTable;
import static org.jenroth.gui.ui.UIDialogue.speakingNpcId;

import java.util.function.IntUnaryOperator;
import java.util.function.ObjIntConsumer;
import java.util.function.ToIntFunction;

import org.jenroth.core.time.Duration;
import org.jenroth.core.time.Time;
import org.jenroth.engine.ArenaLevel;
import org.jenroth.engine.EngineIocContainer;
import org.jenroth.engine.GoldReceivePolicy;
import org.jenroth.engine.LocationInfo;
import org.jenroth.engine.LstrId;
import org.jenroth.engine.PartyBuff;
import org.jenroth.engine.QuestBit;
import org.jenroth.engine.SpellFxRenderer;
import org.jenroth.engine.data.AutonoteType;
import org.jenroth.engine.data.AwardId;
import org.jenroth.engine.objects.Attribute;
import org.jenroth.engine.objects.CharacterClass;
import org.jenroth.engine.objects.CombinedSkillValue;
import org.jenroth.engine.objects.Condition;
import org.jenroth.engine.objects.DamageType;
import org.jenroth.engine.objects.InventoryEntry;
import org.jenroth.engine.objects.Item;
import org.jenroth.engine.objects.ItemEnumFunctions;
import org.jenroth.engine.objects.ItemFlag;
import org.jenroth.engine.objects.ItemId;
import org.jenroth.engine.objects.ItemSource;
import org.jenroth.engine.objects.NPC;
import org.jenroth.engine.objects.NpcProfession;
import org.jenroth.engine.objects.NpcType;
import org.jenroth.engine.objects.OeCharacter;
import org.jenroth.engine.objects.Race;
import org.jenroth.engine.objects.Sex;
import org.jenroth.engine.objects.Skill;
import org.jenroth.engine.objects.SpeechId;
import org.jenroth.engine.spells.SpellId;
import org.jenroth.engine.tables.NPCData;
import org.jenroth.engine.tables.NpcFlag;
import org.jenroth.gui.ui.UIGame;
import org.jenroth.gui.ui.books.GUIWindowAutonotesBook;
import org.jenroth.library.logger.Logger;
import org.jenroth.utility.Flags;

public final class EvtVariables {
    /**
     * A character number that compare, set, add and subtract all treat alike.
     *
     * @param get                           Reads the number.
     * @param set                           Writes the number, truncating to the width the game stores it in.
     * @param speech                        Reaction of the character to a change, null for none.
     * @param subtrahend                    Truncates a script value before it is subtracted.
     */
    private record NumberField(ToIntFunction<OeCharacter> get, ObjIntConsumer<OeCharacter> set, SpeechId speech,
                               IntUnaryOperator subtrahend) {}

    private EvtVariables() {
    }

    /**
     * The compare, set, add and subtract functions index tables with the value they get, so a script value has to pass
     * this first.
     *
     * @param opcode                        Compare, set, add or subtract opcode.
     * @param var                           Variable the command works on.
     * @param value                         Value from the script.
     * @return                              Whether {@code value} is in range for {@code var} under {@code opcode}.
     */
    public static boolean isEvtVariableValueValid(EvtOpcode opcode, EvtVariable var, int value) {
        assert opcode == EVENT_Compare || opcode == EVENT_OnCanShowDialogItemCmp || opcode == EVENT_Set
                || opcode == EVENT_Add || opcode == EVENT_Subtract;

        if (var.value() >= EvtVariable.VAR_FIRST_SKILL.value() && var.value() <= EvtVariable.VAR_LAST_SKILL.value()) {
            if (opcode == EVENT_Subtract)
                return isInRange(value, 0, 63); // A subtract is a plain level count, mastery bits mean nothing there.
            if (!isInRange(value, 0, 0x1FF)) // Level in the low 6 bits, the three mastery flags above it.
                return false;
            if (opcode != EVENT_Set)
                return true; // Compare and add give meaning to mastery bits without a level, 0x80 is "master or better".
            CombinedSkillValue.LevelAndMastery pair = CombinedSkillValue.fromJoinedUnchecked(value);
            return CombinedSkillValue.isValid(pair.level(), pair.mastery());
        }

        return switch (var) {
            case VAR_Sex -> isInRange(value, Sex.SEX_FIRST.value(), Sex.SEX_LAST.value());
            case VAR_Class -> isInRange(value, CharacterClass.CLASS_FIRST.value(), CharacterClass.CLASS_LAST.value());
            case VAR_Race -> isInRange(value, Race.RACE_FIRST.value(), Race.RACE_LAST.value());
            case VAR_HiredNPCHasSpeciality -> isInRange(value, NpcProfession.NPC_PROFESSION_FIRST.value(),
                    NpcProfession.NPC_PROFESSION_LAST.value());
            case VAR_Award -> isInRange(value, AwardId.AWARD_FIRST.value(), AwardId.AWARD_LAST.value());
            case VAR_QBits_QuestsDone -> isInRange(value, QuestBit.QBIT_FIRST.value(), QuestBit.QBIT_LAST.value());
            case VAR_PlayerItemInHands, VAR_ItemEquipped ->
                    isInRange(value, ItemId.ITEM_FIRST_VALID.value(), ItemId.ITEM_LAST_VALID.value());
            case VAR_RandomGold, VAR_RandomFood -> value > 0;
            case VAR_AutoNotes -> pParty._autonoteBits.indices().contains(value);
            case VAR_PlayerBits -> pParty.pCharacters[0]._characterEventBits.indices().contains(value);
            case VAR_NPCs2 -> isInRange(value, 0, pNPCStats.pNPCData.length - 1);
            // TODO(captainurist): add and subtract on HP, SP, stats, gold, food, reputation and the like do plain int
            //                     arithmetic that can overflow. Whether it does depends on the current value too, so it
            //                     can't be checked here. The arithmetic itself should saturate.
            default -> true;
        };
    }

    /**
     * @param character                     Character the script is checking.
     * @param var                           Variable to check.
     * @param value                         Value to check against, a minimum for most numbers.
     * @return                              Whether the check passes.
     */
    //----- (00449BB4) --------------------------------------------------------
    public static boolean compareEvtVariable(OeCharacter character, EvtVariable var, int value) {
        if (isMapVariable(var))
            return (mapVars()[var.value() - EvtVariable.VAR_MapPersistentVariable_0.value()] & 0xFF) >= value;

        if (isDecorVariable(var))
            return (decorVars()[var.value() - EvtVariable.VAR_MapPersistentDecorVariable_0.value()] & 0xFF) >= value;

        if (isHistoryVariable(var))
            return pParty.PartyTimes.HistoryEventTimes[historyIndex(var)].isValid();

        Skill skill = skillOf(var);
        if (skill != null)
            return compareSkillValue(value, character.pActiveSkills.get(skill));

        Condition condition = conditionOf(var);
        if (condition != null)
            return character.conditions.has(condition);

        ArenaLevel arenaLevel = arenaLevelOf(var);
        if (arenaLevel != null)
            return pParty.uNumArenaWins.get(arenaLevel) >= value;

        return switch (var) {
            case VAR_Sex -> value == character.uSex.value();
            case VAR_Class -> value == character.classType.value();
            case VAR_Race -> value == character.getRace().value();
            case VAR_CurrentHP -> character.health >= value;
            case VAR_MaxHP -> character.health >= character.getMaxHealth();
            case VAR_CurrentSP -> character.mana >= value;
            case VAR_MaxSP -> character.mana >= character.getMaxMana();
            case VAR_ActualAC -> character.getActualAC() >= value;
            case VAR_Age -> character.getActualAge() >= value;
            case VAR_Award -> character._achievedAwardsBits.test(AwardId.of(value));
            case VAR_Experience -> Long.compareUnsigned(character.experience, value) >= 0;
            case VAR_QBits_QuestsDone -> pParty._questBits.test(QuestBit.of(value));
            case VAR_PlayerItemInHands -> character.inventory.find(ItemId.of(value)).isValid()
                    || pParty.pPickedItem.itemId == ItemId.of(value);
            case VAR_Hour -> pParty.getPlayingTime().toCivilTime().hour() == value;
            case VAR_DayOfYear -> pParty.getPlayingTime().toDays() % 336 + 1 == value;
            case VAR_DayOfWeek -> pParty.getPlayingTime().toDays() % 7 == value;
            case VAR_FixedGold -> pParty.getGold() >= value;
            case VAR_FixedFood -> pParty.getFood() >= value;
            case VAR_ActualMight -> character.getActualMight() >= value;
            case VAR_ActualIntellect -> character.getActualIntelligence() >= value;
            case VAR_ActualPersonality -> character.getActualPersonality() >= value;
            case VAR_ActualEndurance -> character.getActualEndurance() >= value;
            case VAR_ActualSpeed -> character.getActualSpeed() >= value;
            case VAR_ActualAccuracy -> character.getActualAccuracy() >= value;
            case VAR_ActualLuck -> character.getActualLuck() >= value;
            case VAR_PhysicalResistance -> {
                Logger.logger().error("Physical resistance isn't used in events");
                yield false;
            }
            case VAR_MajorCondition -> {
                Condition major = character.getMajorConditionIdx();
                yield major == Condition.CONDITION_GOOD || major.value() >= value;
            }
            case VAR_AutoNotes -> pParty._autonoteBits.test(value);
            case VAR_IsMightMoreThanBase -> character.getActualMight() >= character.getBaseMight();
            case VAR_IsIntellectMoreThanBase -> character.getActualIntelligence() >= character.getBaseIntelligence();
            case VAR_IsPersonalityMoreThanBase -> character.getActualPersonality() >= character.getBasePersonality();
            case VAR_IsEnduranceMoreThanBase -> character.getActualEndurance() >= character.getBaseEndurance();
            case VAR_IsSpeedMoreThanBase -> character.getActualSpeed() >= character.getBaseSpeed();
            case VAR_IsAccuracyMoreThanBase -> character.getActualAccuracy() >= character.getBaseAccuracy();
            case VAR_IsLuckMoreThanBase -> character.getActualLuck() >= character.getBaseLuck();
            case VAR_PlayerBits -> character._characterEventBits.test(value);
            case VAR_NPCs2 -> pNPCStats.pNPCData[value].hired();
            case VAR_IsFlying ->
                    pParty.bFlying != 0 && pParty.pPartyBuffs.get(PartyBuff.PARTY_BUFF_FLY).active();
            case VAR_HiredNPCHasSpeciality -> NPC.checkHiredNPCSpeciality(NpcProfession.of(value));
            case VAR_CircusPrizes -> circusPrizePoints() >= value;
            case VAR_NumSkillPoints -> character.uSkillPoints >= value;
            case VAR_MonthIs -> pParty.uCurrentMonth == value;
            case VAR_Counter1, VAR_Counter2, VAR_Counter3, VAR_Counter4, VAR_Counter5, VAR_Counter6, VAR_Counter7,
                 VAR_Counter8, VAR_Counter9, VAR_Counter10 -> {
                Time start = pParty.PartyTimes.CounterEventValues[var.value() - EvtVariable.VAR_Counter1.value()];
                yield start.isValid()
                        && start.plus(Duration.fromHours(value)).compareTo(pParty.getPlayingTime()) <= 0;
            }
            case VAR_ReputationInCurrentLocation -> currentLocationInfo().reputation >= value;
            case VAR_AlertStatus -> (currentLocationInfo().alertStatus ? 1 : 0) == value; // Equality, not >=.
            case VAR_GoldInBank -> pParty.uNumGoldInBank >= value;
            case VAR_NumDeaths -> pParty.uNumDeaths >= value;
            case VAR_NumBounties -> pParty.uNumBountiesCollected >= value;
            case VAR_PrisonTerms -> pParty.uNumPrisonTerms >= value;
            case VAR_Invisible -> pParty.pPartyBuffs.get(PartyBuff.PARTY_BUFF_INVISIBILITY).active();
            case VAR_ItemEquipped -> character.wearsItem(ItemId.of(value));
            default -> {
                NumberField field = numberFieldOf(var);
                if (field != null)
                    yield field.get().applyAsInt(character) >= value;
                Logger.logger().error("Comparing unsupported evt variable {}", var.value());
                yield false;
            }
        };
    }

    //----- (0044A5CB) --------------------------------------------------------
    public static void setEvtVariable(OeCharacter character, EvtVariable var, int value) {
        if (isHistoryVariable(var)) {
            addHistoryEvent(character, var);
            return;
        }

        if (isMapVariable(var)) {
            mapVars()[var.value() - EvtVariable.VAR_MapPersistentVariable_0.value()] = (byte) value;
            return;
        }

        if (isDecorVariable(var)) {
            decorVars()[var.value() - EvtVariable.VAR_MapPersistentDecorVariable_0.value()] = (byte) value;
            return;
        }

        if (isUnknownTimeEvent(var)) {
            pParty.PartyTimes._s_times[var.value() - EvtVariable.VAR_UnknownTimeEvent0.value()] =
                    pParty.getPlayingTime();
            character.playAwardSound();
            return;
        }

        if (var == EvtVariable.VAR_ThieverySkill) {
            Logger.logger().error("Thieving unsupported");
            return;
        }

        Skill skill = skillOf(var);
        if (skill != null) {
            character.pActiveSkills.set(skill, CombinedSkillValue.fromJoined(value));
            character.setSkillReaction();
            return;
        }

        Condition condition = conditionOf(var);
        if (condition != null) {
            character.setCondition(condition, 1);
            character.playAwardSoundAnim();
            return;
        }

        ArenaLevel arenaLevel = arenaLevelOf(var);
        if (arenaLevel != null) {
            pParty.uNumArenaWins.set(arenaLevel, value & 0xFF);
            return;
        }

        NumberField field = numberFieldOf(var);
        if (field != null) {
            field.set().accept(character, value & 0xFF);
            if (field.speech() == null) {
                character.playAwardSoundAnim();
            } else {
                boolean isAccuracyOrLuckBonus = var == EvtVariable.VAR_AccuracyBonus
                        || var == EvtVariable.VAR_ActualAccuracy || var == EvtVariable.VAR_LuckBonus
                        || var == EvtVariable.VAR_ActualLuck;
                character.playAwardSoundAnimFace(
                        isAccuracyOrLuckBonus ? SpeechId.SPEECH_STAT_BASE_INC : field.speech());
            }
            return;
        }

        switch (var) {
            case VAR_Sex -> {
                character.uSex = Sex.of(value);
                character.playAwardSoundAnim();
            }
            case VAR_Class -> {
                character.classType = CharacterClass.of(value);
                if (character.classType == CharacterClass.CLASS_LICH)
                    turnIntoLich(character);
                character.playAwardSoundAnim();
            }
            case VAR_CurrentHP -> {
                character.health = value;
                character.playAwardSoundAnim();
            }
            case VAR_MaxHP -> character.health = character.getMaxHealth();
            case VAR_CurrentSP -> {
                character.mana = value;
                character.playAwardSoundAnim();
            }
            case VAR_MaxSP -> character.mana = character.getMaxMana();
            case VAR_Age -> character.sAgeModifier = (short) value;
            case VAR_Award -> character.giveAward(AwardId.of(value));
            case VAR_Experience -> {
                character.experience = value;
                character.playAwardSoundAnim();
            }
            case VAR_QBits_QuestsDone -> {
                QuestBit questBit = QuestBit.of(value);
                if (!pParty._questBits.test(questBit) && !pQuestTable.get(questBit).isEmpty()) {
                    flashQuestBook();
                    spellFxRenderer().setPlayerBuffAnim(SpellId.BECOME_MAGIC_GUILD_MEMBER, character.characterIndex());
                    character.playAwardSound();
                    character.playReaction(SpeechId.SPEECH_QUEST_GOT);
                }
                pParty._questBits.set(questBit);
            }
            case VAR_PlayerItemInHands -> {
                Item item = new Item();
                item.itemId = ItemId.of(value);
                item.flags = Flags.of(ItemFlag.ITEM_IDENTIFIED);
                pParty.setHoldingItem(item);
                markArtifactGenerated(item.itemId);
            }
            case VAR_FixedGold -> pParty.setGold(value);
            case VAR_RandomGold -> {
                int gold = grng.random(value) + 1;
                pParty.setGold(gold);
                setStatusEvent(LstrId.LSTR_YOU_HAVE_LU_GOLD, gold);
                drawFoodAndGold();
            }
            case VAR_FixedFood -> {
                pParty.setFood(value);
                character.playAwardSoundAnim();
            }
            case VAR_RandomFood -> {
                int food = grng.random(value) + 1;
                pParty.setFood(food);
                setStatusEvent(LstrId.LSTR_YOU_HAVE_LU_FOOD, food);
                drawFoodAndGold();
                character.playAwardSoundAnim();
            }
            case VAR_PhysicalResistanceBonus -> Logger.logger().error("Physical res. bonus not used");
            case VAR_MajorCondition -> {
                character.resetAllConditions();
                character.playAwardSoundAnim();
            }
            case VAR_AutoNotes -> character.giveAutonote(value);
            case VAR_PlayerBits -> character._characterEventBits.set(value);
            case VAR_NPCs2 -> hireNpc(value);
            case VAR_NumSkillPoints -> character.uSkillPoints = value;
            case VAR_Counter1, VAR_Counter2, VAR_Counter3, VAR_Counter4, VAR_Counter5, VAR_Counter6, VAR_Counter7,
                 VAR_Counter8, VAR_Counter9, VAR_Counter10 -> startCounter(var);
            case VAR_ReputationInCurrentLocation -> currentLocationInfo().reputation = Math.min(value, 10000);
            case VAR_GoldInBank -> pParty.uNumGoldInBank = value;
            case VAR_NumDeaths -> pParty.uNumDeaths = value;
            case VAR_NumBounties -> pParty.uNumBountiesCollected = value;
            case VAR_PrisonTerms -> pParty.uNumPrisonTerms = value;
            default -> Logger.logger().error("Setting unsupported evt variable {}", var.value());
        }
    }

    //----- (0044AFFB) --------------------------------------------------------
    public static void addEvtVariable(OeCharacter character, EvtVariable var, int value) {
        if (isCounterVariable(var)) {
            startCounter(var);
            return;
        }

        if (isUnknownTimeEvent(var)) {
            pParty.PartyTimes._s_times[var.value() - EvtVariable.VAR_UnknownTimeEvent0.value()] =
                    pParty.getPlayingTime();
            character.playAwardSound();
            return;
        }

        if (isMapVariable(var)) {
            addSaturating(mapVars(), var.value() - EvtVariable.VAR_MapPersistentVariable_0.value(), value);
            return;
        }

        if (isDecorVariable(var)) {
            addSaturating(decorVars(), var.value() - EvtVariable.VAR_MapPersistentDecorVariable_0.value(), value);
            return;
        }

        if (isHistoryVariable(var)) {
            addHistoryEvent(character, var);
            return;
        }

        if (var == EvtVariable.VAR_ThieverySkill) {
            Logger.logger().error("Thieving unsupported");
            return;
        }

        Skill skill = skillOf(var);
        if (skill != null) {
            CombinedSkillValue.LevelAndMastery pair = CombinedSkillValue.fromJoinedUnchecked(value);
            character.addSkillByEvent(skill, pair.level(), pair.mastery());
            character.playAwardSoundAnim97();
            return;
        }

        Condition condition = conditionOf(var);
        if (condition != null) {
            character.setCondition(condition, 1);
            character.playAwardSoundAnim97();
            return;
        }

        ArenaLevel arenaLevel = arenaLevelOf(var);
        if (arenaLevel != null) {
            pParty.uNumArenaWins.set(arenaLevel, (pParty.uNumArenaWins.get(arenaLevel) + value) & 0xFF);
            return;
        }

        NumberField field = numberFieldOf(var);
        if (field != null) {
            field.set().accept(character, Math.min(field.get().applyAsInt(character) + value, 255));
            if (field.speech() == null) {
                character.playAwardSoundAnim97();
            } else {
                character.playAwardSoundAnim97Face(field.speech());
            }
            return;
        }

        switch (var) {
            case VAR_RandomGold -> {
                pParty.partyFindsGold(grng.random(value) + 1, GoldReceivePolicy.GOLD_RECEIVE_NOSHARE_MSG);
                drawFoodAndGold();
            }
            case VAR_RandomFood -> {
                int food = grng.random(value) + 1;
                pParty.giveFood(food);
                setStatusEvent(LstrId.LSTR_YOU_FIND_LU_FOOD, food);
                drawFoodAndGold();
                character.playAwardSound();
            }
            case VAR_Sex -> {
                character.uSex = Sex.of(value);
                character.playAwardSoundAnim97();
            }
            case VAR_Class -> {
                character.classType = CharacterClass.of(value);
                character.playAwardSoundAnim97();
            }
            case VAR_CurrentHP -> {
                character.health = Math.min(character.health + value, character.getMaxHealth());
                character.playAwardSoundAnim97();
            }
            case VAR_MaxHP -> {
                character._health_related = 0;
                character.uFullHealthBonus = 0;
                character.health = character.getMaxHealth();
            }
            case VAR_CurrentSP -> {
                character.mana = Math.min(character.mana + value, character.getMaxMana());
                character.playAwardSoundAnim97();
            }
            case VAR_MaxSP -> {
                character._mana_related = 0;
                character.uFullManaBonus = 0;
                character.mana = character.getMaxMana();
            }
            case VAR_Age -> character.sAgeModifier = (short) (character.sAgeModifier + value);
            case VAR_Award -> {
                AwardId award = AwardId.of(value);
                if (!character._achievedAwardsBits.test(award) && !pAwards.get(award).pText.isEmpty())
                    character.playAwardSoundAnim97Face(SpeechId.SPEECH_AWARD_GOT);
                character._achievedAwardsBits.set(award);
            }
            case VAR_Experience -> {
                long experience = character.experience + value;
                character.experience =
                        Long.compareUnsigned(experience, 4_000_000_000L) < 0 ? experience : 4_000_000_000L;
                character.playAwardSoundAnim97();
            }
            case VAR_QBits_QuestsDone -> {
                QuestBit questBit = QuestBit.of(value);
                if (!pParty._questBits.test(questBit) && !pQuestTable.get(questBit).isEmpty()) {
                    flashQuestBook();
                    character.playAwardSoundAnim97Face(SpeechId.SPEECH_QUEST_GOT);
                }
                pParty._questBits.set(questBit);
            }
            case VAR_PlayerItemInHands -> {
                Item item = new Item();
                item.flags = Flags.of(ItemFlag.ITEM_IDENTIFIED);
                item.itemId = ItemId.of(value);
                item.postGenerate(ItemSource.ITEM_SOURCE_SCRIPT);
                markArtifactGenerated(ItemId.of(value));
                pParty.setHoldingItem(item);
            }
            case VAR_FixedGold -> pParty.partyFindsGold(value, GoldReceivePolicy.GOLD_RECEIVE_NOSHARE_MSG);
            case VAR_FixedFood -> {
                pParty.giveFood(value);
                setStatusEvent(LstrId.LSTR_YOU_FIND_LU_FOOD, value);
                character.playAwardSound();
            }
            case VAR_MajorCondition -> {
                character.resetAllConditions();
                character.playAwardSoundAnim97();
            }
            case VAR_AutoNotes -> {
                if (!pParty._autonoteBits.test(value) && !pAutonoteTxt[value].pText.isEmpty()) {
                    character.playReaction(SpeechId.SPEECH_AWARD_GOT);
                    flashAutonotesBook(pAutonoteTxt[value].eType);
                    spellFxRenderer().setPlayerBuffAnim(SpellId.SPELL_QUEST_COMPLETED, character.characterIndex());
                }
                pParty._autonoteBits.set(value);
                character.playAwardSound();
            }
            case VAR_PlayerBits -> character._characterEventBits.set(value);
            case VAR_NPCs2 -> hireNpc(value);
            case VAR_NumSkillPoints -> character.uSkillPoints += value;
            case VAR_ReputationInCurrentLocation -> {
                LocationInfo location = currentLocationInfo();
                location.reputation = Math.min(location.reputation + value, 10000);
            }
            case VAR_GoldInBank -> pParty.uNumGoldInBank += value;
            case VAR_NumDeaths -> pParty.uNumDeaths += value;
            case VAR_NumBounties -> pParty.uNumBountiesCollected += value;
            case VAR_PrisonTerms -> pParty.uNumPrisonTerms += value;
            default -> Logger.logger().error("Adding unsupported evt variable {}", var.value());
        }
    }

    /**
     * @param character                     Character the script takes from.
     * @param var                           Variable to subtract from.
     * @param value                         Amount or id to take away.
     * @return                              False if the subtraction could not be performed, e.g. the party doesn't
     *                                      have enough gold. A script that hits this is aborted.
     */
    //----- (0044B9C4) --------------------------------------------------------
    public static boolean subtractEvtVariable(OeCharacter character, EvtVariable var, int value) {
        if (isMapVariable(var)) {
            mapVars()[var.value() - EvtVariable.VAR_MapPersistentVariable_0.value()] =
                    (byte) (mapVars()[var.value() - EvtVariable.VAR_MapPersistentVariable_0.value()] - value);
            return true;
        }

        if (isDecorVariable(var)) {
            decorVars()[var.value() - EvtVariable.VAR_MapPersistentDecorVariable_0.value()] =
                    (byte) (decorVars()[var.value() - EvtVariable.VAR_MapPersistentDecorVariable_0.value()] - value);
            return true;
        }

        if (var == EvtVariable.VAR_ThieverySkill) {
            Logger.logger().error("Thieving unsupported");
            return true;
        }

        Skill skill = skillOf(var);
        if (skill != null) {
            character.subtractSkillByEvent(skill, value);
            character.playAwardSoundAnimSubtract();
            return true;
        }

        Condition condition = conditionOf(var);
        if (condition != null) {
            character.conditions.reset(condition);
            character.playAwardSoundAnimSubtract();
            return true;
        }

        ArenaLevel arenaLevel = arenaLevelOf(var);
        if (arenaLevel != null) {
            pParty.uNumArenaWins.set(arenaLevel, (pParty.uNumArenaWins.get(arenaLevel) - value) & 0xFF);
            return true;
        }

        NumberField field = numberFieldOf(var);
        if (field != null) {
            field.set().accept(character, field.get().applyAsInt(character) - field.subtrahend().applyAsInt(value));
            if (field.speech() == null) {
                character.playAwardSoundAnimSubtract();
            } else {
                boolean isFireOrAirBonus = var == EvtVariable.VAR_FireResistanceBonus
                        || var == EvtVariable.VAR_AirResistanceBonus;
                character.playAwardSoundAnimSubtractFace(
                        isFireOrAirBonus ? SpeechId.SPEECH_STAT_BASE_INC : field.speech());
            }
            return true;
        }

        switch (var) {
            case VAR_CurrentHP -> {
                character.receiveDamage(value, DamageType.DAMAGE_PHYSICAL);
                character.playAwardSoundAnimSubtract();
            }
            case VAR_CurrentSP -> {
                character.mana = Math.max(character.mana - value, 0);
                character.playAwardSoundAnimSubtract();
            }
            case VAR_Age -> character.sAgeModifier -= (short) value;
            case VAR_Award -> character._achievedAwardsBits.reset(AwardId.of(value));
            case VAR_Experience -> {
                character.experience -= value;
                character.playAwardSoundAnimSubtract();
            }
            case VAR_QBits_QuestsDone -> {
                pParty._questBits.reset(QuestBit.of(value));
                character.playReaction(SpeechId.SPEECH_AWARD_GOT);
            }
            case VAR_PlayerItemInHands -> {
                InventoryEntry entry = character.inventory.find(ItemId.of(value));
                if (entry.isValid()) {
                    character.inventory.take(entry);
                } else if (pParty.pPickedItem.itemId == ItemId.of(value)) {
                    pParty.takeHoldingItem();
                }
            }
            case VAR_FixedGold -> {
                if (value > pParty.getGold())
                    return false;
                pParty.takeGold(value);
            }
            case VAR_RandomGold -> {
                int gold = Math.min(grng.random(value) + 1, pParty.getGold());
                pParty.takeGold(gold);
                setStatusEvent(LstrId.LSTR_YOU_LOSE_LU_GOLD, gold);
                drawFoodAndGold();
            }
            case VAR_FixedFood -> {
                pParty.takeFood(value);
                character.playAwardSoundAnimSubtract();
            }
            case VAR_RandomFood -> {
                int food = Math.min(grng.random(value) + 1, pParty.getFood());
                pParty.takeFood(food);
                setStatusEvent(LstrId.LSTR_YOU_LOSE_LU_FOOD, food);
                drawFoodAndGold();
                character.playAwardSoundAnimSubtract();
            }
            case VAR_AutoNotes -> pParty._autonoteBits.reset(value);
            case VAR_PlayerBits -> character._characterEventBits.reset(value);
            case VAR_NPCs2 -> {
                int speaker = speakingNpcId;
                if (NPC.getNPCType(speaker) == NpcType.NPC_TYPE_QUEST && speaker == value) {
                    npcIdToDismissAfterDialogue = value;
                } else {
                    npcIdToDismissAfterDialogue = 0;
                    pParty.hirelingScrollPosition = 0;
                    pNPCStats.pNPCData[value].flags = pNPCStats.pNPCData[value].flags.without(NpcFlag.NPC_HIRED);
                    pParty.countHirelings();
                }
            }
            case VAR_HiredNPCHasSpeciality -> dismissHirelings(NpcProfession.of(value));
            case VAR_NumSkillPoints -> character.uSkillPoints =
                    value <= character.uSkillPoints ? character.uSkillPoints - value : 0;
            case VAR_ReputationInCurrentLocation -> {
                LocationInfo location = currentLocationInfo();
                location.reputation = Math.max(location.reputation - value, -10000);
            }
            case VAR_GoldInBank -> {
                if (value > pParty.uNumGoldInBank)
                    return false;
                pParty.uNumGoldInBank -= value;
            }
            case VAR_NumDeaths -> pParty.uNumDeaths -= value;
            case VAR_NumBounties -> pParty.uNumBountiesCollected -= value;
            case VAR_PrisonTerms -> pParty.uNumPrisonTerms -= value;
            default -> Logger.logger().error("Subtracting unsupported evt variable {}", var.value());
        }
        return true;
    }

    private static boolean isInRange(int value, int first, int last) {
        return value >= first && value <= last;
    }

    private static boolean isBetween(EvtVariable var, EvtVariable first, EvtVariable last) {
        return isInRange(var.value(), first.value(), last.value());
    }

    private static boolean isMapVariable(EvtVariable var) {
        return isBetween(var, EvtVariable.VAR_MapPersistentVariable_0, EvtVariable.VAR_MapPersistentVariable_74);
    }

    private static boolean isDecorVariable(EvtVariable var) {
        return isBetween(var, EvtVariable.VAR_MapPersistentDecorVariable_0,
                EvtVariable.VAR_MapPersistentDecorVariable_24);
    }

    private static boolean isHistoryVariable(EvtVariable var) {
        return isBetween(var, EvtVariable.VAR_History_0, EvtVariable.VAR_History_28);
    }

    private static boolean isCounterVariable(EvtVariable var) {
        return isBetween(var, EvtVariable.VAR_Counter1, EvtVariable.VAR_Counter10);
    }

    private static boolean isUnknownTimeEvent(EvtVariable var) {
        return isBetween(var, EvtVariable.VAR_UnknownTimeEvent0, EvtVariable.VAR_UnknownTimeEvent19);
    }

    private static boolean compareSkillValue(int valueToCompare, CombinedSkillValue skillValue) {
        int actual = valueToCompare <= 63 ? skillValue.level() : skillValue.joined();
        return actual >= valueToCompare;
    }

    private static Skill skillOf(EvtVariable var) {
        return switch (var) {
            case VAR_StaffSkill -> Skill.SKILL_STAFF;
            case VAR_SwordSkill -> Skill.SKILL_SWORD;
            case VAR_DaggerSkill -> Skill.SKILL_DAGGER;
            case VAR_AxeSkill -> Skill.SKILL_AXE;
            case VAR_SpearSkill -> Skill.SKILL_SPEAR;
            case VAR_BowSkill -> Skill.SKILL_BOW;
            case VAR_MaceSkill -> Skill.SKILL_MACE;
            case VAR_BlasterSkill -> Skill.SKILL_BLASTER;
            case VAR_ShieldSkill -> Skill.SKILL_SHIELD;
            case VAR_LeatherSkill -> Skill.SKILL_LEATHER;
            case VAR_SkillChain -> Skill.SKILL_CHAIN;
            case VAR_PlateSkill -> Skill.SKILL_PLATE;
            case VAR_FireSkill -> Skill.SKILL_FIRE;
            case VAR_AirSkill -> Skill.SKILL_AIR;
            case VAR_WaterSkill -> Skill.SKILL_WATER;
            case VAR_EarthSkill -> Skill.SKILL_EARTH;
            case VAR_SpiritSkill -> Skill.SKILL_SPIRIT;
            case VAR_MindSkill -> Skill.SKILL_MIND;
            case VAR_BodySkill -> Skill.SKILL_BODY;
            case VAR_LightSkill -> Skill.SKILL_LIGHT;
            case VAR_DarkSkill -> Skill.SKILL_DARK;
            case VAR_IdentifyItemSkill -> Skill.SKILL_ITEM_ID;
            case VAR_MerchantSkill -> Skill.SKILL_MERCHANT;
            case VAR_RepairSkill -> Skill.SKILL_REPAIR;
            case VAR_BodybuildingSkill -> Skill.SKILL_BODYBUILDING;
            case VAR_MeditationSkill -> Skill.SKILL_MEDITATION;
            case VAR_PerceptionSkill -> Skill.SKILL_PERCEPTION;
            case VAR_DiplomacySkill -> Skill.SKILL_DIPLOMACY;
            case VAR_ThieverySkill -> Skill.SKILL_THIEVERY;
            case VAR_DisarmTrapSkill -> Skill.SKILL_TRAP_DISARM;
            case VAR_DodgeSkill -> Skill.SKILL_DODGE;
            case VAR_UnarmedSkill -> Skill.SKILL_UNARMED;
            case VAR_IdentifyMonsterSkill -> Skill.SKILL_MONSTER_ID;
            case VAR_ArmsmasterSkill -> Skill.SKILL_ARMSMASTER;
            case VAR_StealingSkill -> Skill.SKILL_STEALING;
            case VAR_AlchemySkill -> Skill.SKILL_ALCHEMY;
            case VAR_LearningSkill -> Skill.SKILL_LEARNING;
            default -> null;
        };
    }

    private static Condition conditionOf(EvtVariable var) {
        return switch (var) {
            case VAR_Cursed -> Condition.CONDITION_CURSED;
            case VAR_Weak -> Condition.CONDITION_WEAK;
            case VAR_Asleep -> Condition.CONDITION_SLEEP;
            case VAR_Afraid -> Condition.CONDITION_FEAR;
            case VAR_Drunk -> Condition.CONDITION_DRUNK;
            case VAR_Insane -> Condition.CONDITION_INSANE;
            case VAR_PoisonedGreen -> Condition.CONDITION_POISON_WEAK;
            case VAR_DiseasedGreen -> Condition.CONDITION_DISEASE_WEAK;
            case VAR_PoisonedYellow -> Condition.CONDITION_POISON_MEDIUM;
            case VAR_DiseasedYellow -> Condition.CONDITION_DISEASE_MEDIUM;
            case VAR_PoisonedRed -> Condition.CONDITION_POISON_SEVERE;
            case VAR_DiseasedRed -> Condition.CONDITION_DISEASE_SEVERE;
            case VAR_Paralyzed -> Condition.CONDITION_PARALYZED;
            case VAR_Unconsious -> Condition.CONDITION_UNCONSCIOUS;
            case VAR_Dead -> Condition.CONDITION_DEAD;
            case VAR_Stoned -> Condition.CONDITION_PETRIFIED;
            case VAR_Eradicated -> Condition.CONDITION_ERADICATED;
            default -> null;
        };
    }

    private static ArenaLevel arenaLevelOf(EvtVariable var) {
        return switch (var) {
            case VAR_ArenaWinsPage -> ArenaLevel.ARENA_LEVEL_PAGE;
            case VAR_ArenaWinsSquire -> ArenaLevel.ARENA_LEVEL_SQUIRE;
            case VAR_ArenaWinsKnight -> ArenaLevel.ARENA_LEVEL_KNIGHT;
            case VAR_ArenaWinsLord -> ArenaLevel.ARENA_LEVEL_LORD;
            default -> null;
        };
    }

    private static NumberField numberFieldOf(EvtVariable var) {
        return switch (var) {
            case VAR_ACModifier ->
                    byteField(c -> c.sACModifier, (c, v) -> c.sACModifier = (short) v);
            case VAR_BaseLevel -> byteField(c -> c.uLevel, (c, v) -> c.uLevel = v & 0xFFFF);
            case VAR_LevelModifier -> byteField(c -> c.sLevelModifier, (c, v) -> c.sLevelModifier = (short) v);
            case VAR_BaseMight -> baseStat(Attribute.ATTRIBUTE_MIGHT);
            case VAR_BaseIntellect -> baseStat(Attribute.ATTRIBUTE_INTELLIGENCE);
            case VAR_BasePersonality -> baseStat(Attribute.ATTRIBUTE_PERSONALITY);
            case VAR_BaseEndurance -> baseStat(Attribute.ATTRIBUTE_ENDURANCE);
            case VAR_BaseSpeed -> baseStat(Attribute.ATTRIBUTE_SPEED);
            case VAR_BaseAccuracy -> baseStat(Attribute.ATTRIBUTE_ACCURACY);
            case VAR_BaseLuck -> baseStat(Attribute.ATTRIBUTE_LUCK);
            case VAR_MightBonus, VAR_ActualMight -> statBonus(Attribute.ATTRIBUTE_MIGHT);
            case VAR_IntellectBonus, VAR_ActualIntellect -> statBonus(Attribute.ATTRIBUTE_INTELLIGENCE);
            case VAR_PersonalityBonus, VAR_ActualPersonality -> statBonus(Attribute.ATTRIBUTE_PERSONALITY);
            case VAR_EnduranceBonus, VAR_ActualEndurance -> statBonus(Attribute.ATTRIBUTE_ENDURANCE);
            case VAR_SpeedBonus, VAR_ActualSpeed -> statBonus(Attribute.ATTRIBUTE_SPEED);
            case VAR_AccuracyBonus, VAR_ActualAccuracy -> statBonus(Attribute.ATTRIBUTE_ACCURACY);
            case VAR_LuckBonus, VAR_ActualLuck -> statBonus(Attribute.ATTRIBUTE_LUCK);
            case VAR_FireResistance -> resistance(c -> c.sResFireBase, (c, v) -> c.sResFireBase = (short) v);
            case VAR_AirResistance -> resistance(c -> c.sResAirBase, (c, v) -> c.sResAirBase = (short) v);
            case VAR_WaterResistance -> resistance(c -> c.sResWaterBase, (c, v) -> c.sResWaterBase = (short) v);
            case VAR_EarthResistance -> resistance(c -> c.sResEarthBase, (c, v) -> c.sResEarthBase = (short) v);
            case VAR_SpiritResistance -> resistance(c -> c.sResSpiritBase, (c, v) -> c.sResSpiritBase = (short) v);
            case VAR_MindResistance -> resistance(c -> c.sResMindBase, (c, v) -> c.sResMindBase = (short) v);
            case VAR_BodyResistance -> resistance(c -> c.sResBodyBase, (c, v) -> c.sResBodyBase = (short) v);
            case VAR_LightResistance -> resistance(c -> c.sResLightBase, (c, v) -> c.sResLightBase = (short) v);
            case VAR_DarkResistance -> resistance(c -> c.sResDarkBase, (c, v) -> c.sResDarkBase = (short) v);
            case VAR_MagicResistance -> resistance(c -> c.sResMagicBase, (c, v) -> c.sResMagicBase = (short) v);
            case VAR_FireResistanceBonus ->
                    resistanceBonus(c -> c.sResFireBonus, (c, v) -> c.sResFireBonus = (short) v);
            case VAR_AirResistanceBonus ->
                    resistanceBonus(c -> c.sResAirBonus, (c, v) -> c.sResAirBonus = (short) v);
            case VAR_WaterResistanceBonus ->
                    resistanceBonus(c -> c.sResWaterBonus, (c, v) -> c.sResWaterBonus = (short) v);
            case VAR_EarthResistanceBonus ->
                    resistanceBonus(c -> c.sResEarthBonus, (c, v) -> c.sResEarthBonus = (short) v);
            case VAR_SpiritResistanceBonus ->
                    resistanceBonus(c -> c.sResSpiritBonus, (c, v) -> c.sResSpiritBonus = (short) v);
            case VAR_MindResistanceBonus ->
                    resistanceBonus(c -> c.sResMindBonus, (c, v) -> c.sResMindBonus = (short) v);
            case VAR_BodyResistanceBonus ->
                    resistanceBonus(c -> c.sResBodyBonus, (c, v) -> c.sResBodyBonus = (short) v);
            case VAR_LightResistanceBonus ->
                    resistanceBonus(c -> c.sResLightBonus, (c, v) -> c.sResLightBonus = (short) v);
            case VAR_DarkResistanceBonus ->
                    resistanceBonus(c -> c.sResDarkBonus, (c, v) -> c.sResDarkBonus = (short) v);
            case VAR_MagicResistanceBonus ->
                    resistanceBonus(c -> c.sResMagicBonus, (c, v) -> c.sResMagicBonus = (short) v);
            default -> null;
        };
    }

    private static NumberField byteField(ToIntFunction<OeCharacter> get, ObjIntConsumer<OeCharacter> set) {
        return new NumberField(get, set, null, value -> value & 0xFF);
    }

    private static NumberField baseStat(Attribute attribute) {
        return new NumberField(c -> c._stats.get(attribute), (c, v) -> c._stats.set(attribute, v),
                SpeechId.SPEECH_STAT_BASE_INC, value -> value & 0xFFFF);
    }

    private static NumberField statBonus(Attribute attribute) {
        return new NumberField(c -> c._statBonuses.get(attribute), (c, v) -> c._statBonuses.set(attribute, v),
                SpeechId.SPEECH_STAT_BONUS_INC, value -> value & 0xFFFF);
    }

    private static NumberField resistance(ToIntFunction<OeCharacter> get, ObjIntConsumer<OeCharacter> set) {
        return new NumberField(get, set, SpeechId.SPEECH_STAT_BASE_INC, value -> (short) value);
    }

    private static NumberField resistanceBonus(ToIntFunction<OeCharacter> get, ObjIntConsumer<OeCharacter> set) {
        return new NumberField(get, set, SpeechId.SPEECH_STAT_BONUS_INC, value -> (short) value);
    }

    private static void addSaturating(byte[] variables, int index, int value) {
        if (255 - value > (variables[index] & 0xFF)) {
            variables[index] = (byte) (variables[index] + value);
        } else {
            variables[index] = (byte) 255;
        }
    }

    private static void addHistoryEvent(OeCharacter character, EvtVariable var) {
        int index = historyIndex(var);
        if (!pParty.PartyTimes.HistoryEventTimes[index].isValid()) {
            pParty.PartyTimes.HistoryEventTimes[index] = pParty.getPlayingTime();
            if (!pHistoryTable.historyLines[1 + index].pText.isEmpty()) {
                flashHistoryBook();
                character.playAwardSound();
            }
        }
    }

    private static void startCounter(EvtVariable var) {
        pParty.PartyTimes.CounterEventValues[var.value() - EvtVariable.VAR_Counter1.value()] = pParty.getPlayingTime();
    }

    private static void hireNpc(int npcIndex) {
        pParty.hirelingScrollPosition = 0;
        pNPCStats.pNPCData[npcIndex].flags = pNPCStats.pNPCData[npcIndex].flags.with(NpcFlag.NPC_HIRED);
        pParty.countHirelings();
    }

    private static void dismissHirelings(NpcProfession profession) {
        for (int i = 0; i < pNPCStats.uNumNewNPCs; i++)
            if (pNPCStats.pNPCData[i].profession == profession)
                pNPCStats.pNPCData[i].flags = pNPCStats.pNPCData[i].flags.without(NpcFlag.NPC_HIRED);
        for (int i = 0; i < pParty.pHirelings.length; i++)
            if (pParty.pHirelings[i].profession == profession)
                pParty.pHirelings[i] = new NPCData();
        pParty.hirelingScrollPosition = 0;
        pParty.countHirelings();
    }

    // Not used in MM6, where 470 is a book of regeneration.
    private static int circusPrizePoints() {
        int points = 0;
        for (OeCharacter member : pParty.pCharacters) {
            for (InventoryEntry entry : member.inventory.entries()) {
                points += switch (entry.get().itemId) {
                    case ITEM_SPELLBOOK_REGENERATION -> 1;
                    case ITEM_SPELLBOOK_CURE_POISON -> 3;
                    case ITEM_SPELLBOOK_LIGHT_BOLT -> 5;
                    default -> 0;
                };
            }
        }
        return points;
    }

    private static void turnIntoLich(OeCharacter character) {
        for (InventoryEntry entry : character.inventory.entries()) {
            Item item = entry.get();
            if (item.itemId == ItemId.ITEM_QUEST_LICH_JAR_EMPTY) {
                item.itemId = ItemId.ITEM_QUEST_LICH_JAR_FULL;
                item.lichJarCharacterIndex = character.characterIndex();
            }
        }

        character.sResFireBase = (short) Math.max(character.sResFireBase, 20);
        character.sResAirBase = (short) Math.max(character.sResAirBase, 20);
        character.sResWaterBase = (short) Math.max(character.sResWaterBase, 20);
        character.sResEarthBase = (short) Math.max(character.sResEarthBase, 20);
        character.sResMindBase = 200;
        character.sResBodyBase = 200;
        character.resetCondition(Condition.CONDITION_ZOMBIE);

        Sex sex = character.getSexByVoice();
        character.uPrevVoiceID = character.uVoiceID;
        character.uPrevFace = character.uCurrentFace;
        int lichFace = sex == Sex.SEX_FEMALE ? 21 : 20;
        character.uCurrentFace = lichFace;
        character.uVoiceID = lichFace;
        reloadPlayerPortraits(character.characterIndex(), character.uCurrentFace);
    }

    private static void markArtifactGenerated(ItemId itemId) {
        if (ItemEnumFunctions.isSpawnableArtifact(itemId))
            pParty.isArtifactGenerated.set(itemId, true);
    }

    private static byte[] mapVars() {
        return Processor.deps.mapVars();
    }

    private static byte[] decorVars() {
        return Processor.deps.decorVars();
    }

    private static void setStatusEvent(LstrId message, int amount) {
        Processor.deps.setStatusEvent(localization.format(message, amount));
    }

    private static void drawFoodAndGold() {
        UIGame.gameUIDrawFoodAndGold();
    }

    private static void reloadPlayerPortraits(int playerId, int faceId) {
        UIGame.gameUIReloadPlayerPortraits(playerId, faceId);
    }

    private static void flashHistoryBook() {
        UIGame.bFlashHistoryBook = true;
    }

    private static void flashQuestBook() {
        UIGame.bFlashQuestBook = true;
    }

    private static void flashAutonotesBook(AutonoteType type) {
        UIGame.bFlashAutonotesBook = true;
        GUIWindowAutonotesBook.autonoteBookDisplayType = type;
    }

    private static SpellFxRenderer spellFxRenderer() {
        return EngineIocContainer.resolveSpellFxRenderer();
    }
}
