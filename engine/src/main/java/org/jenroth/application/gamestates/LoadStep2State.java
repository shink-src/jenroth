package org.jenroth.application.gamestates;

import static org.jenroth.engine.AssetsManager.assets;
import static org.jenroth.engine.EngineGlobals.engineFlags;
import static org.jenroth.engine.graphics.renderer.Renderer.render;

import org.jenroth.engine.EngineFlag;
import org.jenroth.engine.graphics.GraphicsImage;
import org.jenroth.library.fsm.FsmAction;
import org.jenroth.library.fsm.FsmState;
import org.jenroth.library.geometry.Vec2i;

public final class LoadStep2State implements FsmState {
    private final GameStateDeps _deps;
    private GraphicsImage _fullscreenTexture;
    private boolean _isFirstPass = false;

    public LoadStep2State(GameStateDeps deps) {
        _deps = deps;
    }

    @Override
    public FsmAction enter() {
        // TODO(Gerark) This specific value ENGINE_ESCAPE_ENABLED is checked only in UIPartyCreation.
        // So, this assignment might be removed after the Party Creation becomes part of the FSM
        engineFlags = engineFlags.with(EngineFlag.ENGINE_ESCAPE_ENABLED);

        _fullscreenTexture = assets.getIcon("mm6title.pcx");
        _isFirstPass = true;
        return FsmAction.none();
    }

    @Override
    public FsmAction update() {
        // Not exactly the best approach but still better than calling Begin/Present directly here
        // We resolve this state in 2 frames. The first pass is drawing the main bkg texture and the copyrights
        // The second pass perform the loading part.
        if (_isFirstPass) {
            render.DrawQuad2D(_fullscreenTexture, new Vec2i(0, 0));
            _deps.drawMM7CopyrightWindow();
            _isFirstPass = false;
        } else {
            _deps.secondaryInitialization();
            _deps.FinalInitialization();
            return FsmAction.transition("done");
        }
        return FsmAction.none();
    }

    @Override
    public void exit() {
        assets.evict(_fullscreenTexture);
        _fullscreenTexture = null;
        _isFirstPass = false;
    }
}
