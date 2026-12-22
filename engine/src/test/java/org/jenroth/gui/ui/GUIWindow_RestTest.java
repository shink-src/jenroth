package org.jenroth.gui.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.jenroth.application.GameConfig;
import org.jenroth.engine.Engine;
import org.jenroth.engine.Party;
import org.jenroth.engine.Timer;
import org.jenroth.gui.UIMessageType;

class GUIWindow_RestTest {
    // Once the rest time runs out, waiting stops and healing closes the rest screen.

    private Engine savedEngine;
    private Timer savedTimer;

    @BeforeEach
    void setUp() {
        savedEngine = Engine.engine;
        savedTimer = Timer.gameTimer;
        Engine.engine = new Engine(new GameConfig());
        Timer.gameTimer = new Timer();
    }

    @AfterEach
    void tearDown() {
        Engine.engine = savedEngine;
        Timer.gameTimer = savedTimer;
        GUIWindow_Rest.currentRestType = RestType.REST_NONE;
    }

    @Test
    void finishedWaitEndsTheWait() {
        GUIWindow_Rest.currentRestType = RestType.REST_WAIT;

        Party.restOneFrame();

        assertEquals(RestType.REST_NONE, GUIWindow_Rest.currentRestType);
        assertFalse(Engine.engine._messageQueue.haveMessages());
    }

    @Test
    void finishedHealClosesTheScreen() {
        GUIWindow_Rest.currentRestType = RestType.REST_HEAL;

        Party.restOneFrame();

        assertEquals(UIMessageType.UIMSG_Escape, Engine.engine._messageQueue.popMessage().type());
    }
}
