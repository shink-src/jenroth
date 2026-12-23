package org.jenroth.library.serialization;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.jenroth.library.serialization.CaseSensitivity.CASE_INSENSITIVE;
import static org.jenroth.library.serialization.CaseSensitivity.CASE_SENSITIVE;
import static org.jenroth.library.serialization.SerializationTest.TestEnum.ALL_FLAGS;
import static org.jenroth.library.serialization.SerializationTest.TestEnum.FLAGS_00FF;
import static org.jenroth.library.serialization.SerializationTest.TestEnum.FLAGS_0FF0;
import static org.jenroth.library.serialization.SerializationTest.TestEnum.FLAGS_F00F;
import static org.jenroth.library.serialization.SerializationTest.TestEnum.FLAGS_FF00;
import static org.jenroth.library.serialization.SerializationTest.TestEnum.UNSERIALIZABLE;
import static org.jenroth.library.serialization.SerializationTest.TestEnum.VALUE_1;
import static org.jenroth.library.serialization.SerializationTest.TestEnum.VALUE_2;
import static org.jenroth.library.serialization.SerializationTest.TestEnum.VALUE_3;
import static org.jenroth.library.serialization.SerializationTest.TestEnum2.TEST_0;
import static org.jenroth.library.serialization.SerializationTest.TestEnum2.TEST_1;
import static org.jenroth.library.serialization.SerializationTest.TestEnum2.TEST_2;
import static org.jenroth.library.serialization.SerializationTest.TestEnum2.TEST_3;
import static org.jenroth.library.serialization.SerializationTest.TestEnum2.TEST_4;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.jenroth.utility.Flags;
import org.jenroth.utility.IntEnum;

class SerializationTest {
    enum TestEnum implements IntEnum {
        VALUE_1(1),
        VALUE_2(2),
        VALUE_3(3),

        FLAGS_00FF(0x00FF),
        FLAGS_0FF0(0x0FF0),
        FLAGS_FF00(0xFF00),
        FLAGS_F00F(0xF00F),

        ALL_FLAGS(0xFFFF),

        UNSERIALIZABLE(0x11111111);

        private final int value;

        TestEnum(int value) {
            this.value = value;
        }

        @Override
        public int value() {
            return value;
        }

        static final EnumSerializer<TestEnum> SERIALIZER = EnumSerializer.builder(TestEnum.class, CASE_SENSITIVE)
                .add(VALUE_1, "1")
                .add(VALUE_2, "2")
                .add(VALUE_3, "3")
                .add(FLAGS_00FF, "00FF")
                .add(FLAGS_0FF0, "0FF0")
                .add(FLAGS_FF00, "FF00")
                .add(FLAGS_F00F, "F00F")
                .add(ALL_FLAGS, "FFFF")

                .add(FLAGS_00FF, "FIRST")
                .add(FLAGS_0FF0, "SECOND")
                .add(FLAGS_FF00, "THIRD")
                .add(ALL_FLAGS, "ZUGZUG")
                .register();

        static final FlagsSerializer<TestEnum> FLAGS_SERIALIZER = SERIALIZER.flags("TestFlags");
    }

