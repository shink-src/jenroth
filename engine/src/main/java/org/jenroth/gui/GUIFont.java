package org.jenroth.gui;

import org.jenroth.engine.graphics.AtlasLayout;
import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.engine.graphics.renderer.TextColors;
import org.jenroth.library.color.Color;
import org.jenroth.library.geometry.Recti;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.library.image.GrayscaleImage;
import org.jenroth.library.image.RgbaImage;
import org.jenroth.library.lodformats.LodFont;
import org.jenroth.library.lodformats.LodFontMetrics;

import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.library.color.ColorTable.colorTable;

/**
 * Some notes on markup characters supported by {@code GUIFont} functions.
 *
 * <ul>
 * <li>{@code \n} is a regular line feed.
 * <li>{@code \tXXX}, where {@code XXX} is decimal offset in pixels. Moves the caret to a position offset by {@code XXX}
 *     to the right from the start of the line. This is how aligned tables are implemented.
 * <li>{@code \rXXX}, where {@code XXX} is a decimal offset in pixels. Moves the caret so that the rest of the line is
 *     right-justified, with the given offset from the right window border. This is used e.g. in the create party
 *     screen.
 * <li>{@code \fXXXXX}, where {@code XXXXX} is a decimal color code for 16-bit color to use for the text that follows.
 * </ul>
 *
 * <p>Text is made of byte values, characters are masked to {@code [0, 255]}.
 *
 * @see Color#fromC16
 */
public class GUIFont implements AutoCloseable {
    /**
     * @param length                        Length of the substring that fits.
     * @param width                         Width of that substring, in pixels.
     */
    public record LimitedText(int length, int width) {}

    private LodFont _font;
    private AtlasLayout _layout;
    private GraphicsImage _texture;

    public GUIFont() {
        _font = new LodFont();
    }

    public GUIFont(LodFont font) {
        _font = font;
        CreateFontTex();
    }

    public static GUIFont LoadFont(String pFontFile) {
        return new GUIFont(engine.resources().font(pFontFile));
    }

    @Override
    public void close() {
        ReleaseFontTex();
    }

    // TODO(pskelton): Save built atlas so it doesnt get recalcualted on reload?
    public void CreateFontTex() {
        ReleaseFontTex();

        int fontWidth = 0;
        for (int c = 0; c <= 255; c++)
            fontWidth = Math.max(fontWidth, _font.metrics(c).width());
        _layout = new AtlasLayout(new Sizei(16, 16), new Sizei(fontWidth, _font.height()));

        RgbaImage pixels = RgbaImage.solid(new Color(), _layout.geometry().size());

        // Pack per-channel color weights: R is for text, G is for shadow, B & A are reserved for multi-color fonts
        // (MM3 fonts use 4 colors and we will import them eventually).
        for (int l = 0; l < _layout.size(); l++) {
            Recti cell = _layout.get(l);
            GrayscaleImage image = _font.image(l);

            for (int y = 0; y < image.height(); y++) {
                for (int x = 0; x < image.width(); x++) {
                    int pixel = image.get(x, y);
                    if (pixel != 0)
                        pixels.set(cell.x() + x, cell.y() + y,
                                pixel == 1 ? new Color(0, 255, 0, 0) : new Color(255, 0, 0, 0));
                }
            }
        }

        _texture = GraphicsImage.Create(pixels);
    }

    public void ReleaseFontTex() {
        if (_texture != null)
            _texture.close();
        _texture = null;
    }

    public int GetHeight() {
        return _font.height();
    }

    /**
     * @param width                         Width of the rect to position the text in.
     * @param str                           Text to position.
     * @return                              X-offset for a call to {@code DrawTextLine} to make the text aligned, or 0
     *                                      if the text overflows.
     */
    public int AlignText_Center(int width, String str) {
        int position = (width - GetLineWidth(str)) / 2;
        return (position < 0) ? 0 : position;
    }

    /**
     * @param str                           Text to check.
     * @return                              Width of the first line of {@code str}, in pixels. Note that {@code \t}
     *                                      counts as a line break as it essentially starts a new table column.
     */
    public int GetLineWidth(String str) {
        return GetTextLenLimitedByWidth(str, Integer.MAX_VALUE).width();
    }

