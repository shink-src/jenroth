package org.jenroth.engine.evt;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.jenroth.engine.evt.EvtOpcode.EVENT_Add;
import static org.jenroth.engine.evt.EvtOpcode.EVENT_CastSpell;
import static org.jenroth.engine.evt.EvtOpcode.EVENT_CheckItemsCount;
import static org.jenroth.engine.evt.EvtOpcode.EVENT_CheckSkill;
import static org.jenroth.engine.evt.EvtOpcode.EVENT_Compare;
import static org.jenroth.engine.evt.EvtOpcode.EVENT_Exit;
import static org.jenroth.engine.evt.EvtOpcode.EVENT_ForPartyMember;
import static org.jenroth.engine.evt.EvtOpcode.EVENT_IsActorKilled;
import static org.jenroth.engine.evt.EvtOpcode.EVENT_OpenChest;
import static org.jenroth.engine.evt.EvtOpcode.EVENT_RandomGoTo;
import static org.jenroth.engine.evt.EvtOpcode.EVENT_ReceiveDamage;
import static org.jenroth.engine.evt.EvtOpcode.EVENT_SetFacesBit;
import static org.jenroth.engine.evt.EvtOpcode.EVENT_SetSprite;
import static org.jenroth.engine.evt.EvtOpcode.EVENT_SetTexture;
import static org.jenroth.engine.evt.EvtOpcode.EVENT_ShowMovie;
import static org.jenroth.engine.evt.EvtOpcode.EVENT_SpeakInHouse;
import static org.jenroth.engine.evt.EvtOpcode.EVENT_StatusText;
import static org.jenroth.engine.evt.EvtOpcode.EVENT_ToggleChestFlag;
import static org.jenroth.engine.evt.EvtSource.EVT_SOURCE_GLOBAL;
import static org.jenroth.engine.evt.EvtSource.EVT_SOURCE_MAP;
import static org.jenroth.engine.evt.EvtTargetCharacter.CHOOSE_PARTY;
import static org.jenroth.engine.evt.EvtVariable.VAR_QBits_QuestsDone;
import static org.jenroth.engine.objects.ActorKillCheckPolicy.KILL_CHECK_GROUPID;
import static org.jenroth.engine.objects.ActorKillCheckPolicy.KILL_CHECK_MONSTERID;
import static org.jenroth.engine.objects.Mastery.MASTERY_EXPERT;
import static org.jenroth.engine.objects.Mastery.MASTERY_GRANDMASTER;
import static org.jenroth.engine.objects.Mastery.MASTERY_NONE;
import static org.jenroth.engine.objects.Mastery.MASTERY_NOVICE;
import static org.jenroth.engine.tables.HouseTable.houseTable;
import static org.jenroth.engine.tables.NPCStats.pNPCTopics;

import org.junit.jupiter.api.Test;
import org.jenroth.engine.data.HouseData;
import org.jenroth.engine.data.HouseId;
import org.jenroth.engine.objects.Mastery;
import org.jenroth.utility.OeException;
import org.jenroth.utility.streams.MemoryInputStream;

class EvtInstructionTest {
    private static EvtInstruction parse(int opcode, int step, int... payload) {
        // An evt record without its size and event id, which `EvtProgram.load` reads.
        byte[] record = new byte[payload.length + 2];
        record[0] = (byte) step;
        record[1] = (byte) opcode;
        for (int i = 0; i < payload.length; i++)
            record[i + 2] = (byte) payload[i];
        return EvtInstruction.parse(new MemoryInputStream(record));
    }

    private static EvtInstruction parse(EvtOpcode opcode, int... payload) {
        return parse(opcode.value(), 0, payload);
    }

    private static String toLua(EvtOpcode opcode, int... payload) {
        return parse(opcode, payload).toString(EVT_SOURCE_MAP);
    }

