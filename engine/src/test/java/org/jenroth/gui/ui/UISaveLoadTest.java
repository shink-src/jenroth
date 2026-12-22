package org.jenroth.gui.ui;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jenroth.engine.Localization;
import org.jenroth.engine.SaveGameLite;
import org.jenroth.engine.resources.EngineFileSystem;
import org.jenroth.gui.GuiDeps;
import org.jenroth.library.filesystem.FileSystem;
import org.jenroth.library.filesystem.memory.MemoryFileSystem;
import org.jenroth.utility.OeException;
import org.jenroth.utility.memory.Blob;

import static org.junit.jupiter.api.Assertions.assertEquals;

class UISaveLoadTest {
    // The load menu lists readable saves sorted by title. The save menu puts a new slot first and hides autosave and
    // quicksaves.

    private FileSystem savedUfs;
    private GuiDeps savedDeps;
    private Localization savedLocalization;

    @BeforeEach
    void setUp() {
        savedUfs = EngineFileSystem.ufs;
        savedDeps = GuiDeps.deps;
        savedLocalization = Localization.localization;

        EngineFileSystem.ufs = new MemoryFileSystem("ufs");
        Localization.localization = new Localization();
        GuiDeps.deps = new GuiDeps() {
            @Override
            public SaveGameLite deserializeSaveGameLite(Blob data) { // Save file contents are the save title.
                if (data.str().equals("broken"))
                    throw new OeException("Broken save");

                SaveGameLite result = new SaveGameLite();
                result.header.name = data.str();
                return result;
            }
        };
    }

    @AfterEach
    void tearDown() {
        EngineFileSystem.ufs = savedUfs;
        GuiDeps.deps = savedDeps;
        Localization.localization = savedLocalization;
    }

    private static void writeSave(String fileName, String title) {
        EngineFileSystem.ufs.write("saves/" + fileName, Blob.fromString(title));
    }

    private static List<String> fileNames(List<SavegameSlot> slots) {
        return slots.stream().map(slot -> slot.fileName).toList();
    }

    @Test
    void loadAndSaveMenusListDifferentSlots() {
        writeSave("a.mm7", "zeta");
        writeSave("b.mm7", "Alpha");
        writeSave("c.mm7", ""); // Listed under its file name.
        writeSave("autosave.mm7", "Old title");
        writeSave("quicksave1.mm7", "Old title");
        writeSave("broken.mm7", "broken");
        writeSave("notes.txt", "notes");

        assertEquals(List.of("b.mm7", "autosave.mm7", "c.mm7", "quicksave1.mm7", "a.mm7"),
                fileNames(UISaveLoad.loadMenuSlots()));
        assertEquals(List.of("", "b.mm7", "c.mm7", "a.mm7"), fileNames(UISaveLoad.saveMenuSlots()));
    }
}