    /**
     * @param str                           Text to check. Should be a single line without tabs or right-justify.
     * @param maxWidth                      Width of the window that the text should fit into.
     * @return                              The substring that fits into {@code maxWidth}.
     */
    public LimitedText GetTextLenLimitedByWidth(String str, int maxWidth) {
        int len = str.length();
        int resultWidth = 0;
        for (int i = 0; i < len; ++i) {
            char c = str.charAt(i);
            switch (c) {
                case '\n', '\t', '\r' -> {
                    return new LimitedText(i, resultWidth);
                }
                case '\f' -> i += 5; // Color tag.
                default -> {
                    if (!_font.supports(c))
                        break;
                    LodFontMetrics metrics = _font.metrics(c);
                    if (i > 0)
                        resultWidth += metrics.leftSpacing();
                    resultWidth += metrics.width();
                    if (i < len - 1)
                        resultWidth += metrics.rightSpacing();

                    if (resultWidth > maxWidth)
                        return new LimitedText(i, resultWidth);
                }
            }
        }
        return new LimitedText(len, resultWidth);
    }

    /**
     * @param str                           Text to check.
     * @param width                         Width of the window that the text should fit into.
     * @param x                             Where does the text start relative to the window's left border?
     * @return                              Wrapped text height, in pixels.
     */
    public int CalcTextHeight(String str, int width, int x) {
        if (str.isEmpty())
            return 0;

        int height = _font.height() - 6;
        String wrappedStr = WrapText(str, width, x);
        for (int i = 0, len = wrappedStr.length(); i < len; ++i) {
            switch (wrappedStr.charAt(i)) {
                case '\n' -> height += _font.height() - 3;
                case '\f' -> i += 5; // Color tag.
                case '\t', '\r' -> i += 3;
                default -> {}
            }
        }

        return height;
    }

    /**
     * @param str                           Multipage text to page-wrap.
     * @param pageSize                      Size of a single page, in pixels.
     * @param x                             Where does the text start relative to the page's left border?
     * @param page                          Page number to get the text for, starts at 0.
     * @return                              Text at the given {@code page}. Note that this function doesn't cut the
     *                                      text's tail.
     */
    public String GetPageText(String str, Sizei pageSize, int x, int page) {
        if (str.isEmpty())
            return "";

        int height = 0;
        String wrappedText = WrapText(str, pageSize.w(), x);
        for (int i = 0, len = wrappedText.length(); i < len; ++i) {
            switch (wrappedText.charAt(i)) {
                case '\n' -> {
                    height += _font.height() - 3;
                    if (height >= page * (pageSize.h() - (_font.height() - 3)))
                        return wrappedText.substring(i);
                }
                case '\f' -> i += 5; // Color tag.
                case '\t', '\r' -> i += 3;
                default -> {}
            }
            if (height >= page * pageSize.h())
                break;
        }
        return wrappedText;
    }

    /**
     * Draws a single line of text. If provided text has more than a single line, only the 1st line is drawn.
     *
     * @param text                          Input line of text.
     * @param startColor                    Color that the text should be started to be drawn with - this allows
     *                                      feeding in the color returned from the previous call to maintain correct
     *                                      color when the text is split into multiple lines.
     * @param defaultColor                  The color that the text should return to on hitting a default color tag.
     * @param position                      Position to draw the text line at.
     * @return                              Color that was used to draw text at the end of the line.
     */
    public Color DrawTextLine(String text, Color startColor, Color defaultColor, Vec2i position) {
        assert startColor.a() > 0;

        if (text.isEmpty())
            return startColor;

        render.BeginTextNew(_texture);

        Color color = startColor;
        int x = position.x();
        for (int i = 0, len = text.length(); i < len; ++i) {
            char c = text.charAt(i);
            switch (c) {
                case '\n' -> {
                    return color;
                }
                case '\f' -> {
                    color = parseColorTag(text, i + 1, defaultColor);
                    i += 5;
                }
                case '\t', '\r' -> {}
                default -> {
                    LodFontMetrics metrics = _font.metrics(c);
                    int charWidth = metrics.width();
                    if (charWidth == 0)
                        break; // Non-supported chars have width == 0.

                    if (i > 0)
                        x += metrics.leftSpacing();

                    Recti cell = _layout.get(c & 0xFF);
                    Recti srcRect = new Recti(cell.x(), cell.y(), charWidth, _font.height());
                    Recti dstRect = new Recti(x, position.y(), charWidth, _font.height());

                    render.DrawTextNew(srcRect, dstRect, new TextColors(color, colorTable.Black));

                    x += charWidth;
                    if (i < len - 1)
                        x += metrics.rightSpacing();
                }
            }
        }
        return color;
    }

