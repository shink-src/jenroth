package org.jenroth.engine.components.control;

import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.Engine.uGameState;
import static org.jenroth.engine.EngineGlobals.application;
import static org.jenroth.engine.EngineGlobals.engineFlags;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.graphics.Camera3D.pCamera3D;
import static org.jenroth.engine.graphics.IndoorLocation.pIndoor;
import static org.jenroth.engine.graphics.LocationFunctions.uCurrentlyLoadedLevelType;
import static org.jenroth.engine.graphics.OutdoorLocation.pOutdoor;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.engine.objects.Actor.pActors;
import static org.jenroth.engine.objects.LevelDecoration.pLevelDecorations;
import static org.jenroth.engine.objects.MonsterStats.pMonsterStats;
import static org.jenroth.engine.objects.SpriteObject.pSpriteObjects;
import static org.jenroth.engine.tables.DecorationTable.pDecorationTable;
import static org.jenroth.engine.tables.MonsterTable.pMonsterTable;
import static org.jenroth.engine.tables.ObjectTable.pObjectTable;
import static org.jenroth.gui.GUIProgressBar.pGameLoadingUI_ProgressBar;
import static org.jenroth.gui.GUIWindow.current_character_screen_window;
import static org.jenroth.gui.GUIWindow.current_screen_type;
import static org.jenroth.gui.GUIWindow.lWindowList;
import static org.jenroth.gui.GUIWindow.pPrimaryWindow;

import java.util.ArrayList;
import java.util.List;

import org.jenroth.core.time.Duration;
import org.jenroth.engine.EngineFlag;
import org.jenroth.engine.GameState;
import org.jenroth.engine.LevelType;
import org.jenroth.engine.MapDestination;
import org.jenroth.engine.MapId;
import org.jenroth.engine.PartyPlacement;
import org.jenroth.engine.Pid;
import org.jenroth.engine.SaveLoad;
import org.jenroth.engine.evt.Processor;
import org.jenroth.engine.graphics.BLVFace;
import org.jenroth.engine.graphics.Vis;
import org.jenroth.engine.objects.AIState;
import org.jenroth.engine.objects.Actor;
import org.jenroth.engine.objects.ActorAttribute;
import org.jenroth.engine.objects.LevelDecoration;
import org.jenroth.engine.objects.MonsterEnumFunctions;
import org.jenroth.engine.objects.MonsterHostility;
import org.jenroth.engine.objects.MonsterId;
import org.jenroth.engine.objects.MonsterInfo;
import org.jenroth.engine.objects.MonsterType;
import org.jenroth.engine.objects.OeCharacter;
import org.jenroth.engine.objects.SpriteObject;
import org.jenroth.engine.resources.EngineFileSystem;
import org.jenroth.engine.spells.MagicSchool;
import org.jenroth.engine.spells.SpellEnumFunctions;
import org.jenroth.engine.spells.SpellId;
import org.jenroth.engine.spells.Spells;
import org.jenroth.gui.GUIButton;
import org.jenroth.gui.GUIWindow;
import org.jenroth.gui.MenuType;
import org.jenroth.gui.ScreenType;
import org.jenroth.gui.WindowType;
import org.jenroth.io.Mouse;
import org.jenroth.library.filesystem.FileSystem;
import org.jenroth.library.filesystem.memory.MemoryFileSystem;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.library.geometry.Vec3f;
import org.jenroth.library.platform.PlatformEnumFunctions;
import org.jenroth.library.platform.PlatformEvent;
import org.jenroth.library.platform.PlatformEventType;
import org.jenroth.library.platform.PlatformKey;
import org.jenroth.library.platform.PlatformKeyEvent;
import org.jenroth.library.platform.PlatformModifier;
import org.jenroth.library.platform.PlatformMouseButton;
import org.jenroth.library.platform.PlatformMouseEvent;
import org.jenroth.library.platform.PlatformResizeEvent;
import org.jenroth.utility.Flags;
import org.jenroth.utility.OeException;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.string.Format;

