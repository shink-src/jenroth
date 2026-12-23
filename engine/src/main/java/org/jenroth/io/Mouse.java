package org.jenroth.io;

import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.EngineGlobals.platform;
import static org.jenroth.engine.EngineGlobals.window;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.engine.tables.ItemTable.pItemTable;
import static org.jenroth.io.KeyboardActionMapping.keyboardActionMapping;
import static org.jenroth.io.KeyboardInputHandler.keyboardInputHandler;
import static org.jenroth.media.audio.AudioPlayer.pAudioPlayer;

import org.jenroth.engine.ObjectType;
import org.jenroth.engine.Pid;
import org.jenroth.engine.data.SoundId;
import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.engine.objects.ItemId;
import org.jenroth.engine.turnengine.TurnEngineStep;
import org.jenroth.gui.GUIButton;
import org.jenroth.gui.GUIWindow;
import org.jenroth.gui.MenuType;
import org.jenroth.gui.ScreenType;
import org.jenroth.gui.UIMessageType;
import org.jenroth.library.color.ColorTable;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.library.platform.PlatformKey;
import org.jenroth.utility.math.TrigTableLookup;

/**
 * The game's mouse cursor: its position, the image drawn for it, mouse look and left clicks.
 */
public class Mouse {
    public enum MouseLookState {
        Disabled, Enabled, Suspended
    }

    public static Mouse mouse;

    public boolean _arrowCursor = false;
    public boolean bInitialized = false;
    public GraphicsImage cursor_img = null;
    public Vec2i pickedItemOffset = new Vec2i(); // Offset of the item's bitmap from the cursor, always non-positive.
    public String cursor_name = "";
    public Vec2i _position = new Vec2i();
    public MouseLookState _mouseLook = MouseLookState.Disabled;

    private final MouseDeps deps;

    public Mouse() {
        this(new MouseDeps() {});
    }

    public Mouse(MouseDeps deps) {
        this.deps = deps;
    }

    public Vec2i position() {
        return _position;
    }

    public Vec2i setPosition(Vec2i position) {
        // Crosshair is drawn at viewport center. Picking and interaction hit-testing use _position, so it has to be
        // the point the player is aiming at.
        if (_mouseLook == MouseLookState.Enabled) {
            _position = deps.viewportCenter();
        } else {
            _position = position;
        }

        return _position;
    }

    /**
     * Moves the mouse pointer.
     *
     * @param position                      Position in render coordinates to move mouse pointer to.
     */
    public void warpMouse(Vec2i position) {
        // Map position to output window coords
        window.warpMouse(render.mapToPresent(position));
    }

    public void setCursorBitmapFromItemID(ItemId uItemID) {
        setCursorImage(pItemTable.items.get(uItemID).iconName);
    }

    public void setCurrentCursorBitmap() {
        setCursorImage(cursor_name);
    }

    public void setCursorImage(String name) {
        if (!bInitialized)
            return;

        cursor_name = name;

        if (name.equals("MICON1") && !engine.config.graphics.AlwaysCustomCursor.value()) { // Arrow cursor.
            _arrowCursor = true;
            platform.setCursorShown(true);
            cursor_img = null;
        } else { // Cursor is item or another bitmap.
            cursor_img = assets.getIcon(name);
            _arrowCursor = false;
        }
    }

    public void initialize() {
        bInitialized = true;

        setCursorImage("MICON3");
        setCursorImage("MICON2");
        setCursorImage("MICON1");

        if (engine.config.settings.MouseLookEnabled.value())
            setMouseLook(MouseLookState.Suspended);
    }

