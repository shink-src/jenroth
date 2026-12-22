package org.jenroth.engine.evt;

import static org.jenroth.engine.evt.EvtEnumFunctions.isSingleCharacter;
import static org.jenroth.engine.evt.EvtInstructionFields.visitEvtFields;
import static org.jenroth.engine.evt.EvtOpcode.EVENT_Invalid;
import static org.jenroth.engine.evt.EvtOpcode.EVENT_RandomGoTo;
import static org.jenroth.engine.evt.EvtTargetCharacter.CHOOSE_PLAYER1;
import static org.jenroth.engine.objects.Mastery.MASTERY_NONE;
import static org.jenroth.engine.objects.Mastery.MASTERY_NOVICE;
import static org.jenroth.engine.tables.HouseTable.houseTable;
import static org.jenroth.engine.tables.NPCStats.pNPCTopics;
import static org.jenroth.library.binary.BinaryExceptions.throwBinarySerializationLeftoverDataError;

import java.util.ArrayDeque;
import java.util.StringJoiner;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.IntUnaryOperator;
import java.util.function.Supplier;

import org.jenroth.engine.data.HouseId;
import org.jenroth.engine.data.SoundId;
import org.jenroth.engine.graphics.DoorAction;
import org.jenroth.engine.graphics.FaceAttribute;
import org.jenroth.engine.objects.ActorAttribute;
import org.jenroth.engine.objects.ActorKillCheckPolicy;
import org.jenroth.engine.objects.ChestFlag;
import org.jenroth.engine.objects.DamageType;
import org.jenroth.engine.objects.ItemId;
import org.jenroth.engine.objects.ItemTreasureLevel;
import org.jenroth.engine.objects.Mastery;
import org.jenroth.engine.objects.MonsterTier;
import org.jenroth.engine.objects.PortraitId;
import org.jenroth.engine.objects.RandomItemType;
import org.jenroth.engine.objects.Skill;
import org.jenroth.engine.objects.SpeechId;
import org.jenroth.engine.objects.SpriteId;
import org.jenroth.engine.spells.SpellId;
import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.serialization.EnumSerializer;
import org.jenroth.utility.Flags;
import org.jenroth.utility.IntEnum;
import org.jenroth.utility.OeException;
import org.jenroth.utility.streams.InputStream;
import org.jenroth.utility.string.Format;

/**
 * One instruction of an evt script.
 * <p>
 * A field whose C++ type is an enum is held as the number that the record stores, as a record can hold a number that
 * no constant has. The accessor of the same name returns the constant.
 */
public class EvtInstruction {
    public EvtOpcode opcode = EVENT_Invalid;
    public int step = 0;
    public int target_step = 0;
    public int who = CHOOSE_PLAYER1.value();
    public String str = "";

    /** The C++ union. Each opcode uses one of the members, see {@link EvtInstructionFields}. */
    public final Data data = new Data();

    public EvtInstruction() {}

    public EvtInstruction(EvtOpcode opcode) {
        this.opcode = opcode;
    }

    public EvtTargetCharacter who() {
        return EvtTargetCharacter.of(who);
    }