/**
 * This is the interface to be used from a control routine to control the game thread.
 *
 * <p>Most errors are reported as exceptions because the main way to use this class is from unit tests.
 */
public class EngineController {
    private static class ThrowingTicker {
        private final EngineController _controller;
        private final String _exceptionMessage;
        private final int _maxTicks = 128;
        private int _ticks = 0;

        ThrowingTicker(EngineController controller, String exceptionMessage) {
            _controller = controller;
            _exceptionMessage = exceptionMessage;
        }

        void tick() {
            tick(1);
        }

        void tick(int count) {
            for (int i = 0; i < count; i++) {
                if (++_ticks >= _maxTicks)
                    throw new OeException(_exceptionMessage);
                _controller.tick();
            }
        }
    }

    private final EngineControlStateHandle _state;

    public EngineController(EngineControlStateHandle state) {
        _state = state;
    }

    public void tick() {
        tick(1);
    }

    /**
     * Passes execution to the game thread for the provided number of frames. This function provides a coroutine-like
     * interface for control routines, as calling it basically suspends the control routine until the next frame.
     *
     * @param count                         Number of frames to suspend the control routine for.
     */
    public void tick(int count) {
        for (int i = 0; i < count; i++) {
            _state.yieldExecution();

            // We should check `terminating` after a call to `yieldExecution` because it cannot be set before the call -
            // the only place it's set is the main thread, and main thread wasn't running before the call.
            if (_state.get().terminating)
                throw new EngineControlState.TerminationException();
        }
    }

    public void postEvent(PlatformEvent event) {
        _state.get().postedEvents.add(event);
    }

    public void pressKey(PlatformKey key) {
        postKeyEvent(PlatformEventType.EVENT_KEY_PRESS, key, false);
    }

    public void pressAutoRepeatedKey(PlatformKey key) {
        postKeyEvent(PlatformEventType.EVENT_KEY_PRESS, key, true);
    }

    public void releaseKey(PlatformKey key) {
        postKeyEvent(PlatformEventType.EVENT_KEY_RELEASE, key, false);
    }

    public void pressButton(PlatformMouseButton button, int x, int y) {
        pressButton(button, x, y, false);
    }

    public void pressButton(PlatformMouseButton button, int x, int y, boolean isDoubleClick) {
        pressOrReleaseButton(PlatformEventType.EVENT_MOUSE_BUTTON_PRESS, button, x, y, isDoubleClick);
    }

    public void pressButton(PlatformMouseButton button, Vec2i point) {
        pressButton(button, point.x(), point.y(), false);
    }

    public void pressButton(PlatformMouseButton button, Vec2i point, boolean isDoubleClick) {
        pressButton(button, point.x(), point.y(), isDoubleClick);
    }

    public void pressButton(PlatformMouseButton button) {
        pressButton(button, Mouse.mouse.position(), false);
    }

    public void pressButton(PlatformMouseButton button, boolean isDoubleClick) {
        pressButton(button, Mouse.mouse.position(), isDoubleClick);
    }

    public void releaseButton(PlatformMouseButton button, int x, int y) {
        pressOrReleaseButton(PlatformEventType.EVENT_MOUSE_BUTTON_RELEASE, button, x, y, false);
    }

    public void releaseButton(PlatformMouseButton button, Vec2i point) {
        releaseButton(button, point.x(), point.y());
    }

    public void releaseButton(PlatformMouseButton button) {
        releaseButton(button, Mouse.mouse.position());
    }

    public void moveMouse(int x, int y) {
        PlatformMouseEvent event = new PlatformMouseEvent();
        event.type = PlatformEventType.EVENT_MOUSE_MOVE;
        event.window = application.window();
        event.button = PlatformMouseButton.BUTTON_NONE;
        event.buttons = Flags.of(PlatformMouseButton.BUTTON_NONE);
        event.pos = render.MapToPresent(new Vec2i(x, y));
        event.isDoubleClick = false;
        postEvent(event);
    }

    public void moveMouse(Vec2i point) {
        moveMouse(point.x(), point.y());
    }

    public void pressAndReleaseKey(PlatformKey key) {
        pressKey(key);
        releaseKey(key);
    }

