package org.jenroth.gui.ui.books;

import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.Localization.localization;
import static org.jenroth.engine.Mm7_data.maxPartyAxisDistance;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.evt.Processor.getEventHintString;
import static org.jenroth.engine.graphics.IndoorLocation.pIndoor;
import static org.jenroth.engine.graphics.LocationFunctions.uCurrentlyLoadedLevelType;
import static org.jenroth.engine.graphics.OutdoorLocation.pOutdoor;
import static org.jenroth.engine.graphics.Viewport.pViewport;
import static org.jenroth.engine.graphics.Viewport.viewparams;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.engine.objects.LevelDecoration.pLevelDecorations;
import static org.jenroth.engine.tables.MapTable.pMapTable;
import static org.jenroth.gui.GUIButton.pBtn_Book_1;
import static org.jenroth.gui.GUIButton.pBtn_Book_2;
import static org.jenroth.gui.GUIButton.pBtn_Book_3;
import static org.jenroth.gui.GUIButton.pBtn_Book_4;
import static org.jenroth.gui.GUIButton.pBtn_Book_5;
import static org.jenroth.gui.GUIButton.pBtn_Book_6;
import static org.jenroth.gui.GUIButton.pBtn_Maps;
import static org.jenroth.library.color.ColorTable.colorTable;
import static org.jenroth.media.audio.AudioPlayer.pAudioPlayer;

import org.jenroth.engine.LevelType;
import org.jenroth.engine.LstrId;
import org.jenroth.engine.MapId;
import org.jenroth.engine.data.SoundId;
import org.jenroth.engine.graphics.BLVFace;
import org.jenroth.engine.graphics.BLVMapOutline;
import org.jenroth.engine.graphics.BSPModel;
import org.jenroth.engine.graphics.FaceAttribute;
import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.engine.objects.LevelDecoration;
import org.jenroth.engine.objects.LevelDecorationFlag;
import org.jenroth.gui.ButtonType;
import org.jenroth.gui.GUIButton;
import org.jenroth.gui.UIMessageType;
import org.jenroth.gui.WindowType;
import org.jenroth.gui.ui.BookButtonAction;
import org.jenroth.gui.ui.GUIWindow_Book;
import org.jenroth.gui.ui.GUIWindow_BooksButtonOverlay;
import org.jenroth.gui.ui.UIGame;
import org.jenroth.io.InputAction;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2f;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.library.image.RgbaImage;

public class GUIWindow_MapBook extends GUIWindow_Book {
    private static GraphicsImage ui_book_map_background;
    private static GraphicsImage DrawBook_Map_sub_minimaptemp;

    public GUIWindow_MapBook() {
        super();
        this.eWindowType = WindowType.WINDOW_MAPS_BOOK;
        viewparams.sViewCenterX = (int) pParty.pos.x();
        viewparams.sViewCenterY = (int) pParty.pos.y();
        viewparams.ClampMapViewPosition();
        pChildBooksOverlay = new GUIWindow_BooksButtonOverlay(new Vec2i(546, 353), new Sizei(0, 0), pBtn_Maps);

        ui_book_map_background = assets.getIcon("sbmap");
        ui_book_button1_on = assets.getIcon("zoom-on");
        ui_book_button2_on = assets.getIcon("zoot-on");
        ui_book_button3_on = assets.getIcon("tabNon");
        ui_book_button4_on = assets.getIcon("tabSon");
        ui_book_button5_on = assets.getIcon("tabEon");
        ui_book_button6_on = assets.getIcon("tabWon");
        ui_book_button1_off = assets.getIcon("zoom-off");
        ui_book_button2_off = assets.getIcon("zoot-off");
        ui_book_button3_off = assets.getIcon("tabNoff");
        ui_book_button4_off = assets.getIcon("tabSoff");
        ui_book_button5_off = assets.getIcon("tabEoff");
        ui_book_button6_off = assets.getIcon("tabWoff");

        pBtn_Book_1 = createBookButton(new Vec2i(398, 1), BookButtonAction.BOOK_ZOOM_IN,
                InputAction.INPUT_ACTION_ZOOM_IN, LstrId.LSTR_ZOOM_IN, ui_book_button1_on);
        pBtn_Book_2 = createBookButton(new Vec2i(398, 38), BookButtonAction.BOOK_ZOOM_OUT,
                InputAction.INPUT_ACTION_ZOOM_OUT, LstrId.LSTR_ZOOM_OUT, ui_book_button2_on);
        pBtn_Book_3 = createBookButton(new Vec2i(397, 113), BookButtonAction.BOOK_SCROLL_UP,
                InputAction.INPUT_ACTION_DIALOG_UP, LstrId.LSTR_SCROLL_UP, ui_book_button3_on);
        pBtn_Book_4 = createBookButton(new Vec2i(397, 150), BookButtonAction.BOOK_SCROLL_DOWN,
                InputAction.INPUT_ACTION_DIALOG_DOWN, LstrId.LSTR_SCROLL_DOWN, ui_book_button4_on);
        pBtn_Book_5 = createBookButton(new Vec2i(397, 188), BookButtonAction.BOOK_SCROLL_RIGHT,
                InputAction.INPUT_ACTION_DIALOG_RIGHT, LstrId.LSTR_SCROLL_RIGHT, ui_book_button5_on);
        pBtn_Book_6 = createBookButton(new Vec2i(397, 226), BookButtonAction.BOOK_SCROLL_LEFT,
                InputAction.INPUT_ACTION_DIALOG_LEFT, LstrId.LSTR_SCROLL_LEFT, ui_book_button6_on);
    }

