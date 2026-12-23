package org.jenroth.engine.objects;

import org.jenroth.utility.IntEnum;

public enum PortraitId implements IntEnum {
    PORTRAIT_INVALID(0),
    PORTRAIT_NORMAL(1),
    PORTRAIT_CURSED(2),
    PORTRAIT_WEAK(3),
    PORTRAIT_SLEEP(4),
    PORTRAIT_FEAR(5),
    PORTRAIT_DRUNK(6),
    PORTRAIT_INSANE(7),
    PORTRAIT_POISONED(8),
    PORTRAIT_DISEASED(9),
    PORTRAIT_PARALYZED(10),
    PORTRAIT_UNCONSCIOUS(11),
    PORTRAIT_PETRIFIED(12),
    PORTRAIT_BLINK(13),
    PORTRAIT_WINK(14), // some faces wink, some shrug with eyebrows
    PORTRAIT_MOUTH_OPEN_RANDOM(15), // used for random expression, slightly opens mouth
    PORTRAIT_PURSE_LIPS_RANDOM(16), // used for random expression
    PORTRAIT_LOOK_UP(17),
    PORTRAIT_LOOK_RIGHT(18),
    PORTRAIT_LOOK_LEFT(19),
    PORTRAIT_LOOK_DOWN(20),
    PORTRAIT_TALK(21), // Talking is implemented by randomly jumping between this & the next three portraits.
    PORTRAIT_MOUTH_OPEN_WIDE(22),
    PORTRAIT_MOUTH_OPEN_A(23),
    PORTRAIT_MOUTH_OPEN_O(24),
    PORTRAIT_NO(25),
    PORTRAIT_26(26),
    PORTRAIT_YES(27),
    PORTRAIT_28(28),
    PORTRAIT_PURSE_LIPS_1(29), // these 3 seems to produce same expression
    PORTRAIT_PURSE_LIPS_2(30),
    PORTRAIT_PURSE_LIPS_3(31),
    PORTRAIT_32(32),
    PORTRAIT_AVOID_DAMAGE(33),
    PORTRAIT_DMGRECVD_MINOR(34),
    PORTRAIT_DMGRECVD_MODERATE(35),
    PORTRAIT_DMGRECVD_MAJOR(36),
    PORTRAIT_SMILE(37), // not drowning
    PORTRAIT_WIDE_SMILE(38),
    PORTRAIT_SAD(39),
    PORTRAIT_CAST_SPELL(40),
    PORTRAIT_41(41),
    PORTRAIT_42(42),
    PORTRAIT_43(43),
    PORTRAIT_44(44),
    PORTRAIT_45(45),

    PORTRAIT_SCARED(46), // like falling
    PORTRAIT_47(47),
    PORTRAIT_48(48),
    PORTRAIT_49(49),
    PORTRAIT_50(50),
    PORTRAIT_51(51),
    PORTRAIT_52(52),
    PORTRAIT_53(53),
    PORTRAIT_54(54),
    PORTRAIT_55(55),
    PORTRAIT_56(56),
    PORTRAIT_57(57),
    PORTRAIT_WAKE_UP(58),

    // ?

    PORTRAIT_DEAD(98),
    PORTRAIT_ERADICATED(99);

    private final int value;

    PortraitId(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static PortraitId of(int value) {
        return IntEnum.of(PortraitId.class, value);
    }
}