    public void DrawText(Recti rect, Vec2i position, Color defaultColor, String text, int maxY, Color shadowColor) {
        assert defaultColor.a() > 0;

        int left_margin = 0;
        if (text.isEmpty())
            return;
        if (text.equals("null"))
            return;

        render.BeginTextNew(_texture);

        if (position.x() == 0)
            position = position.withX(12);

        String string_base = text;
        if (maxY == 0)
            string_base = WrapText(text, rect.w(), position.x());

        int out_x = position.x() + rect.x();
        int out_y = position.y() + rect.y();

        if (maxY != 0 && out_y + _font.height() > maxY)
            return;

        Color draw_color = defaultColor;

        // Wrapping can make the string longer, the excess tail isn't drawn.
        for (int i = 0, len = text.length(); i < len; i++) {
            char c = (char) (string_base.charAt(i) & 0xFF);
            switch (c) {
                case '\t' -> { // Move to next cell, offset from the left border.
                    left_margin = strtol(string_base, i + 1, 3);
                    i += 3;
                    out_x = position.x() + rect.x() + left_margin;
                }
                case '\n' -> {
                    position = position.withY(position.y() + _font.height() - 3);
                    out_y = position.y() + rect.y();
                    out_x = position.x() + rect.x() + left_margin;
                    if (maxY != 0 && _font.height() + out_y - 3 > maxY)
                        return;
                }
                case '\f' -> { // Color tag.
                    draw_color = parseColorTag(string_base, i + 1, defaultColor);
                    i += 5;
                }
                case '\r' -> { // Right-justify, offset from the right border.
                    left_margin = strtol(string_base, i + 1, 3);
                    i += 3;
                    // The measured text starts at the last digit of the offset.
                    out_x = rect.x() + rect.w() - 1
                            - GetLineWidth(string_base.substring(Math.min(i, string_base.length()))) - left_margin;
                    out_y = position.y() + rect.y();
                    if (maxY != 0 && _font.height() + out_y - 3 > maxY)
                        return;
                }
                default -> {
                    if (!_font.supports(c))
                        break;

                    LodFontMetrics metrics = _font.metrics(c);
                    if (i > 0)
                        out_x += metrics.leftSpacing();

                    Recti cell = _layout.get(c);
                    Recti srcRect = new Recti(cell.x(), cell.y(), metrics.width(), _font.height());
                    Recti dstRect = new Recti(out_x, out_y, metrics.width(), _font.height());

                    render.DrawTextNew(srcRect, dstRect, new TextColors(draw_color, shadowColor));

                    out_x += metrics.width();
                    if (i < len - 1)
                        out_x += metrics.rightSpacing();
                }
            }
        }
        // render.EndTextNew();
    }

    public int DrawTextInRect(Recti rect, Vec2i position, Color color, String text, int rect_width, int reverse_text) {
        assert color.a() > 0;
        assert text.length() < 4096;

        int nul = text.indexOf('\0');
        String buf = nul >= 0 ? text.substring(0, nul) : text;
        if (buf.isEmpty())
            return 0;

        int pLineWidth = GetLineWidth(buf);
        if (Integer.compareUnsigned(pLineWidth, rect_width) < 0) {
            DrawText(rect, position, color, buf, 0, colorTable.Black);
            return pLineWidth;
        } else {
            int textLen = GetTextLenLimitedByWidth(text, rect_width).length();
            DrawText(rect, position, color, buf.substring(0, Math.min(textLen, buf.length())), 0, colorTable.Black);
            return rect_width;
        }
    }

    public void DrawCreditsEntry(GUIFont pSecondFont, int uFrameX, int uFrameY, int w, int h, Color firstColor,
                                 Color secondColor, Color shadowColor, String pString, RgbaImage image) {
        String stream = FitTwoFontStringInWindow(pString, pSecondFont, w, 0);

        // std::getline loop, the line that runs into the end of the text isn't drawn.
        int newline = stream.indexOf('\n');
        boolean eof = newline < 0;
        String work_string = eof ? stream : stream.substring(0, newline);
        int curr_pixel_pos = image.width() * uFrameY;
        if (!work_string.isEmpty()) {
            int half_frameX = uFrameX >> 1;
            while (!eof) {
                GUIFont currentFont = this;
                int start_str_pos = 0;
                Color currentColor = firstColor;
                if (work_string.charAt(0) == '_') {
                    currentFont = pSecondFont;
                    currentColor = secondColor;
                    start_str_pos = 1;
                }
                int line_w = (w - currentFont.GetLineWidth(work_string.substring(start_str_pos))) / 2;
                if (line_w < 0)
                    line_w = 0;
                currentFont.DrawTextLineToBuff(currentColor, shadowColor, image.pixels(),
                        curr_pixel_pos + line_w + half_frameX, work_string, image.width());
                curr_pixel_pos += image.width() * (currentFont.GetHeight() - 3);

                int start = newline + 1;
                newline = stream.indexOf('\n', start);
                eof = newline < 0;
                work_string = eof ? stream.substring(start) : stream.substring(start, newline);
                if (work_string.isEmpty())
                    break;
            }
        }
    }