    // TODO(captainurist): the two overloads that take a position should take mods too.
    public void pressAndReleaseButton(PlatformMouseButton button, int x, int y) {
        pressButton(button, x, y);
        releaseButton(button, x, y);
    }

    public void pressAndReleaseButton(PlatformMouseButton button, Vec2i point) {
        pressAndReleaseButton(button, point.x(), point.y());
    }

    public void pressAndReleaseButton(PlatformMouseButton button) {
        pressAndReleaseButton(button, Flags.<PlatformModifier>none());
    }

    public void pressAndReleaseButton(PlatformMouseButton button, Flags<PlatformModifier> mods) {
        PlatformModifier[] modifiers = {PlatformModifier.MOD_SHIFT, PlatformModifier.MOD_CTRL, PlatformModifier.MOD_ALT};
        PlatformKey[] keys = {PlatformKey.KEY_SHIFT, PlatformKey.KEY_CONTROL, PlatformKey.KEY_ALT};
        assert mods.without(Flags.of(modifiers)).isEmpty();

        for (int i = 0; i < modifiers.length; i++)
            if (mods.has(modifiers[i]))
                pressKey(keys[i]);
        pressAndReleaseButton(button, Mouse.mouse.position());
        for (int i = 0; i < modifiers.length; i++)
            if (mods.has(modifiers[i]))
                releaseKey(keys[i]);
    }

    public void pressGuiButton(String buttonId) {
        pressGuiButton(buttonId, PlatformMouseButton.BUTTON_LEFT);
    }

    /**
     * Presses a GUI button identified by the provided id by sending a mouse press and release event.
     *
     * @param buttonId                      Button id.
     * @param button                        Mouse button to press with.
     * @throws OeException                  If the button with the provided id doesn't exist.
     */
    public void pressGuiButton(String buttonId, PlatformMouseButton button) {
        pressAndReleaseButton(button, existingButton(buttonId).rect.center());
    }

    /**
     * Clicks a GUI button twice, the second click carrying the double click flag the platform would set.
     *
     * @param buttonId                      Id of the button to click.
     * @throws OeException                  If the button with the provided id doesn't exist.
     */
    public void doubleClickGuiButton(String buttonId) {
        GUIButton button = existingButton(buttonId);
        Vec2i center = button.rect.center();
        pressAndReleaseButton(PlatformMouseButton.BUTTON_LEFT, center);
        tick(1);
        pressButton(PlatformMouseButton.BUTTON_LEFT, center, true);
        releaseButton(PlatformMouseButton.BUTTON_LEFT, center);
    }

    /**
     * Moves the mouse over a GUI button identified by the provided id.
     *
     * @param buttonId                      Button id.
     * @throws OeException                  If the button with the provided id doesn't exist.
     */
    public void hoverGuiButton(String buttonId) {
        moveMouse(existingButton(buttonId).rect.center());
    }

    /** Closes all menus and goes to the game screen. Will fail if main menu is currently open. */
    public void goToGame() {
        goToGameOrMainMenu();
        if (GUIWindow.GetCurrentMenuID() == MenuType.MENU_MAIN)
            throw new OeException("Can't go to game from the main menu");
    }

    public void goToInventory(int characterIndex) {
        activateCharacter(characterIndex);
        pressAndReleaseKey(PlatformKey.KEY_I);
        tick(2); // Need two ticks for inventory to be shown.

        if (current_screen_type != ScreenType.SCREEN_CHARACTERS
                || current_character_screen_window != WindowType.WINDOW_CHARACTER_INVENTORY)
            throw new OeException("Couldn't to go to inventory");
    }

    /** Opens main menu no matter the current game state. */
    public void goToMainMenu() {
        goToGameOrMainMenu();
        if (GUIWindow.GetCurrentMenuID() == MenuType.MENU_MAIN)
            return;
        assert GUIWindow.GetCurrentMenuID() == MenuType.MENU_NONE;

        ThrowingTicker ticker = new ThrowingTicker(this, "Couldn't return to main menu");

        // Go to in-game menu.
        while (current_screen_type != ScreenType.SCREEN_MENU) {
            pressAndReleaseKey(PlatformKey.KEY_ESCAPE);
            ticker.tick();
        }

        // Leave to main menu from there.
        pressGuiButton("GameMenu_Quit");
        tick(1);
        pressGuiButton("GameMenu_Quit");
        while (GUIWindow.GetCurrentMenuID() != MenuType.MENU_MAIN)
            ticker.tick();
    }

