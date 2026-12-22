package org.jenroth.scripting;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;
import org.jenroth.application.GameConfig;
import org.jenroth.gui.overlay.OverlaySystem;
import org.jenroth.media.RecordingRenderer;

import imgui.ImGui;
import imgui.ImGuiIO;
import imgui.flag.ImGuiConfigFlags;
import imgui.flag.ImGuiKey;
import imgui.type.ImInt;

class ImGuiBindingsTest {
    /** A headless ImGui context, its frames are never rendered. */
    private static final class ImGuiFrames implements AutoCloseable {
        ImGuiFrames() {
            ImGui.createContext();
            ImGuiIO io = ImGui.getIO();
            io.setIniFilename(null);
            io.addConfigFlags(ImGuiConfigFlags.NavEnableKeyboard);
            io.setDisplaySize(800, 600);
            io.setDeltaTime(0.1f);
            io.getFonts().getTexDataAsRGBA32(new ImInt(), new ImInt());
        }

        void frame(Runnable contents) {
            ImGui.newFrame();
            contents.run();
            ImGui.endFrame();
        }

        @Override
        public void close() {
            ImGui.destroyContext();
        }
    }

    private static ScriptingFixture fixtureWithImGui() {
        ScriptingFixture fixture = ScriptingFixture.shipped();
        fixture.scripting.addBindings("config", new ConfigBindings(new GameConfig()));
        fixture.scripting.addBindings("game", new GameBindings());
        fixture.scripting.addBindings("log", new LoggerBindings());
        fixture.scripting.addBindings("overlay",
                new OverlayBindings(new OverlaySystem(new RecordingRenderer(), fixture.application)));
        fixture.scripting.addBindings("platform", new PlatformBindings(fixture.application));
        fixture.run("imgui = require('bindings.overlay').imgui");
        return fixture;
    }

    @Test
    public void comboItemsEndAtTheFirstEmptyOne() {
        assertArrayEquals(new String[] {"a", "b"}, ImGuiBindings.comboItems("a\0b\0".getBytes(StandardCharsets.UTF_8)));
        assertArrayEquals(new String[] {"a"}, ImGuiBindings.comboItems("a\0\0b".getBytes(StandardCharsets.UTF_8)));
        assertArrayEquals(new String[] {}, ImGuiBindings.comboItems(new byte[0]));
    }

    @Test
    public void enumsAreReadOnly() {
        try (ScriptingFixture fixture = fixtureWithImGui()) {
            assertEquals("false", fixture.eval("pcall(function () imgui.ImGuiCol.Text = 1 end)"));
            assertEquals(String.valueOf(ImGuiKey.UpArrow), fixture.eval("imgui.ImGuiKey.UpArrow"));
        }
    }

    @Test
    public void debugConsoleRunsAndRecallsHistory() {
        try (ScriptingFixture fixture = fixtureWithImGui(); ImGuiFrames imgui = new ImGuiFrames()) {
            fixture.run("""
                    require "core.error"
                    require("dev.commands.game_commands").registerGameCommands()
                    Console = require "console"
                    Overlay = require "dev.console_overlay"
                    Overlay.init()
                    Console.autoMinimize = false
                    Console:send("help")
                    """);
            for (int i = 0; i < 3; i++)
                imgui.frame(() -> fixture.run("Overlay.update()"));
            assertEquals("3", fixture.eval("#Console.messages"));

            // The input field gets the focus, then the up arrow replaces its text with the previous command.
            String draw = "Console.text = imgui.inputTextWithHint('##Input', '', Console.text, "
                    + "imgui.ImGuiInputTextFlags.CallbackHistory, function (event, step) "
                    + "Console:navigateHistory(step) return Console.text end)";
            imgui.frame(() -> fixture.run("imgui.beginWindow('test') imgui.setKeyboardFocusHere(0) " + draw
                    + " imgui.endWindow()"));
            imgui.frame(() -> fixture.run("imgui.beginWindow('test') " + draw + " imgui.endWindow()"));
            ImGui.getIO().addKeyEvent(ImGuiKey.UpArrow, true);
            imgui.frame(() -> fixture.run("imgui.beginWindow('test') " + draw + " imgui.endWindow()"));

            assertEquals("help", fixture.eval("Console.text"));
        }
    }

    @Test
    public void widgetsRun() {
        try (ScriptingFixture fixture = fixtureWithImGui(); ImGuiFrames imgui = new ImGuiFrames()) {
            imgui.frame(() -> fixture.run("""
                    imgui.showDemoWindow()
                    imgui.setNextWindowPos(0, 0, imgui.ImGuiCond.Always)
                    imgui.setNextWindowSize(400, 500)
                    imgui.setNextWindowSizeConstraints(10, 10, 500, 500)
                    shown, opened = imgui.beginWindow("widgets", true, imgui.ImGuiWindowFlags.MenuBar)
                    if imgui.beginMenuBar() then
                        if imgui.beginMenu("menu", true) then
                            imgui.menuItem("item", true)
                            imgui.endMenu()
                        end
                        imgui.endMenuBar()
                    end
                    width, height = imgui.getWindowSize()
                    hovered = imgui.isWindowHovered(imgui.ImGuiHoveredFlags.None)
                    imgui.textUnformatted("%s")
                    imgui.text("100%")
                    imgui.textWrapped("wrapped")
                    clicked = imgui.button("button")
                    imgui.sameLine()
                    imgui.button("sized", 50, 20)
                    checked, pressed = imgui.checkbox("checkbox", true)
                    changed, selected = imgui.combo("combo", 2, "a\\0b\\0")
                    imgui.alignTextToFramePadding()
                    imgui.separator()
                    imgui.dummy(10, 10)
                    imgui.isMouseHoveringRect(0, 0, 10, 10)
                    imgui.isItemFocused()
                    frameHeight = imgui.getFrameHeightWithSpacing()
                    imgui.pushStyleColor(imgui.ImGuiCol.Text, 1, 0, 0, 1)
                    imgui.popStyleColor()
                    imgui.beginChild("child", 0, 100, true, imgui.ImGuiWindowFlags.None)
                    imgui.setScrollHereY(1.0)
                    imgui.endChild()
                    imgui.beginTable("table", 2)
                    imgui.tableNextRow()
                    imgui.tableSetColumnIndex(1)
                    columns = imgui.tableGetColumnCount()
                    imgui.endTable()
                    imgui.endWindow()
                    """));

            assertEquals("true true 400 500", fixture.eval("tostring(shown) .. ' ' .. tostring(opened) .. ' ' .. "
                    + "width .. ' ' .. height"));
            assertEquals("true false 2", fixture.eval("tostring(checked) .. ' ' .. tostring(changed) .. ' ' .. "
                    + "selected"));
            assertEquals("2", fixture.eval("columns"));
        }
    }
}