    private GUIButton createBookButton(Vec2i offset, BookButtonAction action, InputAction hotkey, LstrId label,
            GraphicsImage image) {
        return CreateButton(pViewport.topLeft().plus(offset), new Sizei(50, 34), ButtonType.BUTTON_TYPE_NORMAL, 0,
                UIMessageType.UIMSG_ClickBooksBtn, action.ordinal(), hotkey, localization.str(label), image);
    }

    @Override
    public void Update() {
        render.DrawQuad2D(ui_exit_cancel_button_background, new Vec2i(471, 445));
        render.DrawQuad2D(ui_book_map_background, pViewport.topLeft());

        Sizei x = viewparams.GetMapViewMinMaxX();
        Sizei y = viewparams.GetMapViewMinMaxY();
        int minX = x.w();
        int maxX = x.h();
        int minY = y.w();
        int maxY = y.h();
        boolean clicked = _bookButtonClicked != 0;

        drawButton((clicked && _bookButtonAction == BookButtonAction.BOOK_ZOOM_IN)
                        || viewparams.uMapBookMapZoom / 128 >= 12,
                ui_book_button1_off, new Vec2i(408, 2), ui_book_button1_on, new Vec2i(398, 1));
        drawButton((clicked && _bookButtonAction == BookButtonAction.BOOK_ZOOM_OUT)
                        || viewparams.uMapBookMapZoom / 128 <= 3,
                ui_book_button2_off, new Vec2i(408, 38), ui_book_button2_on, new Vec2i(398, 38));
        drawButton((clicked && _bookButtonAction == BookButtonAction.BOOK_SCROLL_UP)
                        || viewparams.sViewCenterY >= maxY,
                ui_book_button3_off, new Vec2i(408, 113), ui_book_button3_on, new Vec2i(398, 113));
        drawButton((clicked && _bookButtonAction == BookButtonAction.BOOK_SCROLL_DOWN)
                        || viewparams.sViewCenterY <= minY,
                ui_book_button4_off, new Vec2i(408, 150), ui_book_button4_on, new Vec2i(399, 150));
        drawButton((clicked && _bookButtonAction == BookButtonAction.BOOK_SCROLL_RIGHT)
                        || viewparams.sViewCenterX >= maxX,
                ui_book_button5_off, new Vec2i(408, 188), ui_book_button5_on, new Vec2i(397, 188));
        drawButton((clicked && _bookButtonAction == BookButtonAction.BOOK_SCROLL_LEFT)
                        || viewparams.sViewCenterX <= minX,
                ui_book_button6_off, new Vec2i(408, 226), ui_book_button6_on, new Vec2i(397, 226));

        if (_bookButtonClicked == BOOK_BUTTON_PRESSED_FRAMES) {
            if (_bookButtonAction == BookButtonAction.BOOK_ZOOM_IN && viewparams.uMapBookMapZoom / 128 < 12) {
                pAudioPlayer.playUISound(SoundId.SOUND_StartMainChoice02);
                viewparams.CenterOnPartyZoomIn();
            } else if (_bookButtonAction == BookButtonAction.BOOK_ZOOM_OUT && viewparams.uMapBookMapZoom / 128 > 3) {
                pAudioPlayer.playUISound(SoundId.SOUND_StartMainChoice02);
                viewparams.CenterOnPartyZoomOut();
            } else if (_bookButtonAction == BookButtonAction.BOOK_SCROLL_UP && viewparams.sViewCenterY < maxY) {
                pAudioPlayer.playUISound(SoundId.SOUND_StartMainChoice02);
                viewparams.MapViewUp();
            } else if (_bookButtonAction == BookButtonAction.BOOK_SCROLL_DOWN && viewparams.sViewCenterY > minY) {
                pAudioPlayer.playUISound(SoundId.SOUND_StartMainChoice02);
                viewparams.MapViewDown();
            } else if (_bookButtonAction == BookButtonAction.BOOK_SCROLL_RIGHT && viewparams.sViewCenterX < maxX) {
                pAudioPlayer.playUISound(SoundId.SOUND_StartMainChoice02);
                viewparams.MapViewRight();
            } else if (_bookButtonAction == BookButtonAction.BOOK_SCROLL_LEFT && viewparams.sViewCenterX > minX) {
                pAudioPlayer.playUISound(SoundId.SOUND_StartMainChoice02);
                viewparams.MapViewLeft();
            }
        }

        if (_bookButtonClicked != 0)
            _bookButtonClicked--;

        render.DrawQuad2D(ui_book_map_frame, new Vec2i(75, 22));
        DrawBook_Map_sub(97, 49, 361, 313);
        render.ResetUIClipRect();

        Recti map_window = pViewport;
        if (engine._currentLoadedMapId != MapId.MAP_INVALID) {
            DrawTitleText(assets.pFontBookTitle, -14, 12, ui_book_map_title_color,
                    pMapTable.pInfos.get(engine._currentLoadedMapId).name, 3, map_window);
        }

        String party_coordinates =
                localization.format(LstrId.LSTR_X_D_Y_D, (int) pParty.pos.x(), (int) pParty.pos.y());

        map_window = new Recti(0, map_window.y(), map_window.w(), map_window.h());
        DrawTitleText(assets.pFontComic, 0, 320, ui_book_map_coordinates_color, party_coordinates, 0, map_window);
    }