    public static final class Data {
        public HouseId house_id = new HouseId(0);
        public int chest_id;
        public int portrait_id;
        public int speech_id;
        public int text_id;
        public int season;
        public int event_id;
        public boolean movie_unknown_field;
        public boolean can_show_npc_dialogue;
        public final RandomGotoDescr random_goto_descr = new RandomGotoDescr();
        public final NpcDescr npc_descr = new NpcDescr();
        public final NpcItemDescr npc_item_descr = new NpcItemDescr();
        public final VariableDescr variable_descr = new VariableDescr();
        public final SoundDescr sound_descr = new SoundDescr();
        public final DamageDescr damage_descr = new DamageDescr();
        public final ActorDescr actor_descr = new ActorDescr();
        public final ActorFlagDescr actor_flag_descr = new ActorFlagDescr();
        public final SpellDescr spell_descr = new SpellDescr();
        public final MonsterDescr monster_descr = new MonsterDescr();
        public final TimerDescr timer_descr = new TimerDescr();
        public final SnowDescr snow_descr = new SnowDescr();
        public final SpriteTextureDescr sprite_texture_descr = new SpriteTextureDescr();
        public final DoorDescr door_descr = new DoorDescr();
        public final LightDescr light_descr = new LightDescr();
        public final NpcTopicDescr npc_topic_descr = new NpcTopicDescr();
        public final MoveMapDescr move_map_descr = new MoveMapDescr();
        public final FacesBitDescr faces_bit_descr = new FacesBitDescr();
        public final SummonItemDescr summon_item_descr = new SummonItemDescr();
        public final NpcMoveDescr npc_move_descr = new NpcMoveDescr();
        public final NpcGroupsDescr npc_groups_descr = new NpcGroupsDescr();
        public final GiveItemDescr give_item_descr = new GiveItemDescr();
        public final ChestFlagDescr chest_flag_descr = new ChestFlagDescr();
        public final CheckSkillDescr check_skill_descr = new CheckSkillDescr();

        public PortraitId portrait_id() {
            return PortraitId.of(portrait_id);
        }

        public SpeechId speech_id() {
            return SpeechId.of(speech_id);
        }

        public Season season() {
            return Season.of(season);
        }
    }

    public static final class RandomGotoDescr {
        public final int[] random_goto = new int[6]; // TODO(yoctozepto): only a byte is read in
        public int random_goto_len;
    }

    public static final class NpcDescr {
        public int npc_id;
        public int greeting;
    }

    public static final class NpcItemDescr {
        public int id;
        public int item;
        public boolean is_give;

        public ItemId item() {
            return ItemId.of(item);
        }
    }

    public static final class VariableDescr {
        public int type;
        public int value;

        public EvtVariable type() {
            return EvtVariable.of(type);
        }
    }

    public static final class SoundDescr {
        public SoundId sound_id = new SoundId(0);
        public int x;
        public int y;
    }

    public static final class DamageDescr {
        public int damage_type;
        public int damage;

        public DamageType damage_type() {
            return DamageType.of(damage_type);
        }
    }

    public static final class ActorDescr {
        public int policy;
        public int param;
        public int num;

        public ActorKillCheckPolicy policy() {
            return ActorKillCheckPolicy.of(policy);
        }
    }

    public static final class ActorFlagDescr {
        public int id;
        public Flags<ActorAttribute> attr = Flags.none();
        public boolean is_set;
    }

    public static final class SpellDescr {
        public int spell_id;
        public int spell_mastery;
        public int spell_level;
        public int fromx;
        public int fromy;
        public int fromz;
        public int tox;
        public int toy;
        public int toz;

        public SpellId spell_id() {
            return SpellId.of(spell_id);
        }

        public Mastery spell_mastery() {
            return Mastery.of(spell_mastery);
        }
    }

    public static final class MonsterDescr {
        public int encounter; // 1-based index into the map's `MapData.encounters`, so 1 to 3.
        public int tier; // `MONSTER_TIER_INVALID` rolls a tier for each monster.
        // 0 is the default. With a set tier, the default is one. With `MONSTER_TIER_INVALID`, it's a roll in the map
        // encounter's count range.
        public int count;
        public int x;
        public int y;
        public int z;
        public int group;
        public int uniqueNameIndex; // Index into `MonsterStats.uniqueNames`, 0 for the monsters' own name.

        public MonsterTier tier() {
            return MonsterTier.of(tier);
        }
    }

    public static final class TimerDescr {
        public boolean is_yearly;
        public boolean is_monthly;
        public boolean is_weekly;
        public int daily_start_hour;
        public int daily_start_minute;
        public int daily_start_second;
        public int alt_halfmin_interval;
    }

    public static final class SnowDescr {
        public boolean is_nop;
        public boolean is_enable;
    }

    public static final class SpriteTextureDescr {
        public int cog;
        public boolean is_visible;
    }

