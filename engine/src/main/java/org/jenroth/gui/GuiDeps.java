package org.jenroth.gui;

import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.turnengine.TurnEngine.pTurnEngine;
import static org.jenroth.io.Mouse.mouse;
import static org.jenroth.media.MPlayer.pMediaPlayer;

import java.util.List;

import org.jenroth.application.GameOver;
import org.jenroth.core.time.Duration;
import org.jenroth.engine.Pid;
import org.jenroth.engine.PriceCalculator;
import org.jenroth.engine.SaveGameLite;
import org.jenroth.engine.SaveLoad;
import org.jenroth.engine.data.HouseId;
import org.jenroth.engine.data.HouseType;
import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.engine.graphics.Vis_PIDAndDepth;
import org.jenroth.engine.objects.Item;
import org.jenroth.engine.objects.Mastery;
import org.jenroth.engine.objects.OeCharacter;
import org.jenroth.engine.snapshots.CompositeSnapshots;
import org.jenroth.engine.snapshots.SaveGameLite_MM7;
import org.jenroth.engine.spells.SpellId;
import org.jenroth.engine.spells.SpellInfo;
import org.jenroth.engine.spells.Spells;
import org.jenroth.engine.turnengine.TurnEngineStep;
import org.jenroth.gui.ui.GUIWindow_House;
import org.jenroth.gui.ui.HouseSoundType;
import org.jenroth.gui.ui.UIHouses;
import org.jenroth.gui.ui.books.GUIWindow_LloydsBook;
import org.jenroth.gui.ui.books.GUIWindow_MapBook;
import org.jenroth.gui.ui.books.GUIWindow_TownPortalBook;
import org.jenroth.gui.ui.houses.Shops;
import org.jenroth.io.KeyboardInputHandler;
import org.jenroth.io.Mouse;
import org.jenroth.io.TextInputType;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.library.platform.PlatformKey;
import org.jenroth.utility.memory.Blob;

/** Calls from the GUI into the engine that tests can override. */
public class GuiDeps {
    public static GuiDeps deps = new GuiDeps();

    public Vec2i mousePosition() {
        return mouse.position();
    }

    public void SetCursorImage(String name) {
        mouse.SetCursorImage(name);
    }

    public void StartTextInput(TextInputType type, int maxLength, GUIWindow window) {
        KeyboardInputHandler.keyboardInputHandler.StartTextInput(type, maxLength, window);
    }

    public void EndTextInput() {
        KeyboardInputHandler.keyboardInputHandler.EndTextInput();
    }

    public void EndTextInput(GUIWindow window) {
        KeyboardInputHandler.keyboardInputHandler.EndTextInput(window);
    }

    public String GetTextInput() {
        return KeyboardInputHandler.keyboardInputHandler.GetTextInput();
    }

    public void SetTextInput(String text) {
        KeyboardInputHandler.keyboardInputHandler.SetTextInput(text);
    }

    public SaveGameLite deserializeSaveGameLite(Blob data) {
        SaveGameLite result = new SaveGameLite();
        CompositeSnapshots.reconstruct(SaveGameLite_MM7.deserialize(data), result);
        return result;
    }

    public String getCurrentQuickSave() {
        return SaveLoad.getCurrentQuickSave();
    }

    public void autoSave() {
        SaveLoad.autoSave();
    }

    public void TurnEngine_End(boolean bPlaySound) {
        pTurnEngine.End(bPlaySound);
    }

    public void TurnEngine_ApplyPlayerAction() {
        pTurnEngine.ApplyPlayerAction();
    }

    public Duration spellRecoveryTime(SpellId spell, Mastery mastery) {
        return Spells.pSpellDatas.get(spell).recovery_per_skill.get(mastery);
    }

    public void GameOver_Setup() {
        GameOver.GameOver_Setup();
    }

    public GraphicsImage CreateWinnerCertificate() {
        return GameOver.CreateWinnerCertificate();
    }

    public boolean UI_OnKeyDown(PlatformKey key) {
        return Mouse.UI_OnKeyDown(key);
    }

    public void DrawGUI() {
        engine.DrawGUI();
    }

    public Vis_PIDAndDepth PickMouseForInfo() {
        return engine.PickMouseForInfo();
    }

    public PlatformKey LastPressedKey() {
        return KeyboardInputHandler.keyboardInputHandler.LastPressedKey();
    }

    public TurnEngineStep turnStage() {
        return pTurnEngine.turn_stage;
    }