    /** Exits the game through the main menu no matter the current game state. */
    public void exitGame() {
        goToMainMenu();
        pressGuiButton("MainMenu_ExitGame");
    }

    /** Start new game no matter the current game state. */
    public void startNewGame() {
        goToMainMenu();
        pressGuiButton("MainMenu_NewGame");
        tick(2);
        pressGuiButton("PartyCreation_OK");
        skipLoadingScreen();
        tick(2);
    }

    /**
     * Waits for the loading screen to complete.
     *
     * @throws OeException                  If there is no loading screen.
     */
    public void skipLoadingScreen() {
        ThrowingTicker ticker1 = new ThrowingTicker(this, "Can't skip a non-existent loading screen");
        while (!pGameLoadingUI_ProgressBar.IsActive())
            ticker1.tick();

        ThrowingTicker ticker2 = new ThrowingTicker(this, "Couldn't skip a loading screen");
        while (pGameLoadingUI_ProgressBar.IsActive())
            ticker2.tick();
        while (engineFlags.has(EngineFlag.ENGINE_SKIP_NEXT_USER_INPUT))
            ticker2.tick();
    }

    /**
     * Saves the game.
     *
     * @return                              Saved game data.
     */
    public Blob saveGame() {
        // AutoSave makes a screenshot and needs the OpenGL context that's bound in the game thread, so we cannot call
        // it from the control thread.
        Blob[] result = new Blob[1];
        runGameRoutine(() -> result[0] = SaveLoad.createSaveData(false, "").data());
        return result[0];
    }

    /**
     * Loads the game by opening up the load game menu and actually clicking all the buttons.
     *
     * @param savedGame                     Saved game data.
     */
    public void loadGame(Blob savedGame) {
        MemoryFileSystem ramFs = new MemoryFileSystem("ramfs");
        ramFs.write("saves/!!!save.mm7", savedGame);

        FileSystem oldUfs = EngineFileSystem.ufs;
        EngineFileSystem.ufs = ramFs;
        try {
            goToMainMenu();
            pressGuiButton("MainMenu_LoadGame");
            tick(4);
            pressGuiButton("LoadMenu_Slot0");
            tick(2);
            pressGuiButton("LoadMenu_Load");
            skipLoadingScreen();
        } finally {
            EngineFileSystem.ufs = oldUfs;
        }
    }

    /**
     * Runs the provided routine in the game thread and returns once it's finished. This is mainly for running OpenGL
     * code, as the corresponding context is bound in the main thread.
     *
     * @param routine                       Routine to run.
     */
    public void runGameRoutine(Runnable routine) {
        _state.get().gameRoutine = routine;
        _state.yieldExecution();
        assert _state.get().gameRoutine == null; // Must have finished.
        if (_state.get().terminating)
            throw new EngineControlState.TerminationException();
    }

    public void resizeWindow(int w, int h) {
        runGameRoutine(() -> application.window().resize(new Sizei(w, h)));

        // Spontaneous events are ignored, gotta post one.
        PlatformResizeEvent event = new PlatformResizeEvent();
        event.type = PlatformEventType.EVENT_WINDOW_RESIZE;
        event.window = application.window();
        event.size = new Sizei(w, h);
        postEvent(event);
    }

    /** Opens up the rest menu, presses the "rest and heal for 8 hours" button, and waits out the rest period. */
    public void restAndHeal() {
        ThrowingTicker ticker = new ThrowingTicker(this, "Couldn't finish rest & heal");

        goToGame();
        pressGuiButton("Game_Rest");
        tick();
        pressGuiButton("Rest_RestAndHeal");
        while (current_screen_type != ScreenType.SCREEN_GAME)
            ticker.tick();
        tick(); // This is when the characters actually wake up.
    }