    public static final class DoorDescr {
        public int door_id;
        public int door_action;

        public DoorAction door_action() {
            return DoorAction.of(door_action);
        }
    }

    public static final class LightDescr {
        public int light_id;
        public boolean is_enable;
    }

    public static final class NpcTopicDescr {
        public int npc_id;
        public int index;
        public int event_id;
    }

    public static final class MoveMapDescr {
        public int x;
        public int y;
        public int z;
        public int yaw;
        public int pitch;
        public int zspeed;
        public HouseId house_id = new HouseId(0);
        public int exit_pic_id;
    }

    public static final class FacesBitDescr {
        public int cog;
        public Flags<FaceAttribute> face_bit = Flags.none();
        public boolean is_on;
    }

    public static final class SummonItemDescr {
        public SpriteId sprite = new SpriteId(0);
        public int x;
        public int y;
        public int z;
        public int speed;
        public int count;
        public boolean random_rotate;
    }

    public static final class NpcMoveDescr {
        public int npc_id;
        public HouseId location_id = new HouseId(0);
    }

    public static final class NpcGroupsDescr {
        public int groups_id;
        public int group;
    }

    public static final class GiveItemDescr {
        public int treasure_level;
        public int treasure_type;
        public int item_id;

        public ItemTreasureLevel treasure_level() {
            return ItemTreasureLevel.of(treasure_level);
        }

        public RandomItemType treasure_type() {
            return RandomItemType.of(treasure_type);
        }

        public ItemId item_id() {
            return ItemId.of(item_id);
        }
    }

    public static final class ChestFlagDescr {
        public int chest_id;
        public Flags<ChestFlag> flag = Flags.none();
        public boolean is_set;
    }

    public static final class CheckSkillDescr {
        public int skill_type;
        public int skill_mastery; // MASTERY_NONE matches any mastery.
        public int skill_level;

        public Skill skill_type() {
            return Skill.of(skill_type);
        }

        public Mastery skill_mastery() {
            return Mastery.of(skill_mastery);
        }
    }

    /**
     * @return                          Deep copy of the instruction.
     */
    public EvtInstruction copy() {
        EvtInstruction result = new EvtInstruction(opcode);
        result.step = step;
        result.target_step = target_step;
        result.who = who;
        result.str = str;
        result.data.random_goto_descr.random_goto_len = data.random_goto_descr.random_goto_len;

        ArrayDeque<Integer> values = new ArrayDeque<>();
        visitEvtFields(this, new FieldVisitor() {
            @Override
            public void field(EvtInstructionFields.Wire wire, String name, EvtInstructionFields.Member member,
                    IntSupplier get, IntConsumer set, IntUnaryOperator convert) {
                values.add(get.getAsInt());
            }
        });
        visitEvtFields(result, new FieldVisitor() {
            @Override
            public void field(EvtInstructionFields.Wire wire, String name, EvtInstructionFields.Member member,
                    IntSupplier get, IntConsumer set, IntUnaryOperator convert) {
                set.accept(values.remove());
            }
        });
        return result;
    }

    // TODO(captainurist): drop the `source` parameter.
    /**
     * @param source                    Evt file the instruction comes from, which picks the table its texts come from.
     * @return                          The instruction's step and the call that a script makes for it, for logging.
     */
    public String toString(EvtSource source) {
        // What MMExtension calls a command that it has no name for.
        String name = EvtOpcode.SERIALIZER.trySerialize(opcode)
                .orElseGet(() -> Format.format("Cmd{:02X}", opcode.value()));

        StringJoiner fields = new StringJoiner(", ");
        boolean isKnown = visitEvtFields(this, new FieldVisitor() {
            @Override
            public void field(EvtInstructionFields.Wire wire, String fieldName, EvtInstructionFields.Member member,
                    IntSupplier get, IntConsumer set, IntUnaryOperator convert) {
                fields.add(fieldName + " = " + toLua(member, get.getAsInt()));
            }

            @Override
            public void string(String fieldName, Supplier<String> get, Consumer<String> set) {
                fields.add(fieldName + " = " + luaString(get.get()));
            }
        });
        if (!isKnown)
            return Format.format("{}: UNPROCESSED/{}", step, name);

        String result = Format.format("{}: evt.{}{{{}}}", step, name, fields.toString());
        String text = referencedText(this, source);
        if (!text.isEmpty())
            result += Format.format("  -- {}", luaString(text));
        return result;
    }

