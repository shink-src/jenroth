package org.jenroth.engine.evt;

import static org.jenroth.engine.evt.EvtInstructionFields.Member.BOOL;
import static org.jenroth.engine.evt.EvtInstructionFields.Member.CHEST_BITS;
import static org.jenroth.engine.evt.EvtInstructionFields.Member.ENUM;
import static org.jenroth.engine.evt.EvtInstructionFields.Member.ENUM16;
import static org.jenroth.engine.evt.EvtInstructionFields.Member.ENUM8;
import static org.jenroth.engine.evt.EvtInstructionFields.Member.FACE_BITS;
import static org.jenroth.engine.evt.EvtInstructionFields.Member.INT;
import static org.jenroth.engine.evt.EvtInstructionFields.Member.MASTERY;
import static org.jenroth.engine.evt.EvtInstructionFields.Member.MONSTER_BITS;
import static org.jenroth.engine.evt.EvtInstructionFields.Member.TARGET_CHARACTER;
import static org.jenroth.engine.evt.EvtInstructionFields.Member.UNSIGNED_ENUM;
import static org.jenroth.engine.evt.EvtInstructionFields.Member.VARIABLE;
import static org.jenroth.engine.evt.EvtInstructionFields.Wire.u16;
import static org.jenroth.engine.evt.EvtInstructionFields.Wire.u32;
import static org.jenroth.engine.evt.EvtInstructionFields.Wire.u8;
import static org.jenroth.engine.objects.ActorKillCheckPolicy.KILL_CHECK_MONSTERID;
import static org.jenroth.engine.objects.Mastery.MASTERY_NONE;

import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.IntUnaryOperator;
import java.util.function.Supplier;

import org.jenroth.engine.data.HouseId;
import org.jenroth.engine.data.SoundId;
import org.jenroth.engine.objects.SpriteId;
import org.jenroth.utility.Flags;

/**
 * The fields of each instruction, in the order that an evt record stores them.
 */
final class EvtInstructionFields {
    /** What a record stores in a number field. */
    enum Wire {
        u8, u16, u32
    }

    /** C++ type of the member that holds a number field. */
    enum Member {
        INT(0xFFFFFFFFL),
        BOOL(0xFFFFFFFFL),
        ENUM8(Byte.MAX_VALUE),
        ENUM16(0xFFFF),
        ENUM(Integer.MAX_VALUE),
        UNSIGNED_ENUM(0xFFFFFFFFL),
        VARIABLE(Integer.MAX_VALUE),
        TARGET_CHARACTER(Integer.MAX_VALUE),
        MASTERY(Integer.MAX_VALUE),
        FACE_BITS(0xFFFFFFFFL),
        MONSTER_BITS(0xFFFFFFFFL),
        CHEST_BITS(0xFFFF);

        /** Largest stored value that fits the member. */
        final long max;

        Member(long max) {
            this.max = max;
        }
    }

    interface Visitor {
        /**
         * @param wire                          What the record stores.
         * @param name                          MMExtension's name of the field.
         * @param member                        Type of the member that holds the field.
         * @param get                           Reads the member.
         * @param set                           Writes the member.
         * @param convert                       Takes what the record stores and returns what goes into the member.
         */
        void field(Wire wire, String name, Member member, IntSupplier get, IntConsumer set, IntUnaryOperator convert);

        /** A field that ends with a zero in the record. */
        void string(String name, Supplier<String> get, Consumer<String> set);

        /** A field that Jenroth doesn't keep. */
        void padding(Wire wire);
    }

    private EvtInstructionFields() {}

    private static void fld(Visitor visitor, Wire wire, String name, Member member, IntSupplier get, IntConsumer set) {
        visitor.field(wire, name, member, get, set, IntUnaryOperator.identity());
    }

    private static void str(Visitor visitor, EvtInstruction ir) {
        visitor.string("Name", () -> ir.str, x -> ir.str = x);
    }

