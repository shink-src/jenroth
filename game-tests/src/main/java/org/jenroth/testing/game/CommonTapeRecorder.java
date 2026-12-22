package org.jenroth.testing.game;

import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.graphics.IndoorLocation.pIndoor;
import static org.jenroth.engine.objects.SpriteObject.pSpriteObjects;
import static org.jenroth.gui.GUIWindow.current_screen_type;
import static org.jenroth.gui.GUIWindow.pDialogueWindow;
import static org.jenroth.gui.GUIWindow.window_SpeakInHouse;

import java.util.function.Supplier;

import org.jenroth.core.time.Time;
import org.jenroth.engine.EngineCall;
import org.jenroth.engine.MapId;
import org.jenroth.engine.QuestBit;
import org.jenroth.engine.data.HouseId;
import org.jenroth.engine.data.SoundId;
import org.jenroth.engine.graphics.BLVDoor;
import org.jenroth.engine.graphics.DoorState;
import org.jenroth.engine.objects.FlatHirelings;
import org.jenroth.engine.objects.InventoryEntry;
import org.jenroth.engine.objects.ItemId;
import org.jenroth.engine.objects.ItemType;
import org.jenroth.engine.objects.MonsterSpecialAttack;
import org.jenroth.engine.objects.OeCharacter;
import org.jenroth.engine.objects.SpriteId;
import org.jenroth.engine.objects.SpriteObject;
import org.jenroth.gui.DialogueId;
import org.jenroth.gui.ScreenType;
import org.jenroth.gui.UIMessageType;
import org.jenroth.gui.ui.GUIWindow_Dialogue;
import org.jenroth.library.config.ConfigEntry;

/**
 * Makes tapes of party, map and GUI state.
 */
public final class CommonTapeRecorder {
    private final TestController _controller;

    public CommonTapeRecorder(TestController controller) {
        assert controller != null;
        _controller = controller;
    }

    /**
     * Makes a tape that records the changes of a value computed by the callback. The callback is called on every frame
     * while taping.
     *
     * @param callback                      Callback that computes the values to record. Mutable values must be copied.
     * @return                              Tape of the values.
     */
    public <T> TestTape<T> custom(Supplier<? extends T> callback) {
        return _controller.recordTape(callback);
    }

    public TestTape<Long> totalExperience() {
        return custom(() -> {
            long result = 0;
            for (OeCharacter character : pParty.pCharacters)
                result += character.experience;
            return result;
        });
    }

    public TestTape<Integer> totalHp() {
        return custom(() -> {
            int result = 0;
            for (OeCharacter character : pParty.pCharacters)
                result += character.health;
            return result;
        });
    }

    public TestTape<Integer> totalItemCount() {
        return custom(() -> {
            int result = 0;
            for (OeCharacter character : pParty.pCharacters)
                result += character.inventory.size();
            if (pParty.pPickedItem.itemId != ItemId.ITEM_NULL)
                result++;
            return result;
        });
    }

    public TestTape<Integer> totalItemCount(ItemId itemId) {
        return custom(() -> {
            int result = 0;
            for (OeCharacter character : pParty.pCharacters)
                for (InventoryEntry ignored : character.inventory.entries(itemId))
                    result++;
            if (pParty.pPickedItem.itemId == itemId)
                result++;
            return result;
        });
    }

    public TestTape<Integer> totalItemCount(ItemType itemType) {
        return custom(() -> {
            int result = 0;
            for (OeCharacter character : pParty.pCharacters)
                for (InventoryEntry entry : character.inventory.entries())
                    if (entry.get().type() == itemType)
                        result++;
            if (pParty.pPickedItem.type() == itemType)
                result++;
            return result;
        });
    }

    public TestTape<Integer> totalHirelings() {
        return custom(() -> {
            FlatHirelings hirelings = new FlatHirelings();
            hirelings.Prepare();
            return hirelings.Size();
        });
    }

    public TestTape<Boolean> hasItem(ItemId itemId) {
        return custom(() -> pParty.hasItem(itemId));
    }

    public TestTape<Integer> gold() {
        return custom(() -> pParty.GetGold());
    }

    public TestTape<Integer> food() {
        return custom(() -> pParty.GetFood());
    }

    public TestTape<Integer> reputation() {
        return custom(() -> pParty.GetPartyReputation());
    }

    public TestTape<Integer> deaths() {
        return custom(() -> pParty.uNumDeaths);
    }

    public TestTape<MapId> map() {
        return custom(() -> engine._currentLoadedMapId);
    }

    public TestTape<ScreenType> screen() {
        return custom(() -> current_screen_type);
    }