    @Test
    void standard() {
        assertEquals(0, fromString(Integer.class, Serialization.toString(0)));
        assertEquals(Integer.MAX_VALUE, fromString(int.class, Serialization.toString(Integer.MAX_VALUE)));
        assertEquals(Integer.MIN_VALUE, fromString(int.class, Serialization.toString(Integer.MIN_VALUE)));
        assertEquals(0xFFFFFFFFL, CommonSerialization.UNSIGNED_INT.deserialize(
                CommonSerialization.UNSIGNED_INT.serialize(0xFFFFFFFFL)));
        assertEquals(-1L, CommonSerialization.UNSIGNED_LONG_LONG.deserialize(
                CommonSerialization.UNSIGNED_LONG_LONG.serialize(-1L)));

        assertEquals(true, fromString(Boolean.class, Serialization.toString(true)));
        assertEquals(false, fromString(Boolean.class, Serialization.toString(false)));
        assertEquals(false, fromString(Boolean.class, "0"));
        assertEquals(true, fromString(Boolean.class, "1"));

        assertEquals(100, fromString(Integer.class, "0100"));
        assertEquals(Integer.MAX_VALUE,
                fromString(Integer.class, "0".repeat(100) + Serialization.toString(Integer.MAX_VALUE)));

        assertThrows(Exception.class, () -> fromString(Boolean.class, "da"));
        assertThrows(Exception.class, () -> fromString(Boolean.class, ""));
        assertThrows(Exception.class, () -> fromString(Integer.class, ""));
        assertThrows(Exception.class, () -> fromString(Integer.class, " 100"));
        assertThrows(Exception.class, () -> fromString(Integer.class, "100 "));
        assertThrows(Exception.class, () -> fromString(Integer.class, "+100"));
        assertThrows(Exception.class, () -> fromString(Integer.class, "0x200"));
        assertThrows(Exception.class, () -> fromString(Integer.class, "0b100"));
    }

    @Test
    void enumMethod() {
        FlagsSerializer<TestEnum> flags = TestEnum.FLAGS_SERIALIZER;

        assertEquals(VALUE_1, fromString(TestEnum.class, Serialization.toString(VALUE_1)));

        assertEquals("0", flags.serialize(Flags.none()));
        assertEquals(Flags.<TestEnum>none(), flags.deserialize("0"));
        assertEquals(Flags.of(VALUE_3), flags.deserialize(flags.serialize(Flags.of(VALUE_1, VALUE_2))));
        assertEquals(Flags.of(FLAGS_F00F, FLAGS_00FF),
                flags.deserialize(flags.serialize(Flags.of(FLAGS_F00F, FLAGS_00FF))));

        assertEquals("FFFF", Serialization.toString(ALL_FLAGS));
        assertEquals("1|0FF0|FF00", flags.serialize(Flags.of(FLAGS_FF00, FLAGS_0FF0, VALUE_1)));
        assertEquals(Flags.of(FLAGS_FF00, FLAGS_0FF0, VALUE_1), flags.deserialize(" 1 | 0FF0 | FF00 "));
        assertEquals(Flags.of(VALUE_1), flags.deserialize(" 1 | 1 | 1 | 1 | 1"));
        assertEquals(Flags.of(VALUE_1), flags.deserialize(" 1 "));

        assertThrows(Exception.class, () -> Serialization.toString(UNSERIALIZABLE));
        assertThrows(Exception.class, () -> flags.serialize(Flags.of(UNSERIALIZABLE)));
        assertThrows(Exception.class, () -> fromString(TestEnum.class, " 1"));
        assertThrows(Exception.class, () -> fromString(TestEnum.class, "1 "));
        assertThrows(Exception.class, () -> flags.deserialize(" 1 2 "));
    }

    @Test
    void enumMultiString() {
        FlagsSerializer<TestEnum> flags = TestEnum.FLAGS_SERIALIZER;

        assertEquals(FLAGS_00FF, fromString(TestEnum.class, "FIRST"));
        assertEquals("FFFF", flags.serialize(flags.deserialize("FIRST | SECOND | THIRD")));
        assertEquals(Flags.of(ALL_FLAGS), flags.deserialize("ZUGZUG"));
    }

    enum TestEnum2 implements IntEnum {
        TEST_0,
        TEST_1,
        TEST_2,
        TEST_3,
        TEST_4;

        @Override
        public int value() {
            return switch (this) {
                case TEST_0 -> 0;
                case TEST_1 -> 1;
                case TEST_2 -> 2;
                case TEST_3 -> 3;
                case TEST_4 -> 4;
            };
        }
    }

