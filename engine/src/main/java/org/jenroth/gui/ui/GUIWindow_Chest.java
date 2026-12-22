package org.jenroth.gui.ui;

import org.jenroth.engine.data.ChestData;
import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.engine.objects.Chest;
import org.jenroth.engine.objects.InventoryEntry;
import org.jenroth.engine.objects.InventoryZone;
import org.jenroth.gui.ButtonType;
import org.jenroth.gui.GUIWindow;
import org.jenroth.gui.ScreenType;
import org.jenroth.gui.UIMessageType;
import org.jenroth.gui.WindowType;
import org.jenroth.io.InputAction;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;

import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.Localization.localization;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.Timer.gameTimer;
import static org.jenroth.engine.LstrId.LSTR_EXIT_DIALOGUE;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.engine.objects.Chest.vChests;
import static org.jenroth.engine.tables.ChestTable.chestTable;
import static org.jenroth.gui.GUIButton.pBtn_ExitCancel;

public class GUIWindow_Chest extends GUIWindow {
    private final int _chestId;

    public GUIWindow_Chest(int chestId) {
        super(WindowType.WINDOW_CHEST, new Vec2i(0, 0), render.GetRenderDimensions());
        _chestId = chestId;

        CreateCharacterButtons();

        pBtn_ExitCancel = CreateButton(new Vec2i(471, 445), new Sizei(169, 35), ButtonType.BUTTON_TYPE_NORMAL, 0,
                UIMessageType.UIMSG_Escape, 0, InputAction.INPUT_ACTION_INVALID, localization.str(LSTR_EXIT_DIALOGUE),
                ui_exit_cancel_button_background);
        CreateButton(new Vec2i(7, 8), new Sizei(460, 343), ButtonType.BUTTON_TYPE_NORMAL, 0,
                UIMessageType.UIMSG_CHEST_ClickItem, 0);
        current_screen_type = ScreenType.SCREEN_CHEST;
        gameTimer.setPaused(true);
    }

    public int chestId() {
        return _chestId;
    }

    @Override
    public void Update() {
        if (current_screen_type == ScreenType.SCREEN_CHEST_INVENTORY && pParty.hasActiveCharacter()) {
            UICharacter.draw_leather();
            UICharacter.CharacterUI_InventoryTab_Draw(pParty.activeCharacter(), true);
            render.DrawQuad2D(ui_exit_cancel_button_background, pBtn_ExitCancel.rect.topLeft());
        } else if (current_screen_type == ScreenType.SCREEN_CHEST) {
            Chest chest = vChests.get(_chestId);
            ChestData data = chestTable[chest.chestTypeId];
            int chest_offs_x = data.inventoryOffset.x();
            int chest_offs_y = data.inventoryOffset.y();
            int chestWidthCells = data.size.w();
            int chestHeghtCells = data.size.h();

            GraphicsImage chest_background = assets.getIcon(data.textureName);
            render.DrawQuad2D(chest_background, new Vec2i(8, 8));

            render.SetUIClipRect(new Recti(chest_offs_x, chest_offs_y, 32 * chestWidthCells, 32 * chestHeghtCells));
            UICharacter.CharacterUI_DrawPickedItemUnderlay(new Vec2i(chest_offs_x, chest_offs_y));
            render.ResetUIClipRect();

            for (InventoryEntry entry : chest.inventory.entries()) {
                if (entry.zone() != InventoryZone.INVENTORY_ZONE_GRID)
                    continue;

                GraphicsImage item_texture = assets.getIcon(entry.get().GetIconName());
                int X_offset = ItemGrid.itemOffset(item_texture.width());
                int Y_offset = ItemGrid.itemOffset(item_texture.height());
                int itemPixelPosX = chest_offs_x + 32 * entry.geometry().x() + X_offset;
                int itemPixelPosY = chest_offs_y + 32 * entry.geometry().y() + Y_offset;

                assert 0 < itemPixelPosX && itemPixelPosX < 640;
                assert 0 < itemPixelPosY && itemPixelPosY < 480;
                render.DrawQuad2D(item_texture, new Vec2i(itemPixelPosX, itemPixelPosY));
            }

            render.DrawQuad2D(ui_exit_cancel_button_background, pBtn_ExitCancel.rect.topLeft());
        }
    }
}