    private static void drawButton(boolean pressed, GraphicsImage off, Vec2i offOffset, GraphicsImage on,
            Vec2i onOffset) {
        if (pressed) {
            render.DrawQuad2D(off, pViewport.topLeft().plus(offOffset));
        } else {
            render.DrawQuad2D(on, pViewport.topLeft().plus(onOffset));
        }
    }

    //----- (00442955) --------------------------------------------------------
    private static void DrawBook_Map_sub(int tl_x, int tl_y, int br_x, int br_y) {
        // TODO(captainurist): this needs to be merged with GameUI_DrawMinimap

        Vec2i screenCenter = new Vec2i((tl_x + br_x) / 2, (tl_y + br_y) / 2);

        render.SetUIClipRect(new Recti(tl_x, tl_y, br_x - tl_x, br_y - tl_y));

        Vec2f center = new Vec2f(viewparams.sViewCenterX, viewparams.sViewCenterY);

        if (viewparams.uMapBookMapZoom == 384)
            center = new Vec2f(viewparams.indoor_center_x, viewparams.indoor_center_y);

        if (uCurrentlyLoadedLevelType != LevelType.LEVEL_INDOOR) { // outdoors
            // TODO(captainurist): function-local static that owns a texture, make it a member.
            RgbaImage minimapImage = bookMapOutdoorImage(viewparams.location_minimap.rgba(), center,
                    new Sizei(br_x - tl_x + 1, br_y - tl_y + 1), viewparams.uMapBookMapZoom, screenCenter.x());

            if (DrawBook_Map_sub_minimaptemp != null)
                DrawBook_Map_sub_minimaptemp.close();
            DrawBook_Map_sub_minimaptemp = GraphicsImage.Create(minimapImage);
            render.DrawQuad2D(DrawBook_Map_sub_minimaptemp, new Vec2i(tl_x, tl_y));
        } else { // indoors
            if (!pIndoor.mapOutlines.isEmpty()) {
                render.BeginLines2D();
                for (int i = 0; i < pIndoor.mapOutlines.size(); ++i) {
                    BLVMapOutline pOutline = pIndoor.mapOutlines.get(i);
                    BLVFace face1 = pIndoor.faces.get(pOutline.uFace1ID);
                    BLVFace face2 = pIndoor.faces.get(pOutline.uFace2ID);

                    if (face1.Visible() && face2.Visible()) {
                        if (face1.attributes.has(FaceAttribute.FACE_SeenByParty)
                                || face2.attributes.has(FaceAttribute.FACE_SeenByParty)) {
                            pOutline.uFlags = pOutline.uFlags | 1;
                            pIndoor._visible_outlines[i >> 3] |= (byte) (1 << (7 - i % 8));

                            Vec2f Vert1 = pIndoor.vertices.get(pOutline.uVertex1ID).xy().minus(center)
                                    .times(1.0f / 65536.0f);
                            Vec2f Vert2 = pIndoor.vertices.get(pOutline.uVertex2ID).xy().minus(center)
                                    .times(1.0f / 65536.0f);

                            Vert1 = Vert1.withY(-Vert1.y());
                            Vert2 = Vert2.withY(-Vert2.y());

                            Vec2i linea = screenCenter.plus(Vert1.times(viewparams.uMapBookMapZoom).toInt());
                            Vec2i lineb = screenCenter.plus(Vert2.times(viewparams.uMapBookMapZoom).toInt());

                            render.RasterLine2D(linea, lineb, colorTable.Black);
                        }
                    }
                }
                render.EndLines2D();
            }
        }

        // Direction arrow drawing
        int ArrowXPos = (int) ((pParty.pos.x() - center.x()) * viewparams.uMapBookMapZoom / 65536.0f
                + screenCenter.x() - 3);
        int ArrowYPos = (int) (screenCenter.y()
                - ((pParty.pos.y() - center.y()) * viewparams.uMapBookMapZoom / 65536.0f) - 3);
        boolean DrawArrow = true;

        if (ArrowXPos >= tl_x) {
            if (ArrowXPos > br_x) {
                if (ArrowXPos - 3 > br_x) DrawArrow = false;
                ArrowXPos = br_x;
            }
        } else {
            if (ArrowXPos + 3 < tl_x) DrawArrow = false;
            ArrowXPos = tl_x;
        }

        if (ArrowYPos >= tl_y) {
            if (ArrowYPos > br_y) {
                if (ArrowYPos - 3 > br_y) DrawArrow = false;
                ArrowYPos = br_y;
            }
        } else {
            if (ArrowYPos + 3 < tl_y) DrawArrow = false;
            ArrowYPos = tl_y;
        }

        if (DrawArrow) {
            render.DrawQuad2D(UIGame.game_ui_minimap_dirs[UIGame.minimapArrowIndex(pParty._viewYaw)],
                    new Vec2i(ArrowXPos, ArrowYPos), colorTable.Red);
        }

        if (!pLevelDecorations.isEmpty()) {
            render.BeginLines2D();
            for (LevelDecoration decoration : pLevelDecorations) {
                if (decoration.uFlags.has(LevelDecorationFlag.LEVEL_DECORATION_VISIBLE_ON_MAP)) {
                    Vec2f decPos = decoration.vPosition.xy().minus(center).times(1.0f / 65536.0f);
                    decPos = decPos.withY(-decPos.y());

                    Vec2i screenPos = screenCenter.plus(decPos.times(viewparams.uMapBookMapZoom).toInt());

                    if (viewparams.uMapBookMapZoom > 512) {
                        for (int dx = -1; dx <= 1; ++dx) {
                            render.RasterLine2D(screenPos.plus(new Vec2i(dx, -1)), screenPos.plus(new Vec2i(dx, 1)),
                                    colorTable.White);
                        }
                    } else {
                        render.RasterLine2D(screenPos, screenPos, colorTable.White);
                    }
                }
            }
            render.EndLines2D();
        }
    }

