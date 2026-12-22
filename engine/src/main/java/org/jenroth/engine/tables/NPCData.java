package org.jenroth.engine.tables;

import org.jenroth.engine.data.HouseId;
import org.jenroth.engine.objects.NpcProfession;
import org.jenroth.engine.objects.Sex;
import org.jenroth.utility.Flags;

public class NPCData {
    public String name = ""; // Actual NPC name as displayed in-game.
    public int portraitId = 0; // Portrait texture is "npcXXX" in icons.lod.
    public Flags<NpcFlag> flags = Flags.none();
    public int fame = 0; // Fame requirement for NPC to talk to the party, unused.
    public int rep = 0; // NPC's reputation, is it even used in the game?
    public HouseId house = HouseId.HOUSE_INVALID; // House where this NPC is in.
    public NpcProfession profession = NpcProfession.NPC_PROFESSION_NONE;
    public int greetingIndex = 0; // Index into "npcgreet.txt" for this NPC's greeting.
    public boolean canJoin = false;
    public int field_24 = 0;
    public int dialogue_1_evt_id = 0; // dialogue options that are defined by script
    public int dialogue_2_evt_id = 0; // = 0  == unused
    public int dialogue_3_evt_id = 0; // can also be idx in pNPCTopics
    public int dialogue_4_evt_id = 0; // and absolutely crazy stuff when it's in party hierlings (npc2)
    public int dialogue_5_evt_id = 0;
    public int dialogue_6_evt_id = 0;
    public Sex sex = Sex.SEX_MALE;
    public int hasUsedAbility = 0;
    public int newsTopic = 0;

    public boolean Hired() {
        return flags.has(NpcFlag.NPC_HIRED);
    }

    public NPCData copy() {
        NPCData result = new NPCData();
        result.name = name;
        result.portraitId = portraitId;
        result.flags = flags;
        result.fame = fame;
        result.rep = rep;
        result.house = house;
        result.profession = profession;
        result.greetingIndex = greetingIndex;
        result.canJoin = canJoin;
        result.field_24 = field_24;
        result.dialogue_1_evt_id = dialogue_1_evt_id;
        result.dialogue_2_evt_id = dialogue_2_evt_id;
        result.dialogue_3_evt_id = dialogue_3_evt_id;
        result.dialogue_4_evt_id = dialogue_4_evt_id;
        result.dialogue_5_evt_id = dialogue_5_evt_id;
        result.dialogue_6_evt_id = dialogue_6_evt_id;
        result.sex = sex;
        result.hasUsedAbility = hasUsedAbility;
        result.newsTopic = newsTopic;
        return result;
    }
}