    public void drawCursor() {
        Vec2i pos = position();

        // manage mouse look state - if only game screen is active and no overlay (console) is open, try enable
        if (deps.windowCount() == 1 && !deps.isOverlayOpen()) {
            restoreMouseLook();
        } else {
            setMouseLook(MouseLookState.Suspended);
        }

        // for party held item
        if (pParty.pPickedItem.itemId != ItemId.ITEM_NULL) {
            drawPickedItem();
        } else {
            // for other cursor img ie target mouse
            if (cursor_img != null) {
                platform.setCursorShown(false);
                // draw image - needs centering
                pos = new Vec2i(pos.x() - cursor_img.width() / 2, pos.y() - cursor_img.height() / 2);

                render.drawQuad2D(cursor_img, pos);
            } else if (_mouseLook == MouseLookState.Enabled) {
                platform.setCursorShown(false);
                GraphicsImage pointer = assets.getIcon("MICON2");
                Vec2i center = deps.viewportCenter();
                render.drawQuad2D(pointer,
                        new Vec2i(center.x() - pointer.width() / 2, center.y() - pointer.height() / 2));
            } else {
                platform.setCursorShown(true);
            }
        }
    }

    public void drawPickedItem() {
        if (pParty.pPickedItem.itemId == ItemId.ITEM_NULL)
            return;

        GraphicsImage texture = assets.getIcon(pParty.pPickedItem.getIconName());
        if (texture == null)
            return;

        Vec2i drawPos = position().plus(pickedItemOffset);

        if (pParty.pPickedItem.isBroken()) {
            render.drawQuad2D(texture, drawPos, ColorTable.colorTable.Red);
        } else if (!pParty.pPickedItem.isIdentified()) {
            render.drawQuad2D(texture, drawPos, ColorTable.colorTable.Green);
        } else {
            render.drawQuad2D(texture, drawPos);
        }
    }

    public void uiOnMouseLeftClick(boolean isDoubleClick) {
        if (deps.currentScreenType() == ScreenType.SCREEN_VIDEO || deps.isHoldingMouseRightButton())
            return;

        if (deps.isWaitingForAnyKey()) {
            deps.addMessageCurrentFrame(UIMessageType.UIMSG_Escape, 0, 0);
            return;
        }

        if (deps.clickGameOverWindow())
            return;

        Vec2i mousePos = position();

        if (deps.currentMenuId() != MenuType.MENU_NONE || deps.currentScreenType() != ScreenType.SCREEN_GAME
                || !keyboardInputHandler.isStealingToggled() || !deps.viewportContains(mousePos)) {
            deps.clickGuiButtons(mousePos, isDoubleClick);
            return;
        }

        Pid pickedObject = deps.pickMouseForInteraction();

        if (pickedObject.type() == ObjectType.OBJECT_Actor && pParty.hasActiveCharacter()
                && pParty.activeCharacter().canAct()
                && pParty.activeCharacter().canSteal()) {
            deps.addMessageCurrentFrame(UIMessageType.UIMSG_STEALFROMACTOR, pickedObject.id(), 0);

            if (pParty.bTurnBasedModeOn && deps.turnStage() == TurnEngineStep.TE_MOVEMENT)
                deps.finishTurnMovement();
        }
    }