    /**
     * Spawns a monster and ticks one frame, so the monster has been drawn and has run its AI once by the time this
     * returns.
     *
     * @param position                      Position to spawn a monster at.
     * @param id                            Id of the monster to spawn.
     * @param flags                         Post-spawn tweaks to apply.
     * @return                              Spawned monster, so you can tweak it after spawning.
     */
    public Actor spawnMonster(Vec3f position, MonsterId id, SpawnFlag... flags) {
        Actor actor = Actor.AllocateActor();
        if (actor == null)
            throw new OeException(Format.format("Failed to spawn monster {}", id.ordinal()));

        MonsterInfo info = pMonsterStats.infos.get(id);
        actor.attributes = actor.attributes.with(ActorAttribute.ACTOR_AGGRESSOR); // Unconditionally hostile.
        actor.hp = (short) info.hp;
        actor.monsterInfo = info.copy();
        actor.monsterId = id;
        actor.radius = pMonsterTable.monsters.get(id).monsterRadius;
        actor.height = pMonsterTable.monsters.get(id).monsterHeight;
        actor.moveSpeed = pMonsterTable.monsters.get(id).movementSpeed;
        actor.initialPosition = position;
        actor.pos = position;
        actor.sectorId = uCurrentlyLoadedLevelType == LevelType.LEVEL_INDOOR ? pIndoor.GetSector(position) : 0;
        actor.PrepareSprites(0);
        actor.monsterInfo.hostilityType = MonsterHostility.HOSTILITY_LONG;
        actor.hostilityGroup = MonsterEnumFunctions.monsterTypeForMonsterId(actor.monsterInfo.id);
        actor.group = 0;
        actor.currentActionTime = new Duration();
        actor.aiState = AIState.Standing;
        actor.currentActionLength = new Duration();
        actor.UpdateAnimation();

        Flags<SpawnFlag> spawnFlags = Flags.of(flags);
        if (spawnFlags.has(SpawnFlag.SPAWN_STATIONARY))
            actor.moveSpeed = 1;
        if (spawnFlags.has(SpawnFlag.SPAWN_FRIENDLY)) {
            actor.attributes = actor.attributes.without(ActorAttribute.ACTOR_AGGRESSOR);
            actor.monsterInfo.hostilityType = MonsterHostility.HOSTILITY_FRIENDLY;
            actor.hostilityGroup = MonsterType.MONSTER_TYPE_INVALID; // The party's faction, like summons get.
        }
        if (spawnFlags.has(SpawnFlag.SPAWN_NO_RESISTANCES)) {
            actor.monsterInfo.resFire = 0;
            actor.monsterInfo.resAir = 0;
            actor.monsterInfo.resWater = 0;
            actor.monsterInfo.resEarth = 0;
            actor.monsterInfo.resMind = 0;
            actor.monsterInfo.resSpirit = 0;
            actor.monsterInfo.resBody = 0;
            actor.monsterInfo.resLight = 0;
            actor.monsterInfo.resDark = 0;
            actor.monsterInfo.resPhysical = 0;
        }
        if (spawnFlags.has(SpawnFlag.SPAWN_LEVEL_1))
            actor.monsterInfo.level = 1;

        tick(1); // Wands and quick spells can't target a monster until a frame has drawn it.
        return actor;
    }

    public void teleportTo(MapId map, Vec3f position, int viewYaw) {
        teleportTo(map, position, viewYaw, 0);
    }