    @Test
    void parseFields() {
        // Numbers are little endian, a string runs up to its zero, and a byte that Jenroth doesn't keep is skipped.
        EvtInstruction sprite = parse(EVENT_SetSprite.value(), 3, 20, 1, 0, 0, 1, 'd', 'e', 'c', '0', '5', 0);
        assertEquals(EVENT_SetSprite, sprite.opcode);
        assertEquals(3, sprite.step);
        assertEquals(276, sprite.data.sprite_texture_descr.cog);
        assertTrue(sprite.data.sprite_texture_descr.is_visible);
        assertEquals("dec05", sprite.str);

        EvtInstruction movie = parse(EVENT_ShowMovie, 0, 1, 'a', 0);
        assertTrue(movie.data.movie_unknown_field);
        assertEquals("a", movie.str);

        EvtInstruction compare = parse(EVENT_Compare, 0x10, 0, 240, 0, 0, 0, 7);
        assertEquals(VAR_QBits_QuestsDone, compare.data.variable_descr.type());
        assertEquals(240, compare.data.variable_descr.value);
        assertEquals(7, compare.target_step);

        EvtInstruction add = parse(EVENT_Add, 0x15, 0, 0xFF, 0xFF, 0xFF, 0xFF);
        assertEquals(-1, add.data.variable_descr.value);

        EvtInstruction damage = parse(EVENT_ReceiveDamage, 5, 2, 50, 0, 0, 0);
        assertEquals(CHOOSE_PARTY, damage.who());
        assertEquals(50, damage.data.damage_descr.damage);
    }

    @Test
    void parseMasteries() {
        // A spell's mastery is stored from 0 for novice. A skill check's is stored as 0 for any mastery, then from 1
        // for expert.
        assertEquals(MASTERY_NOVICE, spellMastery(0));
        assertEquals(MASTERY_GRANDMASTER, spellMastery(3));

        assertEquals(MASTERY_NONE, checkMastery(0));
        assertEquals(MASTERY_EXPERT, checkMastery(1));
        assertEquals(MASTERY_GRANDMASTER, checkMastery(3));
    }

    private static Mastery spellMastery(int mastery) {
        int[] payload = new int[27];
        payload[1] = mastery;
        return parse(EVENT_CastSpell, payload).data.spell_descr.spellMastery();
    }

    private static Mastery checkMastery(int mastery) {
        return parse(EVENT_CheckSkill, 0, mastery, 4, 0, 0, 0, 9).data.check_skill_descr.skillMastery();
    }

    @Test
    void parseKillCheck() {
        // Monster ids are stored from 0 and kept from 1. Groups and counts are kept as stored.
        EvtInstruction byMonster = parse(EVENT_IsActorKilled, KILL_CHECK_MONSTERID.value(), 10, 0, 0, 0, 2, 5);
        assertEquals(11, byMonster.data.actor_descr.param);
        assertEquals(2, byMonster.data.actor_descr.num);
        assertEquals(5, byMonster.target_step);

        EvtInstruction byGroup = parse(EVENT_IsActorKilled, KILL_CHECK_GROUPID.value(), 10, 0, 0, 0, 2, 5);
        assertEquals(10, byGroup.data.actor_descr.param);
    }

    @Test
    void parseRandomGoTo() {
        // A random jump has six slots, and the ones that hold a zero aren't targets.
        EvtInstruction jump = parse(EVENT_RandomGoTo, 4, 8, 12, 0, 0, 0);
        assertEquals(3, jump.data.random_goto_descr.random_goto_len);
        assertEquals(12, jump.data.random_goto_descr.random_goto[2]);

        assertThrows(OeException.class, () -> parse(EVENT_RandomGoTo, 0, 0, 0, 0, 0, 0));
    }

    @Test
    void parseErrors() {
        // A record that is shorter or longer than its fields is malformed, and so is one that nobody knows the fields
        // of.
        assertDoesNotThrow(() -> parse(EVENT_OpenChest, 3));
        assertThrows(OeException.class, () -> parse(EVENT_OpenChest));
        assertThrows(OeException.class, () -> parse(EVENT_OpenChest, 3, 0));
        assertThrows(OeException.class, () -> parse(EVENT_SetTexture, 1, 0, 0));
        assertThrows(OeException.class, () -> parse(EVENT_CheckItemsCount, 0));
        assertThrows(OeException.class, () -> parse(200, 0, 0));
    }