    public TestTape<String> statusBar() {
        return custom(() -> engine._statusBar.get());
    }

    public TestTape<DialogueId> dialogueType() {
        return custom(() -> {
            if (pDialogueWindow instanceof GUIWindow_Dialogue dialogue) {
                return dialogue.displayedDialogueType();
            } else if (window_SpeakInHouse != null) {
                return window_SpeakInHouse.currentDialogue();
            } else {
                return DialogueId.DIALOGUE_NULL;
            }
        });
    }

    public TestTape<Time> time() {
        return custom(() -> pParty.GetPlayingTime());
    }

    public TestTape<Boolean> turnBasedMode() {
        return custom(() -> pParty.bTurnBasedModeOn);
    }

    public <T> TestTape<T> config(ConfigEntry<T> entry) {
        return custom(entry::value);
    }

    public TestTape<Integer> mapItemCount() {
        return custom(() -> {
            int result = 0;
            for (SpriteObject object : pSpriteObjects)
                if (object.uObjectDescID != 0 && object.containing_item.itemId != ItemId.ITEM_NULL)
                    result++;
            return result;
        });
    }

    public TestTape<Integer> mapItemCount(ItemId itemId) {
        return custom(() -> {
            int result = 0;
            for (SpriteObject object : pSpriteObjects)
                if (object.uObjectDescID != 0 && object.containing_item.itemId == itemId)
                    result++;
            return result;
        });
    }

    public TestTape<HouseId> house() {
        return custom(() -> window_SpeakInHouse != null ? window_SpeakInHouse.houseId() : HouseId.HOUSE_INVALID);
    }

    public TestTape<AccessibleVector<SpriteId>> sprites() {
        return custom(() -> {
            AccessibleVector<SpriteId> result = new AccessibleVector<>();
            for (SpriteObject sprite : pSpriteObjects)
                if (sprite.uObjectDescID != 0)
                    result.add(sprite.spriteId);
            return result;
        });
    }

    public TestTape<Integer> activeCharacterIndex() { // Remember that -1 means none!
        return custom(() -> pParty.hasActiveCharacter() ? pParty.activeCharacterIndex() : -1);
    }

    public TestTape<Boolean> questBit(QuestBit bit) {
        return custom(() -> pParty._questBits.test(bit));
    }

    public TestTape<DoorState> doorState(int doorId) { // Loading screens have no doors, don't tape them.
        return custom(() -> doorStateById(doorId));
    }

    public TestTape<AccessibleVector<DoorState>> doorStates(int... doorIds) {
        return custom(() -> {
            AccessibleVector<DoorState> result = new AccessibleVector<>();
            for (int doorId : doorIds)
                result.add(doorStateById(doorId));
            return result;
        });
    }

    public TestTape<AccessibleVector<SoundId>> sounds() {
        return _controller.recordFunctionTape(EngineCall.CALL_PLAY_SOUND);
    }

    public TestTape<AccessibleVector<String>> movies() {
        return _controller.recordFunctionTape(EngineCall.CALL_PLAY_MOVIE);
    }

    public TestTape<AccessibleVector<String>> hudTextures() {
        return _controller.recordFunctionTape(EngineCall.CALL_DRAW_2D_TEXTURE);
    }

    /**
     * @return                              Tape of the hints of the pop up message boxes.
     */
    public TestTape<AccessibleVector<String>> messageBoxes() {
        return _controller.recordFunctionTape(EngineCall.CALL_DRAW_MESSAGE_BOX);
    }

    /**
     * @return                              Tape of all the text drawn by {@code GUIWindow.DrawText}.
     */
    public TestTape<AccessibleVector<String>> allGUIWindowsText() {
        return _controller.recordFunctionTape(EngineCall.CALL_GUIWINDOW_DRAWTEXT);
    }

    /**
     * @return                              Tape of the special attack attempts on the party.
     */
    public TestTape<AccessibleVector<MonsterSpecialAttack>> specialAttacks() {
        return _controller.recordFunctionTape(EngineCall.CALL_SPECIAL_ATTACK);
    }

    /**
     * @return                              Tape of the UI messages processed by the engine.
     */
    public TestTape<AccessibleVector<UIMessageType>> uiMessages() {
        return _controller.recordFunctionTape(EngineCall.CALL_PROCESS_UIMSG);
    }

    private static DoorState doorStateById(int doorId) {
        for (BLVDoor door : pIndoor.doors)
            if (door.doorId == doorId)
                return door.state;
        throw new AssertionError("No door " + doorId);
    }
}
