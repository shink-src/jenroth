package org.jenroth.engine.objects;

import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.MapEnumFunctions.isHirelingsBlockedOnMap;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.PartyBuff.PARTY_BUFF_FLY;
import static org.jenroth.engine.PartyBuff.PARTY_BUFF_WATER_WALK;
import static org.jenroth.engine.data.SoundId.SOUND_fizzle;
import static org.jenroth.engine.data.SoundId.SOUND_heal;
import static org.jenroth.engine.data.SoundPlaybackMode.SOUND_MODE_UI;
import static org.jenroth.engine.graphics.LocationFunctions.uCurrentlyLoadedLevelType;
import static org.jenroth.engine.objects.Condition.CONDITION_CURSED;
import static org.jenroth.engine.objects.Condition.CONDITION_ERADICATED;
import static org.jenroth.engine.objects.Condition.CONDITION_UNCONSCIOUS;
import static org.jenroth.engine.objects.Mastery.MASTERY_MASTER;
import static org.jenroth.engine.objects.SpeechId.SPEECH_TEMPLE_HEAL;
import static org.jenroth.engine.spells.SpellId.SPELL_AIR_FLY;
import static org.jenroth.engine.spells.SpellId.SPELL_WATER_WATER_WALK;
import static org.jenroth.engine.tables.NPCStats.pNPCStats;
import static org.jenroth.engine.tables.NPCStats.pNPCTopics;
import static org.jenroth.library.logger.Logger.MM_WARNING;
import static org.jenroth.media.audio.AudioPlayer.pAudioPlayer;

import org.jenroth.core.time.Duration;
import org.jenroth.engine.LevelType;
import org.jenroth.engine.LstrId;
import org.jenroth.engine.ObjectType;
import org.jenroth.engine.Pid;
import org.jenroth.engine.spells.CastSpellInfo;
import org.jenroth.engine.spells.SpellId;
import org.jenroth.engine.tables.NPCData;
import org.jenroth.engine.tables.NpcFlag;
import org.jenroth.gui.UIMessageType;
import org.jenroth.utility.Segment;

public final class NPC {
    // All conditions for alive character excluding zombie
    private static final Segment<Condition> standardConditionsExcludeDead =
            Segment.of(CONDITION_CURSED, CONDITION_UNCONSCIOUS);

    // All conditions including dead character ones, but still excluding zombie
    private static final Segment<Condition> standardConditionsIncludeDead =
            Segment.of(CONDITION_CURSED, CONDITION_ERADICATED);

    private NPC() {}

    // TODO(Nik-RE-dev): remove
    //----- (0047730C) --------------------------------------------------------
    public static boolean CheckPortretAgainstSex(int a1, Sex sex) {
        return true;
    }

    public static boolean PartyHasDragon() {
        return pNPCStats.pNPCData[57].Hired();
    }

    //----- (00476395) --------------------------------------------------------
    // 0x26 Wizard eye at skill level 2
    public static boolean CheckHiredNPCSpeciality(NpcProfession prof) {
        if (isHirelingsBlockedOnMap(engine._currentLoadedMapId))
            return false;

        for (int i = 0; i < pNPCStats.uNumNewNPCs; ++i)
            if (pNPCStats.pNPCData[i].profession == prof && pNPCStats.pNPCData[i].flags.has(NpcFlag.NPC_HIRED))
                return true;
        return pParty.pHirelings[0].profession == prof
                || pParty.pHirelings[1].profession == prof;
    }