    public List<Pid> turnQueue() {
        return pTurnEngine.pQueue.stream().map(elem -> elem.uPackedID).toList();
    }

    public String spellName(SpellId spell) {
        return Spells.pSpellStats.pInfos.get(spell).name;
    }

    public boolean isCurrentHouseNpcAResident() {
        return UIHouses.currentHouseNpc != -1 && UIHouses.currentHouseNpc < UIHouses.houseNpcs.size()
                && UIHouses.houseNpcs.get(UIHouses.currentHouseNpc).type == UIHouses.HouseNpcType.HOUSE_NPC;
    }

    public DialogueId currentDialogue(GUIWindow_House window) {
        return window.currentDialogue();
    }

    public void hintBeaconSlot(GUIWindow window, int slot) {
        ((GUIWindow_LloydsBook) window).hintBeaconSlot(slot);
    }

    public void hintTown(GUIWindow window, int town) {
        ((GUIWindow_TownPortalBook) window).hintTown(town);
    }

    public int baseItemBuyingPrice(int value, float priceMultiplier) {
        return PriceCalculator.baseItemBuyingPrice(value, priceMultiplier);
    }

    public int baseItemSellingPrice(int value, float priceMultiplier) {
        return PriceCalculator.baseItemSellingPrice(value, priceMultiplier);
    }

    public int baseItemIdentifyPrice(float priceMultiplier) {
        return PriceCalculator.baseItemIdentifyPrice(priceMultiplier);
    }

    public int baseItemRepairPrice(int value, float priceMultiplier) {
        return PriceCalculator.baseItemRepairPrice(value, priceMultiplier);
    }

    public int itemBuyingPriceForPlayer(OeCharacter player, int value, float priceMultiplier) {
        return PriceCalculator.itemBuyingPriceForPlayer(player, value, priceMultiplier);
    }

    public int itemSellingPriceForPlayer(OeCharacter player, Item item, float priceMultiplier) {
        return PriceCalculator.itemSellingPriceForPlayer(player, item, priceMultiplier);
    }

    public int itemIdentificationPriceForPlayer(OeCharacter player, float priceMultiplier) {
        return PriceCalculator.itemIdentificationPriceForPlayer(player, priceMultiplier);
    }

    public int itemRepairPriceForPlayer(OeCharacter player, int value, float priceMultiplier) {
        return PriceCalculator.itemRepairPriceForPlayer(player, value, priceMultiplier);
    }

    public String spellShortName(SpellId spell) {
        return Spells.pSpellStats.pInfos.get(spell).pShortName;
    }

    public String spellDescription(SpellId spell) {
        return Spells.pSpellStats.pInfos.get(spell).pDescription;
    }

    public String spellSkillDescription(SpellId spell, Mastery mastery) {
        SpellInfo info = Spells.pSpellStats.pInfos.get(spell);
        return switch (mastery) {
            case MASTERY_NONE -> throw new AssertionError("No description for " + mastery);
            case MASTERY_NOVICE -> info.pBasicSkillDesc;
            case MASTERY_EXPERT -> info.pExpertSkillDesc;
            case MASTERY_MASTER -> info.pMasterSkillDesc;
            case MASTERY_GRANDMASTER -> info.pGrandmasterSkillDesc;
        };
    }

    public int spellManaCost(SpellId spell, Mastery mastery) {
        return Spells.pSpellDatas.get(spell).mana_per_skill.get(mastery);
    }

    public HouseType houseBuildingType(GUIWindow_House window) {
        return window.buildingType();
    }

    public HouseId houseId(GUIWindow_House window) {
        return window.houseId();
    }

    public GraphicsImage shopUiItemInStore(int index) {
        return Shops.shop_ui_items_in_store[index];
    }

    public int weaponYPos(int index) {
        return Shops.weaponYPos[index];
    }

    /**
     * @param animationId                   Index into {@code pAnimatedRooms}, whose movie to open.
     */
    public void openAnimatedRoomMovie(int animationId) {
        pMediaPlayer.OpenHouseMovie(UIHouses.pAnimatedRooms[animationId].video_name());
    }

    public void playHouseSound(HouseId house, HouseSoundType type) {
        UIHouses.playHouseSound(house, type);
    }

    public String GetMapBookHintText(int mouse_x, int mouse_y) {
        return GUIWindow_MapBook.GetMapBookHintText(mouse_x, mouse_y);
    }

    public Vec2i mousePickedItemOffset() {
        return mouse.pickedItemOffset;
    }
}