    /**
     * @param minimap                       Square minimap of the current outdoor map.
     * @param center                        In-game coordinates of the view center.
     * @param size                          Size of the resulting image.
     * @param zoom                          Map book zoom level.
     * @param screenCenterX                 Screen x of the view center, sets the phase of the dithering.
     * @return                              Minimap scaled to the view, with unrevealed cells blacked out.
     */
    static RgbaImage bookMapOutdoorImage(RgbaImage minimap, Vec2f center, Sizei size, int zoom, int screenCenterX) {
        int screenWidth = size.w();
        int screenHeight = size.h();

        int loc_power = Integer.numberOfTrailingZeros(minimap.width());
        int scale_increment = (1 << (loc_power + 16)) / zoom;
        double MapSizeScale = 1 << (16 - loc_power);
        int stepX_r_resets =
                (int) (long) ((center.x() - maxPartyAxisDistance / (zoom / 384) + 32768) / MapSizeScale) << 16;
        int stepY_r = (int) (long) ((-center.y() - maxPartyAxisDistance / (zoom / 384) + 32768) / MapSizeScale) << 16;
        int scaled_posY = stepY_r >> 16;

        RgbaImage result = RgbaImage.uninitialized(size);
        int[] minitempix = result.pixels();
        int[] minimap_pixels = minimap.pixels();
        int textr_width = minimap.width();

        // nearest neighbor scaling
        // TODO(pskelton): stretch texture dont scale it
        for (int i = 0; i < screenHeight; ++i) {
            int map_tile_Y = (scaled_posY - 80) / 4;
            int stepX_r = stepX_r_resets;
            for (int j = 0; j < screenWidth; ++j) {
                int scaled_posX = stepX_r >> 16;
                int map_tile_X = (scaled_posX - 80) / 4;
                int pixel;
                if (pOutdoor.IsMapCellFullyRevealed(map_tile_X, map_tile_Y)) {
                    pixel = minimap_pixels[scaled_posX + scaled_posY * textr_width];
                } else if (pOutdoor.IsMapCellPartiallyRevealed(map_tile_X, map_tile_Y)) {
                    pixel = (i + screenCenterX + j) % 2 == 0
                            ? colorTable.GrayBlack.c32() : minimap_pixels[scaled_posX + scaled_posY * textr_width];
                } else {
                    pixel = colorTable.Black.c32();
                }
                minitempix[j + i * screenWidth] = pixel;
                stepX_r += scale_increment;
            }
            stepY_r += scale_increment;
            scaled_posY = stepY_r >> 16;
        }
        return result;
    }

