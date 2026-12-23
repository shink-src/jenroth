package org.jenroth.gui;

import org.jenroth.library.serialization.EnumSerializer;
import org.jenroth.utility.IntEnum;

public enum WindowType implements IntEnum {
    WINDOW_NULL(0),
    WINDOW_MAIN_MENU(1),
    WINDOW_GAME_MENU(3),
    WINDOW_CHARACTER_RECORD(4),
    WINDOW_OPTIONS(6),
    WINDOW_BOOK(9),
    WINDOW_DIALOGUE(10),
    WINDOW_QUICK_REFERENCE(12),
    WINDOW_REST(16),
    WINDOW_TRAVEL(17),
    WINDOW_SPELL_BOOK(18),
    WINDOW_GREETING_NPC(19),
    WINDOW_CHEST(20),
    WINDOW_SAVE(23),
    WINDOW_LOAD(24),
    WINDOW_HOUSE_INTERIOR(25),
    WINDOW_INDOOR_ENTRY_EXIT(26),
    WINDOW_CAST_SPELL(27),
    WINDOW_SCROLL(30),
    WINDOW_CAST_SPELL_IN_INVENTORY(31),
    WINDOW_GAME_OVER(70),
    WINDOW_PRESSED_BUTTON(90),
    WINDOW_CHARACTERS_PRESSED_BUTTON(91),
    WINDOW_PRESSED_BUTTON_TRANSPARENT(92),
    WINDOW_SAVE_LOAD_BUTTON(94),
    WINDOW_LOAD_GAME_CANCEL_BUTTON(95),
    WINDOW_GENERIC_CANCEL(96),
    WINDOW_EXIT_CHARACTER_WINDOW(97),
    WINDOW_BOOKS_BUTTON_OVERLAY(99),
    WINDOW_CHARACTER_STATS(100),
    WINDOW_CHARACTER_SKILLS(101),
    WINDOW_CHARACTER_AWARDS(102),
    WINDOW_CHARACTER_INVENTORY(103),
    WINDOW_GAME_OPTIONS(104),
    WINDOW_KEY_MAPPING_OPTIONS(105),
    WINDOW_VIDEO_OPTIONS(106),
    WINDOW_LLOYDS_BEACON(177),
    WINDOW_TOWN_PORTAL(195),
    WINDOW_QUEST_BOOK(200),
    WINDOW_AUTONOTES_BOOK(201),
    WINDOW_MAPS_BOOK(202),
    WINDOW_CALENDAR_BOOK(203),
    WINDOW_JOURNAL_BOOK(224),
    WINDOW_WINNER_CERTIFICATE(225), // Vanilla MM7 uses 1.
    WINDOW_PARTY_CREATION(226), // Vanilla MM7 uses 1.
    WINDOW_GAME_UI(227), // Vanilla MM7 uses 1.
    WINDOW_CREDITS(228); // Vanilla MM7 uses 1.

    public static final EnumSerializer<WindowType> SERIALIZER = EnumSerializer.magic(WindowType.class);

    private final int value;

    WindowType(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static WindowType of(int value) {
        return IntEnum.of(WindowType.class, value);
    }
}