    //----- (004BB756) --------------------------------------------------------
    public static int UseNPCSkill(NpcProfession profession, int id) {
        switch (profession) {
            case NPC_PROFESSION_HEALER -> {
                for (OeCharacter player : pParty.pCharacters) {
                    player.health = player.GetMaxHealth();
                    player.playReaction(SPEECH_TEMPLE_HEAL);
                }
                pAudioPlayer.playExclusiveSound(SOUND_heal);
            }

            case NPC_PROFESSION_EXPERT_HEALER -> {
                for (OeCharacter player : pParty.pCharacters) {
                    player.health = player.GetMaxHealth();
                    for (Condition condition : standardConditionsExcludeDead)
                        player.conditions.reset(condition);
                    player.playReaction(SPEECH_TEMPLE_HEAL);
                }
                pAudioPlayer.playExclusiveSound(SOUND_heal);
            }

            case NPC_PROFESSION_MASTER_HEALER -> {
                for (OeCharacter player : pParty.pCharacters) {
                    player.health = player.GetMaxHealth();
                    for (Condition condition : standardConditionsIncludeDead) // Cures all but eradicated and zombie.
                        if (condition != CONDITION_ERADICATED)
                            player.conditions.reset(condition);
                    player.playReaction(SPEECH_TEMPLE_HEAL);
                }
                pAudioPlayer.playExclusiveSound(SOUND_heal);
            }

            case NPC_PROFESSION_COOK -> {
                if (pParty.GetFood() >= 14)
                    return 1;

                pParty.GiveFood(1);
            }

            case NPC_PROFESSION_CHEF -> {
                if (pParty.GetFood() >= 14)
                    return 1;

                if (pParty.GetFood() == 13) {
                    pParty.GiveFood(1);
                } else {
                    pParty.GiveFood(2);
                }
            }

            case NPC_PROFESSION_WIND_MASTER -> {
                if (uCurrentlyLoadedLevelType == LevelType.LEVEL_INDOOR) {
                    engine._statusBar.setEvent(LstrId.LSTR_CAN_NOT_CAST_FLY_INDOORS);
                    pAudioPlayer.playUISound(SOUND_fizzle);
                } else {
                    // Spell power was changed to 0 because it does not have meaning for this buff
                    pParty.pPartyBuffs.get(PARTY_BUFF_FLY).Apply(
                            pParty.GetPlayingTime().plus(Duration.fromHours(2)), MASTERY_MASTER, 0, 0, -1);
                    // Mark buff as GM because NPC buff does not drain mana
                    pParty.pPartyBuffs.get(PARTY_BUFF_FLY).isGM = true;
                    pAudioPlayer.playSpellSound(SPELL_AIR_FLY, false, SOUND_MODE_UI);
                }
            }

            case NPC_PROFESSION_WATER_MASTER -> {
                pParty.pPartyBuffs.get(PARTY_BUFF_WATER_WALK).Apply(
                        pParty.GetPlayingTime().plus(Duration.fromHours(3)), MASTERY_MASTER, 0, 0, -1);
                // Mark buff as GM because NPC buff does not drain mana
                pParty.pPartyBuffs.get(PARTY_BUFF_WATER_WALK).isGM = true;
                pAudioPlayer.playSpellSound(SPELL_WATER_WATER_WALK, false, SOUND_MODE_UI);
            }

            case NPC_PROFESSION_GATE_MASTER -> {
                engine._messageQueue.addMessageCurrentFrame(UIMessageType.UIMSG_Escape, 0, 0);
                engine._messageQueue.addMessageNextFrame(UIMessageType.UIMSG_OnCastTownPortal,
                        new Pid(ObjectType.OBJECT_Character, pParty.pCharacters.length + id).packed(), 0);
            }

            case NPC_PROFESSION_CHAPLAIN -> CastSpellInfo.pushNPCSpell(SpellId.SPELL_SPIRIT_BLESS);
            case NPC_PROFESSION_PIPER -> CastSpellInfo.pushNPCSpell(SpellId.SPELL_SPIRIT_HEROISM);
            case NPC_PROFESSION_FALLEN_WIZARD -> CastSpellInfo.pushNPCSpell(SpellId.SPELL_LIGHT_HOUR_OF_POWER);

            case NPC_PROFESSION_TEACHER, NPC_PROFESSION_INSTRUCTOR, NPC_PROFESSION_ARMS_MASTER,
                    NPC_PROFESSION_WEAPONS_MASTER, NPC_PROFESSION_APPRENTICE, NPC_PROFESSION_MYSTIC,
                    NPC_PROFESSION_SPELL_MASTER, NPC_PROFESSION_TRADER, NPC_PROFESSION_MERCHANT, NPC_PROFESSION_SCOUT,
                    NPC_PROFESSION_HERBALIST, NPC_PROFESSION_APOTHECARY, NPC_PROFESSION_TINKER,
                    NPC_PROFESSION_LOCKSMITH, NPC_PROFESSION_FOOL, NPC_PROFESSION_CHIMNEY_SWEEP, NPC_PROFESSION_PORTER,
                    NPC_PROFESSION_QUARTER_MASTER, NPC_PROFESSION_FACTOR, NPC_PROFESSION_BANKER,
                    NPC_PROFESSION_HORSEMAN, NPC_PROFESSION_BARD, NPC_PROFESSION_ENCHANTER,
                    NPC_PROFESSION_CARTOGRAPHER, NPC_PROFESSION_EXPLORER, NPC_PROFESSION_PIRATE,
                    NPC_PROFESSION_SQUIRE, NPC_PROFESSION_PSYCHIC, NPC_PROFESSION_GYPSY, NPC_PROFESSION_DIPLOMAT,
                    NPC_PROFESSION_DUPER, NPC_PROFESSION_BURGLAR, NPC_PROFESSION_ACOLYTE, NPC_PROFESSION_INITIATE,
                    NPC_PROFESSION_PRELATE, NPC_PROFESSION_MONK, NPC_PROFESSION_SAGE, NPC_PROFESSION_HUNTER -> {}

            default -> {
                assert false : "Invalid enum value";
            }
        }
        return 0;
    }