    /**
     * @param mouse_x                       Mouse screen x.
     * @param mouse_y                       Mouse screen y.
     * @return                              Event hint of the building under the cursor on the map, or an empty string.
     */
    //----- (00444564) --------------------------------------------------------
    public static String GetMapBookHintText(int mouse_x, int mouse_y) {
        int v20 = viewparams.sViewCenterX;
        int v21 = viewparams.sViewCenterY;
        if (viewparams.uMapBookMapZoom == 384) {
            v20 = viewparams.indoor_center_x;
            v21 = viewparams.indoor_center_y;
        }

        double v0 = 1.0 / (float) (viewparams.uMapBookMapZoom * 0.000015258789);

        int global_coord_X = (int) (long) ((mouse_x - 229.) * v0 + v20);
        int global_coord_Y = (int) (long) (v21 - (mouse_y - 181.) * v0);

        String result = "";

        if (uCurrentlyLoadedLevelType != LevelType.LEVEL_OUTDOOR)
            return result;

        int map_tile_X = (int) (Math.abs(global_coord_X + maxPartyAxisDistance) / 512);
        int map_tile_Y = (int) (Math.abs(global_coord_Y - maxPartyAxisDistance) / 512);
        if (pOutdoor.IsMapCellFullyRevealed(map_tile_X, map_tile_Y)) {
            for (BSPModel model : pOutdoor.pBModels) {
                if (new Vec2i((int) model.boundingCenter.x() - global_coord_X,
                        (int) model.boundingCenter.y() - global_coord_Y).length() < model.boundingRadius) {
                    for (int faceId : model.faces) {
                        BLVFace face = pOutdoor.faces.get(faceId);
                        if (face.eventId != 0) {
                            if (!face.attributes.has(FaceAttribute.FACE_EVENT_IS_HINT)) {
                                String hintString = getEventHintString(face.eventId);
                                if (!hintString.isEmpty())
                                    result = hintString;
                            }
                        }
                    }
                }
            }
        }

        return result;
    }
}
