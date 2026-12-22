package org.jenroth.gui.ui;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.jenroth.core.time.CivilTime;
import org.jenroth.gui.GUIWindow;
import org.jenroth.gui.MenuType;
import org.jenroth.gui.WindowType;
import org.jenroth.io.TextInputType;
import org.jenroth.io.WindowInputStatus;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.utility.string.Format;

import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.Localization.localization;
import static org.jenroth.engine.LstrId.*;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.engine.tables.MapTable.pMapTable;
import static org.jenroth.gui.GuiDeps.deps;
import static org.jenroth.gui.UIMessageType.UIMSG_SaveGame;
import static org.jenroth.library.color.ColorTable.colorTable;
import static org.jenroth.media.audio.AudioPlayer.pAudioPlayer;
import static org.jenroth.engine.data.SoundId.SOUND_StartMainChoice02;

public abstract class GUIWindow_SaveLoad extends GUIWindow {
    protected List<SavegameSlot> _slots = new ArrayList<>();
    protected int _selectedSlot = 0;
    protected int _scrollPosition = 0;

    public GUIWindow_SaveLoad(WindowType type, Vec2i position, Sizei dimensions) {
        super(type, position, dimensions);
    }

    @Override
    public void close() {
        deps.EndTextInput(this); // Save slots are renamed in place.
        for (SavegameSlot slot : _slots)
            if (slot.thumbnail != null)
                slot.thumbnail.close();
        super.close();
    }

    /**
     * @return                              Slots shown in this menu, in display order.
     */
    public List<SavegameSlot> slots() {
        return Collections.unmodifiableList(_slots);
    }

    /**
     * @return                              Whether a slot is selected. False only for a load menu with no saves to
     *                                      show.
     */
    public boolean hasSelectedSlot() {
        return _selectedSlot < _slots.size();
    }

    public SavegameSlot selectedSlot() {
        assert hasSelectedSlot();
        return _slots.get(_selectedSlot);
    }

    public void setSelectedSlotName(String name) {
        assert hasSelectedSlot();
        _slots.get(_selectedSlot).header.name = name;
    }

    /**
     * Handles a click on one of the visible slot rows. A single click selects the slot, and a double click on
     * the selected slot acts on it - loading it in the load menu, renaming it in the save menu.
     *
     * @param slotIndex                     Index of the clicked row in the visible part of the list, in [0, 7).
     * @param isDoubleClick                 Whether this click is the second click of a double click.
     */
    public abstract void slotClicked(int slotIndex, boolean isDoubleClick);

    public void scrollUp() {
        _scrollPosition = Math.max(0, _scrollPosition - 1);
    }

    public void scrollDown() {
        if (_scrollPosition + 7 < _slots.size())
            ++_scrollPosition;
    }

    public void scrollWithMouse(Vec2i mousePos) {
        int slotCount = _slots.size();
        if (slotCount < 7)
            return; // Too few saves to scroll yet.
        // 216 is the scroll bar offset from the top of the dialog, 107 is its total height.
        int my = mousePos.y() - frameRect.y() - 216;
        float fmy = (float) my / 107.0f;
        int newPosition = Math.round((slotCount - 7) * fmy);
        _scrollPosition = Math.clamp(newPosition, 0, slotCount - 7);
        pAudioPlayer.playUISound(SOUND_StartMainChoice02);
    }

    /**
     * @param fileName                      File name to look for.
     * @return                              Index of the slot for the given file, or -1 if there's no such slot.
     */
    protected int findSlot(String fileName) {
        for (int i = 0; i < _slots.size(); i++)
            if (_slots.get(i).fileName.equals(fileName))
                return i;
        return -1;
    }

    /** Selects & scrolls to the slot for the given file. No-op if there's no such slot. */
    protected void preselectSlot(String fileName) {
        int pos = findSlot(fileName);
        if (pos < 0)
            return;
        _selectedSlot = pos;
        _scrollPosition = Math.min(_selectedSlot, Math.max(0, _slots.size() - 7));
    }