    /**
     * @param ir                            Instruction to walk, with its opcode set.
     * @param visitor                       Visitor to call for each field.
     * @return                              Whether the opcode is known.
     */
    static boolean visitEvtFields(EvtInstruction ir, Visitor visitor) {
        EvtInstruction.Data data = ir.data;

        // TODO(yoctozepto): which are present in global events and which in local?
        switch (ir.opcode) {
            case EVENT_Exit -> visitor.padding(u8); // TODO(yoctozepto): always 0 in MM7 data, check MM6&8
            case EVENT_SpeakInHouse ->
                fld(visitor, u32, "Id", ENUM, () -> data.house_id.value(), x -> data.house_id = new HouseId(x));
            case EVENT_PlaySound -> {
                var descr = data.sound_descr;
                fld(visitor, u32, "Id", ENUM, () -> descr.sound_id.value(), x -> descr.sound_id = new SoundId(x));
                fld(visitor, u32, "X", INT, () -> descr.x, x -> descr.x = x);
                fld(visitor, u32, "Y", INT, () -> descr.y, x -> descr.y = x);
            }
            case EVENT_MouseOver -> fld(visitor, u8, "Str", INT, () -> data.text_id, x -> data.text_id = x);
            case EVENT_LocationName -> // Only in MM6 data.
                fld(visitor, u8, "Str", INT, () -> data.text_id, x -> data.text_id = x);
            case EVENT_MoveToMap -> {
                var descr = data.move_map_descr;
                fld(visitor, u32, "X", INT, () -> descr.x, x -> descr.x = x);
                fld(visitor, u32, "Y", INT, () -> descr.y, x -> descr.y = x);
                fld(visitor, u32, "Z", INT, () -> descr.z, x -> descr.z = x);
                fld(visitor, u32, "Direction", INT, () -> descr.yaw, x -> descr.yaw = x);
                fld(visitor, u32, "LookAngle", INT, () -> descr.pitch, x -> descr.pitch = x);
                fld(visitor, u32, "SpeedZ", INT, () -> descr.zspeed, x -> descr.zspeed = x);
                // TODO(captainurist): Is this correct? Houses can have ids > 255.
                fld(visitor, u8, "HouseId", ENUM, () -> descr.house_id.value(), x -> descr.house_id = new HouseId(x));
                fld(visitor, u8, "Icon", INT, () -> descr.exit_pic_id, x -> descr.exit_pic_id = x);
                str(visitor, ir);
            }
            case EVENT_OpenChest -> fld(visitor, u8, "Id", INT, () -> data.chest_id, x -> data.chest_id = x);
            case EVENT_ShowFace -> { // TODO(yoctozepto): not present in used MM7 data
                fld(visitor, u8, "Player", TARGET_CHARACTER, () -> ir.who, x -> ir.who = x);
                fld(visitor, u8, "Frame", ENUM16, () -> data.portrait_id, x -> data.portrait_id = x);
            }
            case EVENT_ReceiveDamage -> {
                var descr = data.damage_descr;
                fld(visitor, u8, "Player", TARGET_CHARACTER, () -> ir.who, x -> ir.who = x);
                fld(visitor, u8, "DamageType", UNSIGNED_ENUM, () -> descr.damage_type, x -> descr.damage_type = x);
                fld(visitor, u32, "Damage", INT, () -> descr.damage, x -> descr.damage = x);
            }
            case EVENT_SetSnow -> { // TODO(yoctozepto): not present in used MM7 data, likely present in MM6
                var descr = data.snow_descr;
                // TODO(captainurist): the two names disagree, find out which one is right.
                fld(visitor, u8, "EffectId", BOOL, () -> descr.is_nop ? 1 : 0, x -> descr.is_nop = x != 0);
                fld(visitor, u8, "On", BOOL, () -> descr.is_enable ? 1 : 0, x -> descr.is_enable = x != 0);
            }
            case EVENT_SetTexture -> {
                var descr = data.sprite_texture_descr;
                fld(visitor, u32, "Facet", INT, () -> descr.cog, x -> descr.cog = x);
                str(visitor, ir);
            }
            case EVENT_ShowMovie -> {
                visitor.padding(u8); // TODO(yoctozepto): always 1 in MM7 data, check MM6&8
                // TODO(captainurist): rename movie_unknown_field to exit_current_screen.
                fld(visitor, u8, "ExitCurrentScreen", BOOL, () -> data.movie_unknown_field ? 1 : 0,
                    x -> data.movie_unknown_field = x != 0);
                str(visitor, ir);
            }
            case EVENT_SetSprite -> {
                var descr = data.sprite_texture_descr;
                fld(visitor, u32, "SpriteId", INT, () -> descr.cog, x -> descr.cog = x);
                fld(visitor, u8, "Visible", BOOL, () -> descr.is_visible ? 1 : 0, x -> descr.is_visible = x != 0);
                str(visitor, ir);
            }
            case EVENT_Compare, EVENT_OnCanShowDialogItemCmp -> {
                var descr = data.variable_descr;
                fld(visitor, u16, "VarNum", VARIABLE, () -> descr.type, x -> descr.type = x);
                fld(visitor, u32, "Value", INT, () -> descr.value, x -> descr.value = x);
                fld(visitor, u8, "jump", INT, () -> ir.target_step, x -> ir.target_step = x);
            }
            case EVENT_ChangeDoorState -> {
                var descr = data.door_descr;
                fld(visitor, u8, "Id", INT, () -> descr.door_id, x -> descr.door_id = x);
                fld(visitor, u8, "State", ENUM, () -> descr.door_action, x -> descr.door_action = x);
            }
            case EVENT_Add, EVENT_Subtract, EVENT_Set -> {
                var descr = data.variable_descr;
                fld(visitor, u16, "VarNum", VARIABLE, () -> descr.type, x -> descr.type = x);
                fld(visitor, u32, "Value", INT, () -> descr.value, x -> descr.value = x);
            }
            case EVENT_SummonMonsters -> {
                var descr = data.monster_descr;
                fld(visitor, u8, "TypeIndexInMapStats", INT, () -> descr.encounter, x -> descr.encounter = x);
                fld(visitor, u8, "Level", ENUM, () -> descr.tier, x -> descr.tier = x);
                fld(visitor, u8, "Count", INT, () -> descr.count, x -> descr.count = x);
                fld(visitor, u32, "X", INT, () -> descr.x, x -> descr.x = x);
                fld(visitor, u32, "Y", INT, () -> descr.y, x -> descr.y = x);
                fld(visitor, u32, "Z", INT, () -> descr.z, x -> descr.z = x);
                fld(visitor, u32, "NPCGroup", INT, () -> descr.group, x -> descr.group = x);
                // TODO(captainurist): Unchecked, an index outside `MonsterStats.uniqueNames` is read out of bounds.
                fld(visitor, u32, "unk", INT, () -> descr.uniqueNameIndex, x -> descr.uniqueNameIndex = x);
            }
            case EVENT_CastSpell -> {
                var descr = data.spell_descr;
                fld(visitor, u8, "Spell", ENUM, () -> descr.spell_id, x -> descr.spell_id = x);
                visitor.field(u8, "Mastery", MASTERY, () -> descr.spell_mastery, x -> descr.spell_mastery = x,
                    mastery -> mastery + 1); // 0 to 3 are novice to grandmaster.
                fld(visitor, u8, "Skill", INT, () -> descr.spell_level, x -> descr.spell_level = x);
                fld(visitor, u32, "FromX", INT, () -> descr.fromx, x -> descr.fromx = x);
                fld(visitor, u32, "FromY", INT, () -> descr.fromy, x -> descr.fromy = x);
                fld(visitor, u32, "FromZ", INT, () -> descr.fromz, x -> descr.fromz = x);
                fld(visitor, u32, "ToX", INT, () -> descr.tox, x -> descr.tox = x);
                fld(visitor, u32, "ToY", INT, () -> descr.toy, x -> descr.toy = x);
                fld(visitor, u32, "ToZ", INT, () -> descr.toz, x -> descr.toz = x);
            }
            case EVENT_SpeakNPC -> {
                var descr = data.npc_descr;
                fld(visitor, u32, "NPC", INT, () -> descr.npc_id, x -> descr.npc_id = x);
            }
            case EVENT_SetFacesBit -> {
                var descr = data.faces_bit_descr;
                fld(visitor, u32, "Id", INT, () -> descr.cog, x -> descr.cog = x);
                fld(visitor, u32, "Bit", FACE_BITS, () -> descr.face_bit.value(),
                    x -> descr.face_bit = Flags.fromValue(x));
                fld(visitor, u8, "On", BOOL, () -> descr.is_on ? 1 : 0, x -> descr.is_on = x != 0);
            }
            case EVENT_ToggleActorFlag, // TODO(yoctozepto): not present in used MM7 data
                    EVENT_ToggleActorGroupFlag -> {
                var descr = data.actor_flag_descr;
                String name = ir.opcode == EvtOpcode.EVENT_ToggleActorFlag ? "Monster" : "NPCGroup";
                fld(visitor, u32, name, INT, () -> descr.id, x -> descr.id = x);
                fld(visitor, u32, "Bit", MONSTER_BITS, () -> descr.attr.value(), x -> descr.attr = Flags.fromValue(x));
                fld(visitor, u8, "On", BOOL, () -> descr.is_set ? 1 : 0, x -> descr.is_set = x != 0);
            }
            case EVENT_RandomGoTo -> {
                int[] jumps = data.random_goto_descr.random_goto;
                for (int i = 0; i < jumps.length; i++) {
                    int index = i;
                    fld(visitor, u8, "jump" + (char) ('A' + i), INT, () -> jumps[index], x -> jumps[index] = x);
                }
            }
            // TODO(yoctozepto): not present in used MM7 data, likely present in MM8 (e.g., Escaton's riddles)
            case EVENT_InputString -> fld(visitor, u32, "Question", INT, () -> data.text_id, x -> data.text_id = x);
            case EVENT_StatusText, EVENT_ShowMessage ->
                fld(visitor, u32, "Str", INT, () -> data.text_id, x -> data.text_id = x);
            case EVENT_OnTimer, EVENT_OnLongTimer -> {
                var descr = data.timer_descr;
                fld(visitor, u8, "EachYear", BOOL, () -> descr.is_yearly ? 1 : 0, x -> descr.is_yearly = x != 0);
                fld(visitor, u8, "EachMonth", BOOL, () -> descr.is_monthly ? 1 : 0, x -> descr.is_monthly = x != 0);
                fld(visitor, u8, "EachWeek", BOOL, () -> descr.is_weekly ? 1 : 0, x -> descr.is_weekly = x != 0);
                fld(visitor, u8, "Hour", INT, () -> descr.daily_start_hour, x -> descr.daily_start_hour = x);
                fld(visitor, u8, "Minute", INT, () -> descr.daily_start_minute, x -> descr.daily_start_minute = x);
                fld(visitor, u8, "Second", INT, () -> descr.daily_start_second, x -> descr.daily_start_second = x);
                fld(visitor, u16, "IntervalInHalfMinutes", INT, () -> descr.alt_halfmin_interval,
                    x -> descr.alt_halfmin_interval = x);
                visitor.padding(u16); // TODO(yoctozepto): always 0 in MM7 data, check MM6&8
            }
            case EVENT_ToggleIndoorLight -> {
                var descr = data.light_descr;
                fld(visitor, u32, "Id", INT, () -> descr.light_id, x -> descr.light_id = x);
                fld(visitor, u8, "On", BOOL, () -> descr.is_enable ? 1 : 0, x -> descr.is_enable = x != 0);
            }
            case EVENT_PressAnyKey -> visitor.padding(u8); // Only in MM6 data, always 0 there.
            case EVENT_SummonItem -> { // TODO(yoctozepto): not present in used MM7 data
                var descr = data.summon_item_descr;
                fld(visitor, u32, "Type", ENUM16, () -> descr.sprite.value(), x -> descr.sprite = new SpriteId(x));
                fld(visitor, u32, "X", INT, () -> descr.x, x -> descr.x = x);
                fld(visitor, u32, "Y", INT, () -> descr.y, x -> descr.y = x);
                fld(visitor, u32, "Z", INT, () -> descr.z, x -> descr.z = x);
                fld(visitor, u32, "Speed", INT, () -> descr.speed, x -> descr.speed = x);
                fld(visitor, u8, "Count", INT, () -> descr.count, x -> descr.count = x);
                fld(visitor, u8, "RandomAngle", BOOL, () -> descr.random_rotate ? 1 : 0,
                    x -> descr.random_rotate = x != 0);
            }
            case EVENT_ForPartyMember ->
                fld(visitor, u8, "Player", TARGET_CHARACTER, () -> ir.who, x -> ir.who = x);
            case EVENT_Jmp -> fld(visitor, u8, "jump", INT, () -> ir.target_step, x -> ir.target_step = x);
            case EVENT_OnMapReload, EVENT_OnMapLeave, EVENT_EndCanShowDialogItem ->
                visitor.padding(u8); // TODO(yoctozepto): always 0 in MM7 data, check MM6&8
            case EVENT_SetNPCTopic -> {
                var descr = data.npc_topic_descr;
                fld(visitor, u32, "NPC", INT, () -> descr.npc_id, x -> descr.npc_id = x);
                fld(visitor, u8, "Index", INT, () -> descr.index, x -> descr.index = x);
                fld(visitor, u32, "Event", INT, () -> descr.event_id, x -> descr.event_id = x);
            }
            case EVENT_MoveNPC -> {
                var descr = data.npc_move_descr;
                fld(visitor, u32, "NPC", INT, () -> descr.npc_id, x -> descr.npc_id = x);
                fld(visitor, u32, "HouseId", ENUM, () -> descr.location_id.value(),
                    x -> descr.location_id = new HouseId(x));
            }
            case EVENT_GiveItem -> {
                var descr = data.give_item_descr;
                fld(visitor, u8, "Strength", ENUM8, () -> descr.treasure_level, x -> descr.treasure_level = x);
                fld(visitor, u8, "Type", ENUM, () -> descr.treasure_type, x -> descr.treasure_type = x);
                fld(visitor, u32, "Id", ENUM, () -> descr.item_id, x -> descr.item_id = x);
            }
            case EVENT_ChangeEvent ->
                fld(visitor, u32, "NewEvent", INT, () -> data.event_id, x -> data.event_id = x);
            case EVENT_CheckSkill -> {
                var descr = data.check_skill_descr;
                fld(visitor, u8, "Skill", ENUM8, () -> descr.skill_type, x -> descr.skill_type = x);
                visitor.field(u8, "Mastery", MASTERY, () -> descr.skill_mastery, x -> descr.skill_mastery = x,
                    // 0 is any mastery, 1 to 3 are expert to grandmaster.
                    mastery -> mastery == 0 ? MASTERY_NONE.value() : mastery + 1);
                fld(visitor, u32, "Level", INT, () -> descr.skill_level, x -> descr.skill_level = x);
                fld(visitor, u8, "jump", INT, () -> ir.target_step, x -> ir.target_step = x);
            }
            case EVENT_SetCanShowDialogItem ->
                fld(visitor, u8, "Visible", BOOL, () -> data.can_show_npc_dialogue ? 1 : 0,
                    x -> data.can_show_npc_dialogue = x != 0);
            case EVENT_SetNPCGroupNews -> {
                var descr = data.npc_groups_descr;
                fld(visitor, u32, "NPCGroup", INT, () -> descr.groups_id, x -> descr.groups_id = x);
                // TODO(captainurist): rename group to news.
                fld(visitor, u32, "NPCNews", INT, () -> descr.group, x -> descr.group = x);
            }
            case EVENT_NPCSetItem, EVENT_SetActorItem -> {
                var descr = data.npc_item_descr;
                boolean isNpc = ir.opcode == EvtOpcode.EVENT_NPCSetItem;
                fld(visitor, u32, isNpc ? "NPC" : "Monster", INT, () -> descr.id, x -> descr.id = x);
                fld(visitor, u32, "Item", ENUM, () -> descr.item, x -> descr.item = x);
                fld(visitor, u8, isNpc ? "On" : "Has", BOOL, () -> descr.is_give ? 1 : 0,
                    x -> descr.is_give = x != 0);
            }
            case EVENT_SetNPCGreeting -> {
                var descr = data.npc_descr;
                fld(visitor, u32, "NPC", INT, () -> descr.npc_id, x -> descr.npc_id = x);
                fld(visitor, u32, "Greeting", INT, () -> descr.greeting, x -> descr.greeting = x);
            }
            case EVENT_IsActorKilled,
                    EVENT_CanShowTopic_IsActorKilled -> { // TODO(yoctozepto): not present in used MM7 data
                var descr = data.actor_descr;
                fld(visitor, u8, "CheckType", ENUM, () -> descr.policy, x -> descr.policy = x);
                visitor.field(u32, "Id", INT, () -> descr.param, x -> descr.param = x,
                    // Evt scripts count monster ids from 0.
                    id -> descr.policy == KILL_CHECK_MONSTERID.value() ? id + 1 : id);
                fld(visitor, u8, "Count", INT, () -> descr.num, x -> descr.num = x);
                fld(visitor, u8, "jump", INT, () -> ir.target_step, x -> ir.target_step = x);
            }
            case EVENT_CheckSeason -> {
                fld(visitor, u8, "Season", ENUM, () -> data.season, x -> data.season = x);
                fld(visitor, u8, "jump", INT, () -> ir.target_step, x -> ir.target_step = x);
            }
            case EVENT_ToggleChestFlag -> {
                var descr = data.chest_flag_descr;
                fld(visitor, u32, "ChestId", INT, () -> descr.chest_id, x -> descr.chest_id = x);
                fld(visitor, u32, "Bit", CHEST_BITS, () -> descr.flag.value(), x -> descr.flag = Flags.fromValue(x));
                fld(visitor, u8, "On", BOOL, () -> descr.is_set ? 1 : 0, x -> descr.is_set = x != 0);
            }
            case EVENT_CharacterAnimation -> {
                fld(visitor, u8, "Player", TARGET_CHARACTER, () -> ir.who, x -> ir.who = x);
                fld(visitor, u8, "Animation", ENUM, () -> data.speech_id, x -> data.speech_id = x);
            }
            default -> {
                return false; // TODO(yoctozepto): the rest aren't present in used MM7 data, and nobody has decoded them.
            }
        }
        return true;
    }
}