    /**
     * @param stream                    An evt record, from its step byte to its end.
     * @return                          The instruction of the record.
     * @throws OeException              If the record is malformed.
     */
    public static EvtInstruction parse(InputStream stream) {
        EvtInstruction ir = new EvtInstruction();
        BinaryReader reader = new BinaryReader(stream);
        ir.step = reader.u8();
        int opcode = reader.u8();
        EvtOpcode type = IntEnum.ofOrNull(EvtOpcode.class, opcode);
        if (type != null)
            ir.opcode = type;

        // TODO(captainurist): verify enum ranges here.
        boolean isKnown = type != null && visitEvtFields(ir, new EvtInstructionFields.Visitor() {
            @Override
            public void field(EvtInstructionFields.Wire wire, String name, EvtInstructionFields.Member member,
                    IntSupplier get, IntConsumer set, IntUnaryOperator convert) {
                long stored = read(wire);
                if (stored > member.max)
                    throw new OeException("Value '{}' is out of range for evt field '{}'", stored, name);
                set.accept(convert.applyAsInt((int) stored));
            }

            @Override
            public void string(String name, Supplier<String> get, Consumer<String> set) {
                set.accept(reader.nullTerminatedString());
            }

            @Override
            public void padding(EvtInstructionFields.Wire wire) {
                read(wire);
            }

            private long read(EvtInstructionFields.Wire wire) {
                return switch (wire) {
                    case u8 -> reader.u8();
                    case u16 -> reader.u16();
                    case u32 -> reader.u32();
                };
            }
        });
        if (!isKnown)
            throw new OeException("Unknown evt type: {}", opcode);

        if (ir.opcode == EVENT_RandomGoTo) {
            RandomGotoDescr jumps = ir.data.random_goto_descr;
            for (int jump : jumps.random_goto)
                if (jump > 0)
                    jumps.random_goto_len++;
            if (jumps.random_goto_len == 0)
                throw new OeException("RandomGoTo event has 0 targets");
        }

        if (stream.position() != stream.size())
            throwBinarySerializationLeftoverDataError(stream.position(), stream.size() - stream.position(),
                    "EvtInstruction");

        return ir;
    }

    /** A visitor that only looks at number fields. */
    private abstract static class FieldVisitor implements EvtInstructionFields.Visitor {
        @Override
        public void string(String name, Supplier<String> get, Consumer<String> set) {}

        @Override
        public void padding(EvtInstructionFields.Wire wire) {}
    }