    protected void drawSaveLoad() {
        if (hasSelectedSlot() && !selectedSlot().fileName.isEmpty()) {
            SavegameSlot slot = selectedSlot();
            Recti titleRect = new Recti(frameRect.x() + 240, (frameRect.y() - assets.pFontSmallnum.GetHeight()) + 157,
                    220, assets.pFontSmallnum.GetHeight());
            if (slot.thumbnail != null)
                render.DrawQuad2D(slot.thumbnail, new Vec2i(frameRect.x() + 276, frameRect.y() + 171));

            // Draw map name
            DrawTitleText(assets.pFontSmallnum, 0, 0, colorTable.White,
                    pMapTable.pInfos.get(pMapTable.GetMapInfo(slot.header.locationName)).name, 3, titleRect);

            // Draw date
            CivilTime time = slot.header.playingTime.toCivilTime();
            titleRect = new Recti(titleRect.x(), frameRect.y() + 261, titleRect.w(), titleRect.h());
            String str = Format.format(
                    "{} {}:{:02} {}\n{} {} {}",
                    localization.dayName(time.dayOfWeek() - 1),
                    time.hourAmPm(),
                    time.minute(),
                    localization.amPm(time.isPm()),
                    time.day(),
                    localization.monthName(time.month() - 1),
                    time.year());
            DrawTitleText(assets.pFontSmallnum, 0, 0, colorTable.White, str, 3, titleRect);
        }

        if (keyboard_input_status == WindowInputStatus.WINDOW_INPUT_CONFIRMED) {
            keyboard_input_status = WindowInputStatus.WINDOW_INPUT_NONE;
            if (deps.GetTextInput().isEmpty()) {
                // Saves need a name, keep the input open.
                deps.StartTextInput(TextInputType.TEXT_INPUT_TEXT, 19, this);
            } else {
                setSelectedSlotName(deps.GetTextInput());
                engine._messageQueue.addMessageCurrentFrame(UIMSG_SaveGame, 0, 0);
            }
        }

        if (GetCurrentMenuID() == MenuType.MENU_LoadingProcInMainMenu) {
            String name = selectedSlot().header.name;
            DrawText(assets.pFontSmallnum,
                    new Vec2i(assets.pFontSmallnum.AlignText_Center(186, localization.str(LSTR_LOADING)) + 25, 220),
                    colorTable.White, localization.str(LSTR_LOADING), frameRect);
            DrawTextInRect(assets.pFontSmallnum,
                    new Vec2i(assets.pFontSmallnum.AlignText_Center(186, name) + 25, 262), colorTable.White, name, 185, 0);
            DrawText(assets.pFontSmallnum,
                    new Vec2i(assets.pFontSmallnum.AlignText_Center(186, localization.str(LSTR_PLEASE_WAIT)) + 25, 304),
                    colorTable.White, localization.str(LSTR_PLEASE_WAIT), frameRect);
        } else {
            int slotCount = _slots.size();
            int stopPos = 0;
            if (slotCount > 7) {
                stopPos = (int) (((float) _scrollPosition / (slotCount - 7)) * 89.0f);
                if (_scrollPosition > slotCount - 7)
                    stopPos = 89;
            }
            render.DrawQuad2D(UISaveLoad.scrollstop, new Vec2i(216 + frameRect.x(), 217 + frameRect.y() + stopPos));

            int slot_Y = 199;
            for (int i = _scrollPosition; i < slotCount; ++i) {
                if (slot_Y >= 346)
                    break;
                boolean isNewSaveSlot = _slots.get(i).fileName.isEmpty();
                if (keyboard_input_status != WindowInputStatus.WINDOW_INPUT_IN_PROGRESS || i != _selectedSlot) {
                    DrawTextInRect(assets.pFontSmallnum, new Vec2i(27, slot_Y),
                            i == _selectedSlot ? colorTable.LaserLemon : colorTable.White,
                            isNewSaveSlot ? localization.str(LSTR_NEW_SAVE) : _slots.get(i).header.name, 185, 0);
                } else {
                    DrawFlashingInputCursor(DrawTextInRect(assets.pFontSmallnum, new Vec2i(27, slot_Y),
                            colorTable.LaserLemon, deps.GetTextInput(), 175, 1) + 27, slot_Y, assets.pFontSmallnum,
                            frameRect);
                }
                slot_Y += 21;
            }
        }
    }
}