    /**
     * Teleports the party, loading {@code map} first if it's not the current one.
     *
     * @param map                           Map to teleport to.
     * @param position                      Party position on that map.
     * @param viewYaw                       View yaw, in degrees.
     * @param viewPitch                     View pitch, in degrees. Negative values look down.
     */
    public void teleportTo(MapId map, Vec3f position, int viewYaw, int viewPitch) {
        if (engine._currentLoadedMapId != map) {
            engine._pendingTransition = new MapDestination(map,
                    new PartyPlacement(position, viewYaw * 512 / 90, viewPitch * 512 / 90, 0));
            engineFlags = engineFlags.with(EngineFlag.ENGINE_SKIP_NEXT_WORLD_UPDATE);
            uGameState = GameState.GAME_STATE_CHANGE_LOCATION;
            Processor.onMapLeave();
            tick();
            skipLoadingScreen();
        } else {
            pParty.pos = position;
            pParty.uFallStartZ = (int) position.z();
            pParty._viewPitch = viewPitch * 512 / 90;
            pParty._viewYaw = viewYaw * 512 / 90;
            tick();
        }
    }

    public void castSpell(int characterIndex, SpellId spell) {
        activateCharacter(characterIndex);

        MagicSchool school = SpellEnumFunctions.magicSchoolForSpell(spell);
        int index = SpellEnumFunctions.spellIndexInMagicSchool(spell);

        pressGuiButton("Game_CastSpell");
        tick(1);
        pressGuiButton(Format.format("SpellBook_School{}", school.value()));
        tick(1);
        pressGuiButton(Format.format("SpellBook_Spell{}", index));
        tick(1);
        pressGuiButton(Format.format("SpellBook_Spell{}", index)); // Confirm.
        tick(1);
    }

    /**
     * Casts a spell through the quick spell key. Bolt spells go at the actor under the cursor or the closest one, and
     * single-actor spells such as Berserk open the targeting interface like {@code castSpell} does.
     *
     * @param characterIndex                0-based index of the casting character.
     * @param spell                         Spell to cast.
     */
    public void castQuickSpell(int characterIndex, SpellId spell) {
        activateCharacter(characterIndex);
        OeCharacter character = pParty.activeCharacter();
        SpellId oldQuickSpell = character.uQuickSpell;
        character.uQuickSpell = spell;
        pressAndReleaseKey(PlatformKey.KEY_S);
        // UIMSG_CastQuickSpell is processed in the next frame, and we need to wait for it to be processed before we
        // can roll back the quick spell. Thus two ticks.
        tick(2);
        character.uQuickSpell = oldQuickSpell;
    }

    /**
     * Casts a spell by shift-clicking the provided actor with the spell set as the quick spell. The cast goes at that
     * actor without a targeting interface.
     *
     * @param characterIndex                0-based index of the casting character.
     * @param spell                         Spell to cast, must be one that shift-click casts.
     * @param actorId                       Id of the actor to cast at.
     * @throws OeException                  If the spell can't be cast by shift-click, or if pointing at the actor is
     *                                      not possible, e.g. it's not on the screen.
     */
    public void castQuickSpellAtActor(int characterIndex, SpellId spell, int actorId) {
        if (!Spells.IsSpellQuickCastableOnShiftClick(spell))
            throw new OeException(Format.format("Spell #{} can't be cast by shift-click", spell.value()));

        activateCharacter(characterIndex);
        OeCharacter character = pParty.activeCharacter();
        SpellId oldQuickSpell = character.uQuickSpell;
        character.uQuickSpell = spell;
        pointMouseAtActor(actorId);
        pressAndReleaseButton(PlatformMouseButton.BUTTON_LEFT, Flags.of(PlatformModifier.MOD_SHIFT));
        tick(2); // The click is a queued event, so the quick spell must stay set until the tick that processes it.
        character.uQuickSpell = oldQuickSpell;
    }

    /**
     * Finds a screen position at which the mouse points at the provided actor and moves the mouse there.
     *
     * @param actorId                       Id of the actor to point at.
     * @throws OeException                  If pointing at the actor is not possible, e.g. it's not on the screen.
     */
    public void pointMouseAtActor(int actorId) {
        pointMouseAt(Pid.actor(actorId));
    }

    /**
     * Finds a screen position at which the mouse points at the provided decoration and moves the mouse there.
     *
     * @param decorationId                  Id of the decoration to point at.
     * @throws OeException                  If pointing at the decoration is not possible.
     */
    public void pointMouseAtDecoration(int decorationId) {
        pointMouseAt(Pid.decoration(decorationId));
    }