    /**
     * @param text                      Text to quote.
     * @return                          The text as a Lua string.
     */
    private static String luaString(String text) {
        StringBuilder result = new StringBuilder("\"");
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '"' || c == '\\') {
                result.append('\\').append(c);
            } else if (c == '\n') {
                result.append("\\n");
            } else if (c == '\r') {
                result.append("\\r");
            } else if (c < 0x20) {
                result.append(Format.format("\\{:03}", (int) c));
            } else {
                result.append(c);
            }
        }
        return result.append('"').toString();
    }

    /**
     * @param type                      Enum of the flags.
     * @param serializer                MMExtension's names of the flags.
     * @param table                     Table of constants that MMExtension keeps the flags in.
     * @param bits                      Flags to write.
     * @return                          The flags as a script writes them, e.g. {@code const.FacetBits.Untouchable}.
     *                                  Several flags are a sum, and the flags without a name are one hex number at its
     *                                  end.
     */
    private static <E extends Enum<E> & IntEnum> String luaFlags(Class<E> type, EnumSerializer<E> serializer,
            String table, int bits) {
        StringJoiner result = new StringJoiner(" + ");
        result.setEmptyValue("0");
        for (int bit = Integer.highestOneBit(bits); bit != 0; bit >>>= 1) { // Highest first, like MMExtension.
            E flag = (bits & bit) != 0 ? IntEnum.ofOrNull(type, bit) : null;
            String name = flag != null ? serializer.trySerialize(flag).orElse(null) : null;
            if (name != null) {
                result.add("const." + table + "." + name);
                bits &= ~bit;
            }
        }
        if (bits != 0)
            result.add("0x" + Integer.toHexString(bits).toUpperCase());
        return result.toString();
    }

    /**
     * @param member                    Type of a member of an instruction.
     * @param value                     Value of the member.
     * @return                          The member as a script writes it.
     */
    private static String toLua(EvtInstructionFields.Member member, int value) {
        switch (member) {
            case BOOL:
                return value != 0 ? "true" : "false";
            case VARIABLE: {
                // A script passes a variable by name, as a string: `evt.Cmp("QBits", 240)`. So the name is in quotes.
                EvtVariable variable = IntEnum.ofOrNull(EvtVariable.class, value);
                String name = variable != null ? EvtVariable.SERIALIZER.trySerialize(variable).orElse(null) : null;
                return name != null ? luaString(name) : Integer.toString(value);
            }
            case TARGET_CHARACTER: {
                // A script passes a single player as a number and the others by name, as a string:
                // `evt.ForPlayer(0)`, `evt.ForPlayer("All")`. So only a name is in quotes.
                EvtTargetCharacter who = IntEnum.ofOrNull(EvtTargetCharacter.class, value);
                String name = who != null ? EvtTargetCharacter.SERIALIZER.trySerialize(who).orElse(null) : null;
                if (name == null)
                    return Integer.toString(value);
                return isSingleCharacter(who) ? name : luaString(name);
            }
            case MASTERY: {
                // A script takes a mastery and a flag from MMExtension's constants: `const.Master`,
                // `const.FacetBits.Untouchable`. These name Lua values, so they have no quotes.
                // A skill check takes novice for any mastery.
                Mastery mastery = value == MASTERY_NONE.value()
                        ? MASTERY_NOVICE
                        : IntEnum.ofOrNull(Mastery.class, value);
                String name = mastery != null ? Mastery.SERIALIZER.trySerialize(mastery).orElse(null) : null;
                return name != null ? "const." + name : Integer.toString(value);
            }
            case FACE_BITS:
                return luaFlags(FaceAttribute.class, FaceAttribute.SERIALIZER, "FacetBits", value);
            case MONSTER_BITS:
                return luaFlags(ActorAttribute.class, ActorAttribute.SERIALIZER, "MonsterBits", value);
            case CHEST_BITS:
                return luaFlags(ChestFlag.class, ChestFlag.SERIALIZER, "ChestBits", value);
            default:
                return Integer.toString(value);
        }
    }

    /**
     * @param ir                        Instruction to look at.
     * @param source                    Evt file the instruction comes from, which picks the table its texts come from.
     * @return                          The text or the house that the instruction refers to by number, if it does and
     *                                  there is one.
     */
    private static String referencedText(EvtInstruction ir, EvtSource source) {
        switch (ir.opcode) {
            case EVENT_SpeakInHouse:
                return houseTable.indices().contains(ir.data.house_id) ? houseTable.get(ir.data.house_id).name : "";
            case EVENT_StatusText:
            case EVENT_ShowMessage:
                if (source == EvtSource.EVT_SOURCE_GLOBAL) { // Then it's a topic text, from 1.
                    return ir.data.text_id >= 1 && ir.data.text_id <= pNPCTopics.length
                            ? pNPCTopics[ir.data.text_id - 1].pText
                            : "";
                }
                // Fallthrough.
            case EVENT_MouseOver:
            case EVENT_LocationName:
            case EVENT_InputString:
                return Processor.deps.levelString(ir.data.text_id);
            default:
                return "";
        }
    }
}