    public String WrapText(String inString, int width, int uX) {
        return WrapText(inString, width, uX, false);
    }

    public String WrapText(String inString, int width, int uX, boolean return_on_carriage) {
        assert uX < width;

        if (inString.isEmpty())
            return "";

        int lineWidth = uX;
        int newlinePos = -1;
        int lastCopyPos = 0;
        StringBuilder out = new StringBuilder();

        for (int i = 0; i < inString.length(); i++) {
            char c = inString.charAt(i);

            switch (c) {
                case '\t' -> { // Move to next cell, offset from the left border.
                    lineWidth = strtol(inString, i + 1, 3) + uX;
                    i += 3;
                }
                case '\n' -> {
                    lineWidth = uX;
                    newlinePos = -1;
                    out.append(inString, lastCopyPos, i).append('\n');
                    lastCopyPos = i + 1;
                }
                case '\f' -> i += 5; // Color tag.
                case '\r' -> { // Right-justify, offset from the right border.
                    if (!return_on_carriage)
                        return inString; // TODO(captainurist): this return is very sus.
                }
                case ' ' -> {
                    lineWidth += _font.metrics(c).width();
                    newlinePos = i;
                }
                default -> {
                    if (!_font.supports(c))
                        break;

                    LodFontMetrics metrics = _font.metrics(c);
                    if ((lineWidth + metrics.width() + metrics.leftSpacing() + metrics.rightSpacing()) < width) {
                        if (i > newlinePos)
                            lineWidth += metrics.leftSpacing();
                        lineWidth += metrics.width();
                        if (i < inString.length() - 1)
                            lineWidth += metrics.rightSpacing();
                    } else {
                        lineWidth = uX;
                        if (newlinePos >= 0) {
                            out.append(inString, lastCopyPos, newlinePos).append('\n');
                            i = newlinePos;
                            lastCopyPos = i + 1;
                        } else {
                            out.append(inString, lastCopyPos, i).append('\n');
                            lastCopyPos = i;
                            i--;
                        }
                        newlinePos = -1;
                    }
                }
            }
        }

        if (lastCopyPos < inString.length())
            out.append(inString, lastCopyPos, inString.length());

        return out.toString();
    }

    public int GetStringHeightWithSecondFont(GUIFont secondFont, String text_str, int width, int x) {
        if (text_str.isEmpty())
            return 0;

        int uAllHeght = GetHeight() - 3;
        String test_string = FitTwoFontStringInWindow(text_str, secondFont, width, x);
        for (int i = 0; i < test_string.length(); ++i) {
            switch (test_string.charAt(i)) {
                case '\n' -> uAllHeght += GetHeight() - 3;
                case '\f' -> i += 5; // Color tag.
                default -> {}
            }
        }

        return uAllHeght;
    }

    /**
     * {@code std::strtol} in base 10 over at most {@code length} characters of {@code text}, starting at
     * {@code begin}.
     */
    public static int strtol(String text, int begin, int length) {
        int end = Math.min(text.length(), begin + length);
        int i = begin;
        while (i < end && (text.charAt(i) == ' ' || (text.charAt(i) >= '\t' && text.charAt(i) <= '\r')))
            i++;
        boolean negative = false;
        if (i < end && (text.charAt(i) == '+' || text.charAt(i) == '-'))
            negative = text.charAt(i++) == '-';
        long result = 0;
        for (; i < end && text.charAt(i) >= '0' && text.charAt(i) <= '9'; i++)
            result = Math.min(result * 10 + (text.charAt(i) - '0'), Integer.MAX_VALUE + 1L);
        return (int) (negative ? -result : Math.min(result, Integer.MAX_VALUE));
    }