    /**
     * Finds a screen position at which the mouse points at the provided sprite object and moves the mouse there.
     *
     * @param spriteId                      Index of the sprite object in {@code pSpriteObjects} to point at.
     * @throws OeException                  If pointing at the sprite object is not possible.
     */
    public void pointMouseAtSprite(int spriteId) {
        pointMouseAt(Pid.sprite(spriteId));
    }

    /**
     * Finds a screen position at which the mouse points at the provided face of the current level and moves the mouse
     * there.
     *
     * @param faceId                        Id of the face to point at.
     * @throws OeException                  If pointing at the face is not possible, e.g. it's not on the screen.
     */
    public void pointMouseAtFace(int faceId) {
        pointMouseAt(Pid.face(faceId));
    }

    private void activateCharacter(int characterIndex) {
        assert characterIndex >= 0 && characterIndex < pParty.pCharacters.length;

        goToGame();
        if (GUIWindow.GetCurrentMenuID() != MenuType.MENU_NONE)
            throw new OeException("Can't activate a character from the main menu");

        if (!pParty.hasActiveCharacter() || pParty.activeCharacterIndex() != characterIndex) {
            pressAndReleaseKey(PlatformEnumFunctions.platformKeyForDigit(characterIndex + 1));
            tick(1);
            if (!pParty.hasActiveCharacter() || pParty.activeCharacterIndex() != characterIndex)
                throw new OeException(Format.format("Couldn't activate character #{}", characterIndex));
        }
    }

    private void goToGameOrMainMenu() {
        ThrowingTicker ticker = new ThrowingTicker(this, "Couldn't return to game");

        // Skip movies.
        while (current_screen_type == ScreenType.SCREEN_VIDEO) {
            pressAndReleaseKey(PlatformKey.KEY_ESCAPE);
            ticker.tick();
        }

        // Can't always leave key settings menu by pressing ESC, so need custom handling.
        if (current_screen_type == ScreenType.SCREEN_KEYBOARD_OPTIONS) {
            pressGuiButton("KeyBinding_Default");
            ticker.tick();
        }

        // Leave to game screen if we're in the game, or to main menu if we're in menus.
        while (current_screen_type != ScreenType.SCREEN_GAME
                || (GUIWindow.GetCurrentMenuID() != MenuType.MENU_MAIN
                        && GUIWindow.GetCurrentMenuID() != MenuType.MENU_NONE)) {
            pressAndReleaseKey(PlatformKey.KEY_ESCAPE);
            ticker.tick(2); // Somehow tick(1) is not enough when we're trying to leave the game loading menu.
        }

        // If game is starting up - wait for main menu to appear.
        while (GUIWindow.GetCurrentMenuID() == MenuType.MENU_MAIN && lWindowList.isEmpty())
            ticker.tick();
    }

    private void pressOrReleaseButton(PlatformEventType type, PlatformMouseButton button, int x, int y,
            boolean isDoubleClick) {
        assert type == PlatformEventType.EVENT_MOUSE_BUTTON_PRESS
                || type == PlatformEventType.EVENT_MOUSE_BUTTON_RELEASE;

        PlatformMouseEvent event = new PlatformMouseEvent();
        event.type = type;
        event.window = application.window();
        event.button = button;
        if (type == PlatformEventType.EVENT_MOUSE_BUTTON_RELEASE)
            event.buttons = Flags.of(button);
        event.pos = render.MapToPresent(new Vec2i(x, y));
        event.isDoubleClick = isDoubleClick;
        postEvent(event);
    }

    private GUIButton existingButton(String buttonId) {
        GUIButton result = lWindowList.stream()
                .flatMap(window -> window.vButtons.stream())
                .filter(button -> button.id.equals(buttonId))
                .findFirst()
                .orElseThrow(() -> new OeException(Format.format("GUI button '{}' not found", buttonId)));

        Vec2i point = result.rect.center();
        GUIButton topmost = lWindowList.stream()
                .flatMap(window -> window.vButtons.stream())
                .filter(button -> button.Contains(point))
                .findFirst()
                .orElse(result);
        if (topmost != result)
            throw new OeException(Format.format(
                    "Coundn't press GUI button '{}' because it's overlapping with another GUI button", buttonId));

        return result;
    }