    // TODO(pskelton): Move this to keyboard
    public static boolean uiOnKeyDown(PlatformKey key) {
        for (GUIWindow win : GUIWindow.lWindowList) {
            if (!win.receives_keyboard_input)
                continue;

            if (keyboardActionMapping.isBound(InputAction.INPUT_ACTION_DIALOG_LEFT, key)) {
                if (win.pCurrentPosActiveItem - win.pStartingPosActiveItem - win._selectStep >= 0) {
                    win.pCurrentPosActiveItem -= win._selectStep;
                    if (GUIWindow.current_screen_type == ScreenType.SCREEN_PARTY_CREATION)
                        pAudioPlayer.playUISound(SoundId.SOUND_SelectingANewCharacter);
                }
                if (win._msgOnKeyboardSelect)
                    postActiveButtonMessage(win);
                break;
            } else if (keyboardActionMapping.isBound(InputAction.INPUT_ACTION_DIALOG_RIGHT, key)) {
                int newPos = win.pCurrentPosActiveItem + win._selectStep;
                if (newPos < win.pNumPresenceButton + win.pStartingPosActiveItem) {
                    win.pCurrentPosActiveItem = newPos;
                    if (GUIWindow.current_screen_type == ScreenType.SCREEN_PARTY_CREATION)
                        pAudioPlayer.playUISound(SoundId.SOUND_SelectingANewCharacter);
                }
                if (win._msgOnKeyboardSelect)
                    postActiveButtonMessage(win);
                break;
            } else if (keyboardActionMapping.isBound(InputAction.INPUT_ACTION_DIALOG_DOWN, key)) {
                if (win.pCurrentPosActiveItem >= win.pNumPresenceButton + win.pStartingPosActiveItem - 1) {
                    win.pCurrentPosActiveItem = win.pStartingPosActiveItem;
                } else {
                    win.pCurrentPosActiveItem++;
                }
                if (win._msgOnKeyboardSelect)
                    postActiveButtonMessage(win);
                return true;
            } else if (key == PlatformKey.KEY_SELECT) {
                if (win.pNumPresenceButton > 0) {
                    Vec2i mousePos = mouse.position();
                    int end = win.pStartingPosActiveItem + win.pNumPresenceButton;
                    for (int i = win.pStartingPosActiveItem; i < end; i++) {
                        if (win.getControl(i).contains(mousePos.x(), mousePos.y())) {
                            win.pCurrentPosActiveItem = i;
                            return true;
                        }
                    }
                    return false;
                }
                break;
            } else if (keyboardActionMapping.isBound(InputAction.INPUT_ACTION_DIALOG_UP, key)) {
                if (win.pCurrentPosActiveItem <= win.pStartingPosActiveItem) {
                    win.pCurrentPosActiveItem = win.pNumPresenceButton + win.pStartingPosActiveItem - 1;
                } else {
                    win.pCurrentPosActiveItem--;
                }
                if (win._msgOnKeyboardSelect)
                    postActiveButtonMessage(win);
                return true;
            } else if (keyboardActionMapping.isBound(InputAction.INPUT_ACTION_DIALOG_PRESS, key)) {
                postActiveButtonMessage(win);
            } else if (key == PlatformKey.KEY_PAGEDOWN) { // Sent by GUI_UpdateWindows to track the mouse.
                if (!win._msgOnKeyboardSelect) {
                    Vec2i mousePos = mouse.position();
                    int end = win.pStartingPosActiveItem + win.pNumPresenceButton;
                    for (int i = win.pStartingPosActiveItem; i < end; i++) {
                        GUIButton button = win.getControl(i);
                        if (button != null && button.contains(mousePos.x(), mousePos.y())) {
                            win.pCurrentPosActiveItem = i;
                            return true;
                        }
                    }
                }
                break;
            }
        }

        return false;
    }

    private static void postActiveButtonMessage(GUIWindow win) {
        GUIButton button = win.getControl(win.pCurrentPosActiveItem);
        engine._messageQueue.addMessageCurrentFrame(button.msg, button.msg_param, 0);
    }

    public void setMouseLook(MouseLookState look) {
        if (look == MouseLookState.Suspended && _mouseLook == MouseLookState.Disabled)
            return;

        if (_mouseLook != look) {
            _position = deps.viewportCenter();
            warpMouse(_position);
            window.setMouseRelative(look == MouseLookState.Enabled);
        }
        _mouseLook = look;
    }

    public void toggleMouseLook() {
        // Toggle between enabled and disabled - suspended is treated as enabled
        if (_mouseLook == MouseLookState.Disabled) {
            setMouseLook(MouseLookState.Enabled);
        } else {
            setMouseLook(MouseLookState.Disabled);
        }
        engine.config.settings.MouseLookEnabled.setValue(_mouseLook == MouseLookState.Enabled);
    }

    public void doMouseLook(Vec2i relChange) {
        if (_mouseLook != MouseLookState.Enabled)
            return;

        float modX = relChange.x() * engine.config.settings.MouseLookSensitivity.value();
        float modY = relChange.y() * engine.config.settings.MouseLookSensitivity.value();
        pParty._viewPitch = (int) (pParty._viewPitch - modY);
        pParty._viewPitch = Math.clamp(pParty._viewPitch, -320, 320);
        pParty._viewYaw = (int) (pParty._viewYaw - modX);
        pParty._viewYaw &= TrigTableLookup.uDoublePiMask;
    }

    public void restoreMouseLook() {
        if (_mouseLook == MouseLookState.Suspended)
            setMouseLook(MouseLookState.Enabled);
    }
}