    private static Color parseColorTag(String text, int begin, Color defaultColor) {
        int color16 = strtol(text, begin, 5);
        if (color16 == 0) {
            return defaultColor; // Back to default color.
        } else {
            return Color.fromC16(color16);
        }
    }

    private String FitTwoFontStringInWindow(String inString, GUIFont pFontSecond, int width, int x) {
        if (inString.isEmpty())
            return "";

        GUIFont currentFont = this;
        GUIFont newlineFont = this;
        int lineWidth = x;
        int newlinePos = -1;
        int lastCopyPos = 0;
        StringBuilder out = new StringBuilder();

        for (int i = 0; i < inString.length(); i++) {
            char c = inString.charAt(i);
            switch (c) {
                case '\t' -> { // Move to next cell, offset from the left border.
                    lineWidth = strtol(inString, i + 1, 3) + x;
                    i += 3;
                }
                case '\n' -> {
                    lineWidth = x;
                    newlinePos = -1;
                    out.append(inString, lastCopyPos, i).append('\n');
                    lastCopyPos = i + 1;
                    currentFont = this;
                }
                case '\f' -> i += 5; // Color tag.
                case '\r' -> {} // Surprise! Here it's just a \r\n!
                case ' ' -> {
                    lineWidth += currentFont._font.metrics(c).width();
                    newlinePos = i;
                    newlineFont = currentFont;
                }
                case '_' -> currentFont = pFontSecond; // Use alternative font.
                default -> {
                    if (!currentFont._font.supports(c))
                        break;

                    LodFontMetrics metrics = currentFont._font.metrics(c);
                    if ((lineWidth + metrics.width() + metrics.leftSpacing() + metrics.rightSpacing()) < width) {
                        if (i > newlinePos)
                            lineWidth += metrics.leftSpacing();
                        lineWidth += metrics.width();
                        if (i < inString.length() - 1)
                            lineWidth += metrics.rightSpacing();
                    } else {
                        lineWidth = x;
                        currentFont = newlineFont;
                        if (newlinePos >= 0) {
                            out.append(inString, lastCopyPos, newlinePos).append('\n');
                            i = newlinePos;
                            lastCopyPos = i + 1;
                        } else {
                            out.append(inString, lastCopyPos, i).append('\n');
                            lastCopyPos = i;
                            i--;
                        }
                        if (currentFont == pFontSecond)
                            out.append('_');
                        newlinePos = -1;
                    }
                }
            }
        }

        if (lastCopyPos < inString.length())
            out.append(inString, lastCopyPos, inString.length());

        return out.toString();
    }

    private void DrawTextLineToBuff(Color startColor, Color shadowColor, int[] buff, int uX_buff_pos, String text,
                                    int line_width) {
        assert startColor.a() > 0;

        if (text.isEmpty())
            return;

        Color color = startColor;
        int uX_pos = uX_buff_pos;
        for (int i = 0, len = text.length(); i < len; ++i) {
            char c = (char) (text.charAt(i) & 0xFF);
            switch (c) {
                case '\n' -> {
                    return;
                }
                case '\f' -> { // Color tag.
                    color = parseColorTag(text, i + 1, startColor);
                    i += 5;
                }
                case '\t', '_' -> {} // '_' means "use alternative font".
                default -> {
                    LodFontMetrics metrics = _font.metrics(c);
                    int charWidth = metrics.width();
                    if (charWidth == 0)
                        break; // Non-supported chars have width == 0.

                    if (i > 0)
                        uX_pos += metrics.leftSpacing();

                    byte[] pCharPixels = _font.image(c).pixels();
                    DrawCharToBuff(buff, uX_pos, pCharPixels, charWidth, _font.height(), color, shadowColor,
                            line_width);
                    uX_pos += charWidth;

                    if (i < len - 1)
                        uX_pos += metrics.rightSpacing();
                }
            }
        }
    }

    private static void DrawCharToBuff(int[] draw_buff, int offset, byte[] pCharPixels, int uCharWidth,
                                       int uCharHeight, Color draw_color, Color shadowColor, int line_width) {
        assert draw_color.a() > 0;

        int pPixels = 0;
        for (int y = 0; y < uCharHeight; ++y) {
            for (int x = 0; x < uCharWidth; ++x) {
                int char_pxl = pCharPixels[pPixels++] & 0xFF;
                if (char_pxl != 0)
                    draw_buff[offset] = (char_pxl == 1 ? shadowColor : draw_color).c32();
                ++offset;
            }
            offset += line_width - uCharWidth;
        }
    }
}
