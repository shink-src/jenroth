package org.jenroth.gui.ui.books;

import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.Localization.localization;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.graphics.Viewport.pViewport;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.engine.tables.MapTable.pMapTable;
import static org.jenroth.gui.GUIButton.pBtn_Calendar;

import org.jenroth.core.time.CivilTime;
import org.jenroth.engine.LstrId;
import org.jenroth.engine.MapId;
import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.gui.WindowType;
import org.jenroth.gui.ui.GUIWindow_Book;
import org.jenroth.gui.ui.GUIWindow_BooksButtonOverlay;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.utility.string.Format;

public class GUIWindow_CalendarBook extends GUIWindow_Book {
    private static GraphicsImage ui_book_calendar_background;

    private static GraphicsImage ui_book_calendar_moon_new;
    private static GraphicsImage ui_book_calendar_moon_4;
    private static GraphicsImage ui_book_calendar_moon_2;
    private static GraphicsImage ui_book_calendar_moon_2_2;
    private static GraphicsImage ui_book_calendar_moon_full;

    // 4E1B18
    private static final int[] pDayMoonPhase = {
        0, 0, 0,
        1, 1, 1, 1,
        2, 2, 2,
        3, 3, 3, 3,
        4, 4, 4,
        3, 3, 3, 3,
        2, 2, 2,
        1, 1, 1, 1
    };

    public GUIWindow_CalendarBook() {
        super();
        this.eWindowType = WindowType.WINDOW_CALENDAR_BOOK;

        pChildBooksOverlay = new GUIWindow_BooksButtonOverlay(new Vec2i(570, 354), new Sizei(0, 0), pBtn_Calendar);

        ui_book_calendar_background = assets.getIcon("sbdate-time");
        ui_book_calendar_moon_new = assets.getIcon("moon_new");
        ui_book_calendar_moon_4 = assets.getIcon("moon_4");
        ui_book_calendar_moon_2 = assets.getIcon("moon_2");
        ui_book_calendar_moon_2_2 = assets.getIcon("moon_2");
        ui_book_calendar_moon_full = assets.getIcon("moon_ful");
    }

    /**
     * @offset 0x413D3C
     */
    private static String getDayPart(int hour) {
        assert hour >= 0 && hour < 24;

        if (hour > 5 && hour < 20) {
            return localization.str(LstrId.LSTR_DAY_CAPITALIZED);
        } else if (hour == 5) {
            return localization.str(LstrId.LSTR_DAWN);
        } else if (hour == 20) {
            return localization.str(LstrId.LSTR_DUSK);
        } else {
            return localization.str(LstrId.LSTR_NIGHT);
        }
    }

    @Override
    public void Update() {
        render.DrawQuad2D(ui_exit_cancel_button_background, new Vec2i(471, 445));

        render.DrawQuad2D(ui_book_calendar_background, pViewport.topLeft());
        CivilTime time = pParty.GetPlayingTime().toCivilTime();

        DrawTitleText(assets.pFontBookTitle, 0, 22, ui_book_calendar_title_color,
                localization.str(LstrId.LSTR_TIME_IN_ERATHIA), 3, pViewport);

        int lineHeight = assets.pFontBookCalendar.GetHeight();

        String str = Format.format("{}\t100:\t110{}:{:02} {} - {}", localization.str(LstrId.LSTR_TIME),
                time.hourAmPm(), time.minute(), localization.amPm(time.isPm()), getDayPart(time.hour()));
        DrawText(assets.pFontBookCalendar, new Vec2i(70, 55), ui_book_calendar_time_color, str, pViewport);

        str = Format.format("{}\t100:\t110{} - {}", localization.str(LstrId.LSTR_DAY_CAPITALIZED), time.day(),
                localization.dayName(time.dayOfWeek() - 1));
        DrawText(assets.pFontBookCalendar, new Vec2i(70, 2 * lineHeight + 49), ui_book_calendar_day_color, str,
                pViewport);

        str = Format.format("{}\t100:\t110{} - {}", localization.str(LstrId.LSTR_MONTH), time.month(),
                localization.monthName(time.month() - 1));
        DrawText(assets.pFontBookCalendar, new Vec2i(70, 4 * lineHeight + 43), ui_book_calendar_month_color, str,
                pViewport);

        str = Format.format("{}\t100:\t110{}", localization.str(LstrId.LSTR_YEAR), time.year());
        DrawText(assets.pFontBookCalendar, new Vec2i(70, 6 * lineHeight + 37), ui_book_calendar_year_color, str,
                pViewport);

        str = Format.format("{}\t100:\t110{}", localization.str(LstrId.LSTR_MOON),
                localization.moonPhaseName(pDayMoonPhase[time.day() - 1]));
        DrawText(assets.pFontBookCalendar, new Vec2i(70, 8 * lineHeight + 31), ui_book_calendar_moon_color, str,
                pViewport);

        String pMapName = "Unknown";
        if (engine._currentLoadedMapId != MapId.MAP_INVALID)
            pMapName = pMapTable.pInfos.get(engine._currentLoadedMapId).name;

        str = Format.format("{}\t100:\t110{}", localization.str(LstrId.LSTR_LOCATION), pMapName);
        DrawText(assets.pFontBookCalendar, new Vec2i(70, 10 * lineHeight + 25), ui_book_calendar_location_color, str,
                pViewport);
    }
}