    @Test
    void caseInsensitiveEnumWithNamespace() {
        EnumSerializer<TestEnum2> serializer = EnumSerializer.builder(TestEnum2.class, CASE_INSENSITIVE)
                .add(TEST_0, "TEST_0")
                .add(TEST_1, "TEST_1")
                .add(TEST_2, "TEST_2")
                .add(TEST_3, "TEST_3")
                .add(TEST_4, "TEST_4")
                .build();
        FlagsSerializer<TestEnum2> flags = serializer.flags("TestFlags2");

        assertEquals(Optional.of("TEST_0"), serializer.trySerialize(TEST_0));
        assertEquals(Optional.of(TEST_1), serializer.tryDeserialize("teSt_1"));
        assertEquals(Optional.of("TEST_0"), flags.trySerialize(Flags.none()));
        assertEquals(Optional.of("TEST_1|TEST_4"), flags.trySerialize(Flags.of(TEST_4, TEST_1)));
        assertEquals(Optional.of(Flags.of(TEST_4, TEST_1)), flags.tryDeserialize("test_4 | teST_1"));
    }

    enum BrokenFlag0 implements IntEnum {
        BROKEN_FLAG_123;

        @Override
        public int value() {
            return 123;
        }
    }

    enum BrokenFlag1 implements IntEnum {
        BROKEN_FLAG_1(1),
        BROKEN_FLAG_2(2),
        BROKEN_FLAG_3(3);

        private final int value;

        BrokenFlag1(int value) {
            this.value = value;
        }

        @Override
        public int value() {
            return value;
        }
    }

    enum BrokenFlag2 implements IntEnum {
        BROKEN_FLAG_OOOF;

        @Override
        public int value() {
            return 1;
        }
    }

    enum NonBrokenFlag1 implements IntEnum {
        NON_BROKEN_FLAG_0;

        @Override
        public int value() {
            return 0;
        }
    }

    @Test
    void brokenFlags() {
        assertFalse(EnumSerializer.builder(BrokenFlag0.class, CASE_SENSITIVE)
                .add(BrokenFlag0.BROKEN_FLAG_123, "0")
                .build().isUsableWithFlags());
        assertFalse(EnumSerializer.builder(BrokenFlag1.class, CASE_SENSITIVE)
                .add(BrokenFlag1.BROKEN_FLAG_1, "LOL")
                .add(BrokenFlag1.BROKEN_FLAG_2, "WUT")
                .add(BrokenFlag1.BROKEN_FLAG_3, "LOL|WUT") // Ye, don't do that
                .build().isUsableWithFlags());
        assertFalse(EnumSerializer.builder(BrokenFlag2.class, CASE_SENSITIVE)
                .add(BrokenFlag2.BROKEN_FLAG_OOOF, " S P A C E S ")
                .build().isUsableWithFlags());
        assertTrue(EnumSerializer.builder(NonBrokenFlag1.class, CASE_SENSITIVE)
                .add(NonBrokenFlag1.NON_BROKEN_FLAG_0, "0")
                .build().isUsableWithFlags());
    }

    enum MagicEnum implements IntEnum {
        MAGIC_A(0),
        MAGIC_B(1),
        MAGIC_C(2),
        MAGIC_D(3),
        MAGIC_E(4),
        MAGIC_OUT_OF_RANGE(256);

        private final int value;

        MagicEnum(int value) {
            this.value = value;
        }

        @Override
        public int value() {
            return value;
        }

        static final EnumSerializer<MagicEnum> SERIALIZER = EnumSerializer.magic(MagicEnum.class);
    }

    @Test
    void magicEnum() {
        assertEquals("MAGIC_A", Serialization.toString(MagicEnum.MAGIC_A));
        assertEquals(MagicEnum.MAGIC_B,
                fromString(MagicEnum.class, Serialization.toString(MagicEnum.MAGIC_B)));
        assertEquals(MagicEnum.MAGIC_C, fromString(MagicEnum.class, "MAGIC_C"));

        assertThrows(Exception.class, () -> fromString(MagicEnum.class, "MAGIC_X"));
        assertThrows(Exception.class, () -> fromString(MagicEnum.class, "magic_a"));
        assertThrows(Exception.class, () -> Serialization.toString(MagicEnum.MAGIC_OUT_OF_RANGE));
    }

    private static <T> T fromString(Class<T> type, String string) {
        return Serialization.fromString(type, string);
    }
}
