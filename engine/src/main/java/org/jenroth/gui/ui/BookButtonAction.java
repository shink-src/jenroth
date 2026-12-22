package org.jenroth.gui.ui;

public enum BookButtonAction {
    BOOK_ZOOM_IN,
    BOOK_ZOOM_OUT,
    BOOK_SCROLL_UP,
    BOOK_SCROLL_DOWN,
    BOOK_SCROLL_RIGHT,
    BOOK_SCROLL_LEFT,
    BOOK_NOTES_POTION,
    BOOK_NOTES_FOUNTAIN,
    BOOK_NOTES_OBELISK,
    BOOK_NOTES_SEER,
    BOOK_NOTES_MISC,
    BOOK_NOTES_INSTRUCTORS,
    BOOK_NEXT_PAGE,
    BOOK_PREV_PAGE;

    public static final BookButtonAction BOOK_BUTTON_FIRST = BOOK_ZOOM_IN;
    public static final BookButtonAction BOOK_BUTTON_LAST = BOOK_PREV_PAGE;
}