    public static String GetProfessionActionText(NpcProfession prof) {
        return switch (prof) {
            case NPC_PROFESSION_HEALER, NPC_PROFESSION_EXPERT_HEALER, NPC_PROFESSION_MASTER_HEALER,
                    NPC_PROFESSION_COOK, NPC_PROFESSION_CHEF, NPC_PROFESSION_WIND_MASTER,
                    NPC_PROFESSION_WATER_MASTER, NPC_PROFESSION_GATE_MASTER, NPC_PROFESSION_CHAPLAIN,
                    NPC_PROFESSION_PIPER, NPC_PROFESSION_FALLEN_WIZARD -> pNPCStats.pProfessions.get(prof).pActionText;
            // TODO(captainurist): This looks broken.
            // pNPCTopics[407].pTopic = "Mind Guild Membership"
            // pNPCTopics[407].pText = "With Expert Air Magic you can learn all of the Expert spells for this element..."
            // Double broken!
            default -> pNPCTopics[407].pTopic;
        };
    }

    /**
     * @param npcId                     If positive, means ID of NPC (quest or hireable). If negative, then it's
     *                                  absolute value minus one is index of party hireling.
     * @return                          The NPC data.
     */
    //----- (004459F9) --------------------------------------------------------
    public static NPCData getNPCData(int npcId) {
        if (npcId >= 0) {
            if (npcId < 5000) {
                if (npcId >= 501)
                    MM_WARNING("NPC id exceeds MAX_DATA!");
                return pNPCStats.pNPCData[npcId];
            } else {
                return pNPCStats.pAdditionalNPC[npcId - 5000];
            }
        } else {
            FlatHirelings buf = new FlatHirelings();
            buf.Prepare();

            return buf.Get(Math.abs(npcId) - 1);
        }
    }

    /**
     * Restores NPC names from the npcdata.txt name table and hireling names from party data on level load.
     */
    //----- (00476C60) --------------------------------------------------------
    public static void setNPCNamesOnLoad() {
        for (int i = 1; i < pNPCStats.uNumNewNPCs; ++i)
            pNPCStats.pNPCData[i].name = pNPCStats.pNPCUnicNames[i];

        if (!pParty.pHirelings[0].name.isEmpty())
            pParty.pHirelings[0].name = pParty.pHireling1Name;
        if (!pParty.pHirelings[1].name.isEmpty())
            pParty.pHirelings[1].name = pParty.pHireling2Name;
    }

    //----- (00445C8B) --------------------------------------------------------
    public static NpcType getNPCType(int npcId) {
        if (npcId >= 0) {
            if (npcId < 5000)
                return NpcType.NPC_TYPE_QUEST;
            return NpcType.NPC_TYPE_HIREABLE;
        }

        FlatHirelings buf = new FlatHirelings();
        buf.Prepare();

        return buf.IsFollower(Math.abs(npcId) - 1) ? NpcType.NPC_TYPE_QUEST : NpcType.NPC_TYPE_HIREABLE;
    }
}