    @Test
    void toStringNamesHousesAndTopics() {
        // A global event refers to a house and to a topic by number, and the log names them from the data tables.
        HouseData house = houseTable.get(new HouseId(2));
        String oldName = house.name;
        String oldText = pNPCTopics[3].pText;
        house.name = "The Knight's Blade";
        pNPCTopics[3].pText = "Hello";
        try {
            assertEquals("0: evt.EnterHouse{Id = 2}  -- \"The Knight's Blade\"",
                    parse(EVENT_SpeakInHouse, 2, 0, 0, 0).toString(EVT_SOURCE_MAP));
            assertEquals("0: evt.StatusText{Str = 4}  -- \"Hello\"",
                    parse(EVENT_StatusText, 4, 0, 0, 0).toString(EVT_SOURCE_GLOBAL));
        } finally {
            house.name = oldName;
            pNPCTopics[3].pText = oldText;
        }
    }

    @Test
    void testToString() {
        // The log shows an instruction as its step and the call that a script makes for it, with MMExtension's names.
        assertEquals("3: evt.SetSprite{SpriteId = 20, Visible = true, Name = \"dec05\"}",
                parse(EVENT_SetSprite.value(), 3, 20, 0, 0, 0, 1, 'd', 'e', 'c', '0', '5', 0).toString(EVT_SOURCE_MAP));
        assertEquals("0: evt.Cmp{VarNum = \"QBits\", Value = 240, jump = 7}",
                toLua(EVENT_Compare, 0x10, 0, 240, 0, 0, 0, 7));
        assertEquals("9: evt.Exit{}", parse(EVENT_Exit.value(), 9, 0).toString(EVT_SOURCE_MAP));
        assertEquals("0: evt.SetTexture{Facet = 5, Name = \"\\\"a\\\"\"}",
                toLua(EVENT_SetTexture, 5, 0, 0, 0, '"', 'a', '"', 0));
        assertEquals("0: evt.SetFacetBit{Id = 1, Bit = const.FacetBits.Untouchable, On = false}",
                toLua(EVENT_SetFacesBit, 1, 0, 0, 0, 0, 0, 0, 0x20, 0));
        assertEquals("0: evt.SetFacetBit{Id = 1, Bit = const.FacetBits.Untouchable + const.FacetBits.Invisible, On = true}",
                toLua(EVENT_SetFacesBit, 1, 0, 0, 0, 0, 0x20, 0, 0x20, 1));
        assertEquals("0: evt.SetFacetBit{Id = 1, Bit = const.FacetBits.Untouchable + 0x10080, On = true}",
                toLua(EVENT_SetFacesBit, 1, 0, 0, 0, 0x80, 0, 0x01, 0x20, 1)); // Two flags without a name.
        assertEquals("0: evt.SetChestBit{ChestId = 3, Bit = const.ChestBits.Trapped, On = true}",
                toLua(EVENT_ToggleChestFlag, 3, 0, 0, 0, 1, 0, 0, 0, 1));
        assertEquals("0: evt.ForPlayer{Player = \"All\"}", toLua(EVENT_ForPartyMember, 5));
        assertEquals("0: evt.ForPlayer{Player = 2}", toLua(EVENT_ForPartyMember, 2));
        assertEquals("0: evt.CheckSkill{Skill = 0, Mastery = const.GM, Level = 4, jump = 9}",
                toLua(EVENT_CheckSkill, 0, 3, 4, 0, 0, 0, 9));
        assertEquals("0: evt.CheckSkill{Skill = 0, Mastery = const.Novice, Level = 4, jump = 9}",
                toLua(EVENT_CheckSkill, 0, 0, 4, 0, 0, 0, 9));
        assertEquals("0: evt.RandomGoTo{jumpA = 4, jumpB = 8, jumpC = 0, jumpD = 0, jumpE = 0, jumpF = 0}",
                toLua(EVENT_RandomGoTo, 4, 8, 0, 0, 0, 0));
    }
}