    private void pointMouseAt(Pid target) {
        // Camera matrices are updated when a frame is rendered, so if the party was teleported without ticking, the
        // camera is still at the old position. Tick once to let it catch up.
        tick(1);

        Vec3f center;
        String targetName;
        switch (target.type()) {
            case OBJECT_Actor -> {
                Actor actor = pActors.get(target.id());
                center = actor.pos.plus(new Vec3f(0, 0, actor.height / 2));
                targetName = Format.format("actor #{}", target.id());
            }
            case OBJECT_Decoration -> {
                LevelDecoration decoration = pLevelDecorations.get(target.id());
                int height = pDecorationTable.decoration(decoration.uDecorationDescID).uDecorationHeight;
                center = decoration.vPosition.plus(new Vec3f(0, 0, height / 2));
                targetName = Format.format("decoration #{}", target.id());
            }
            case OBJECT_Sprite -> {
                SpriteObject sprite = pSpriteObjects.get(target.id());
                int height = pObjectTable.pObjects.get(sprite.uObjectDescID).uHeight;
                center = sprite.vPosition.plus(new Vec3f(0, 0, height / 2));
                targetName = Format.format("sprite #{}", target.id());
            }
            case OBJECT_Face -> {
                BLVFace face = uCurrentlyLoadedLevelType == LevelType.LEVEL_INDOOR
                        ? pIndoor.faces.get(target.id()) : pOutdoor.face(target);
                center = face.boundingBox.center();
                targetName = Format.format("face #{}", target.id());
            }
            default -> throw new OeException(
                    Format.format("Can't point mouse at an object of type {}", target.type()));
        }

        Vec3f viewPos = pCamera3D.ViewTransform(center);
        if (viewPos.x() <= 0)
            throw new OeException(Format.format("Can't point mouse at {}, it's behind the camera", targetName));
        Vec2i screenPos = pCamera3D.Project(viewPos).toInt();

        // Sprites can be transparent in places, and a pick there goes through to whatever is behind. Points outside
        // the viewport button are skipped, because a pick still works there but a click doesn't reach the game.
        GUIButton viewport = pPrimaryWindow.vButtons.stream()
                .filter(button -> button.id.equals("Game_Viewport"))
                .findFirst()
                .orElseThrow(() -> new OeException("GUI button 'Game_Viewport' not found"));
        List<Vec2i> points = new ArrayList<>();
        points.add(screenPos);
        for (int distance = 5; distance <= 50; distance += 5) {
            points.add(new Vec2i(screenPos.x(), screenPos.y() - distance));
            points.add(new Vec2i(screenPos.x(), screenPos.y() + distance));
            points.add(new Vec2i(screenPos.x() - distance, screenPos.y()));
            points.add(new Vec2i(screenPos.x() + distance, screenPos.y()));
        }
        Vec2i point = points.stream()
                .filter(p -> viewport.Contains(p) && pickAt(p).equals(target))
                .findFirst()
                .orElseThrow(() -> new OeException(Format.format("Failed to point mouse at {}", targetName)));

        moveMouse(point);
        tick(1); // The mouse move is a queued event, the pick sees the new position only once it's processed.
        if (!pickAt(Mouse.mouse.position()).equals(target))
            throw new OeException(Format.format("Failed to point mouse at {}", targetName));
    }

    private static Pid pickAt(Vec2i point) {
        return engine.PickMouse(engine.config.gameplay.RangedAttackDepth.value(), point.x(), point.y(),
                Vis.vis_anything_filter, Vis.vis_face_filter).pid();
    }

    private void postKeyEvent(PlatformEventType type, PlatformKey key, boolean isAutoRepeat) {
        PlatformKeyEvent event = new PlatformKeyEvent();
        event.type = type;
        event.window = application.window();
        event.key = key;
        event.mods = Flags.none();
        event.isAutoRepeat = isAutoRepeat;
        postEvent(event);
    }
}
