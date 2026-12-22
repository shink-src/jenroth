package org.jenroth.engine.graphics;

import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.engine.tables.IconFrameTable.pIconsFrameTable;
import static org.jenroth.engine.turnengine.TurnEngine.pTurnEngine;
import static org.jenroth.engine.turnengine.TurnEngineStep.TE_NONE;
import static org.jenroth.engine.turnengine.TurnEngineStep.TE_WAIT;

import org.jenroth.core.time.Duration;
import org.jenroth.engine.turnengine.TurnEngineStep;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.utility.string.Format;

public class TurnBasedOverlay {
    // Opening hand animation in vanilla was 320 ticks long (that's 2.5 seconds), but it was cut short and only the
    // first 64 ticks were displayed. We fixed it, but then the animation ended up being way too slow, thus we've
    // introduced the acceleration factor, resulting in an animation that's ~107 ticks long (5/6 of a second).
    //
    // Note that turn-based combat in vanilla starts with a 0.5s monster turn - supposedly to let the monsters end
    // their current actions. The same timer was used for this turn and for the opening hand animation, and this is why
    // the animation was cut short. We're using separate timers in OE.
    private static final int TURN_BASED_INITIAL_ACCELERATION = 3;

    public static final TurnBasedOverlay turnBasedOverlay = new TurnBasedOverlay();

    private enum TurnBasedOverlayState {
        TURN_BASED_OVERLAY_NONE, // No overlay.
        TURN_BASED_OVERLAY_INITIAL, // Initial phase - opening hand animation.
        TURN_BASED_OVERLAY_ATTACK, // Attack phase - open hand.
        TURN_BASED_OVERLAY_MOVEMENT, // Party movement - fist turning into an open hand, one finger at a time.
        TURN_BASED_OVERLAY_WAIT, // Monster turn - animated hourglass.
    }

    private TurnBasedOverlayState _state = TurnBasedOverlayState.TURN_BASED_OVERLAY_NONE;
    private Duration _currentTime = new Duration(); // Current animation progress.

    private int _initialIconId = 0; // Opening hand animation.
    private Duration _initialAnimationLength = new Duration(); // Duration of the opening hand animation.
    private int _attackIconId = 0; // Open hand.
    private final int[] _movementIconIds = new int[5]; // Fingers.
    private int _waitIconId = 0; // Hourglass animation.

    public void loadIcons() {
        _initialIconId = pIconsFrameTable.animationId("turnstart");
        _initialAnimationLength = pIconsFrameTable.animationLength(_initialIconId);
        _attackIconId = pIconsFrameTable.animationId("turnstop");
        _waitIconId = pIconsFrameTable.animationId("turnhour");

        for (int i = 0; i < _movementIconIds.length; ++i)
            _movementIconIds[i] = pIconsFrameTable.animationId(Format.format("turn{}", i));
    }

    public void reset() {
        _state = TurnBasedOverlayState.TURN_BASED_OVERLAY_NONE;
    }

    public void update(Duration dt, TurnEngineStep newStep) {
        if (newStep == TE_NONE) {
            _state = TurnBasedOverlayState.TURN_BASED_OVERLAY_NONE;
            return;
        }

        if (_state == TurnBasedOverlayState.TURN_BASED_OVERLAY_NONE) {
            assert newStep == TE_WAIT;
            _state = TurnBasedOverlayState.TURN_BASED_OVERLAY_INITIAL;
            _currentTime = new Duration();
            return;
        }

        if (_state == TurnBasedOverlayState.TURN_BASED_OVERLAY_INITIAL) {
            _currentTime = _currentTime.plus(dt.times(TURN_BASED_INITIAL_ACCELERATION));
            if (_currentTime.compareTo(_initialAnimationLength) < 0)
                return;
        }

        switch (newStep) {
            case TE_WAIT -> {
                if (_state != TurnBasedOverlayState.TURN_BASED_OVERLAY_WAIT) {
                    _currentTime = new Duration();
                } else {
                    _currentTime = _currentTime.plus(dt);
                }
                _state = TurnBasedOverlayState.TURN_BASED_OVERLAY_WAIT;
            }
            case TE_MOVEMENT -> _state = TurnBasedOverlayState.TURN_BASED_OVERLAY_MOVEMENT;
            case TE_ATTACK -> _state = TurnBasedOverlayState.TURN_BASED_OVERLAY_ATTACK;
            default -> {
                assert false;
            }
        }
    }

    //----- (00441964) --------------------------------------------------------
    public void draw() {
        if (_state == TurnBasedOverlayState.TURN_BASED_OVERLAY_NONE)
            return;

        render.DrawQuad2D(currentIcon(), new Vec2i(394, 288));
    }

    private GraphicsImage currentIcon() {
        return switch (_state) {
            case TURN_BASED_OVERLAY_NONE -> {
                assert false; // TURN_BASED_OVERLAY_NONE is expected to be checked up the stack.
                yield null;
            }
            case TURN_BASED_OVERLAY_INITIAL -> pIconsFrameTable.animationFrame(_initialIconId, _currentTime);
            case TURN_BASED_OVERLAY_ATTACK -> pIconsFrameTable.animationFrame(_attackIconId, new Duration());
            case TURN_BASED_OVERLAY_MOVEMENT -> pIconsFrameTable.animationFrame(
                    _movementIconIds[5 - pTurnEngine.uActionPointsLeft / 26], new Duration());
            case TURN_BASED_OVERLAY_WAIT -> pIconsFrameTable.animationFrame(_waitIconId, _currentTime);
        };
    }
}
