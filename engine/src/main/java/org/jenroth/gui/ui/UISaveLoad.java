package org.jenroth.gui.ui;

import java.util.ArrayList;
import java.util.List;

import org.jenroth.engine.SaveGameLite;
import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.gui.ScreenType;
import org.jenroth.library.image.Pcx;
import org.jenroth.utility.OeException;
import org.jenroth.utility.string.Ascii;
import org.jenroth.utility.system.DirectoryEntry;
import org.jenroth.utility.system.FileType;

import static org.jenroth.engine.Localization.localization;
import static org.jenroth.engine.LstrId.*;
import static org.jenroth.engine.resources.EngineFileSystem.ufs;
import static org.jenroth.gui.GUIWindow.current_screen_type;
import static org.jenroth.gui.GUIWindow.pGUIWindow_CurrentMenu;
import static org.jenroth.gui.GuiDeps.deps;
import static org.jenroth.library.logger.Logger.MM_DEBUG;
import static org.jenroth.library.logger.Logger.MM_WARNING;

public final class UISaveLoad {
    private UISaveLoad() {
    }

    static final int[] saveload_dlg_xs = {82, 0};
    static final int[] saveload_dlg_ys = {60, 0};
    static final int[] saveload_dlg_zs = {460, 640};
    static final int[] saveload_dlg_ws = {344, 480};

    static GraphicsImage saveload_ui_ls_saved;
    static GraphicsImage saveload_ui_x_d;

    static GraphicsImage scrollstop;

    // Autosave file name. Note that it's not localized, unlike the autosave title displayed in-game.
    private static final String autosaveFileName = "autosave.mm7";

    // Quicksave file name prefix. Full quicksave file names also contain a number, e.g. "quicksave1.mm7".
    private static final String quickSaveFileNamePrefix = "quicksave";

    /**
     * @return                              Slots to show in the load menu - all saves from the saves folder, sorted by
     *                                      display name with file name as a tie-breaker.
     */
    static List<SavegameSlot> loadMenuSlots() {
        List<SavegameSlot> result = new ArrayList<>();

        if (!ufs.exists("saves"))
            return result;

        for (DirectoryEntry entry : ufs.ls("saves")) {
            if (entry.type() != FileType.FILE_REGULAR || !entry.name().endsWith(".mm7"))
                continue;

            SavegameSlot slot = new SavegameSlot();
            slot.fileName = entry.name();

            SaveGameLite save;
            try {
                save = deps.deserializeSaveGameLite(ufs.read("saves/" + entry.name()));
            } catch (RuntimeException e) {
                MM_WARNING("Couldn't load savegame '{}': {}", entry.name(), e.getMessage()); // Don't list unreadable saves.
                continue;
            }
            slot.header = save.header;

            // Show autosave & quicksave titles in the current language - the stored titles are in whatever language
            // was active when the save was made.
            if (Ascii.noCaseEquals(slot.fileName, autosaveFileName)) {
                slot.header.name = localization.str(LSTR_AUTOSAVE);
            } else if (Ascii.noCaseStartsWith(slot.fileName, quickSaveFileNamePrefix)) {
                slot.header.name = localization.str(LSTR_QUICKSAVE);
            }

            if (slot.header.name.isEmpty()) // Foreign saves with blank titles - fall back to the file name.
                slot.header.name = slot.fileName.substring(0, slot.fileName.length() - 4);

            try {
                slot.thumbnail = GraphicsImage.Create(Pcx.decode(save.thumbnail)); // TODO(captainurist): lazy-load.

                if (slot.thumbnail.width() == 0) {
                    slot.thumbnail.close();
                    slot.thumbnail = null;
                }
            } catch (OeException e) {
                MM_DEBUG("Savegame thumbnail exception: {}", e.getMessage()); // swallow it - bad pcx thumbnail is fine
                slot.thumbnail = null;
            }

            result.add(slot);
        }

        result.sort((l, r) -> {
            int compare = Ascii.noCaseCompare(l.header.name, r.header.name);
            return compare != 0 ? compare : l.fileName.compareTo(r.fileName);
        });
        return result;
    }

    /**
     * @return                              Slots to show in the save menu - a new save slot first, then the saves.
     *                                      Autosave & quicksaves are loadable, but shouldn't be manually saved over, so
     *                                      they are not shown.
     */
    static List<SavegameSlot> saveMenuSlots() {
        List<SavegameSlot> result = loadMenuSlots();
        result.removeIf(slot -> Ascii.noCaseEquals(slot.fileName, autosaveFileName)
                || Ascii.noCaseStartsWith(slot.fileName, quickSaveFileNamePrefix));
        result.add(0, new SavegameSlot()); // New save slot goes first.
        return result;
    }

    /**
     * @return                              Currently open save/load menu. Should only be called when one is open.
     */
    public static GUIWindow_SaveLoad saveLoadMenu() {
        assert current_screen_type == ScreenType.SCREEN_SAVEGAME || current_screen_type == ScreenType.SCREEN_LOADGAME;
        return (GUIWindow_SaveLoad) pGUIWindow_CurrentMenu;
    }
}
