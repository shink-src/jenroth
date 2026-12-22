package org.jenroth.application.gamestates;

import static org.jenroth.media.audio.AudioPlayer.pAudioPlayer;

import org.jenroth.engine.data.MusicId;
import org.jenroth.gui.MenuType;
import org.jenroth.gui.ScreenType;
import org.jenroth.gui.UIMessageType;
import org.jenroth.library.fsm.FsmAction;
import org.jenroth.library.fsm.FsmState;

public final class CreditsState implements FsmState, AutoCloseable {
    private final GameStateDeps _deps;
    private GameStateDeps.Window _uiCredits;

    public CreditsState(GameStateDeps deps) {
        _deps = deps;
    }

    @Override
    public FsmAction enter() {
        pAudioPlayer.MusicStop();
        _deps.clearMessages();

        pAudioPlayer.MusicPlayTrack(MusicId.MUSIC_CREDITS);

        _uiCredits = _deps.createCredits();
        _deps.setCurrentScreenType(ScreenType.SCREEN_CREATORS);
        _deps.setCurrentMenuId(MenuType.MENU_CREDITSPROC);
        return FsmAction.none();
    }

    @Override
    public FsmAction update() {
        while (_deps.haveMessages()) {
            UIMessageType messageType = _deps.popMessage().type();

            if (messageType == UIMessageType.UIMSG_Escape || messageType == UIMessageType.UIMSG_CreditsFinished)
                return FsmAction.transition("back");
        }

        return FsmAction.none();
    }

    @Override
    public void exit() {
        close();

        pAudioPlayer.MusicStop();
        pAudioPlayer.stopSounds();
    }

    @Override
    public void close() {
        if (_uiCredits != null) {
            _uiCredits.close();
            _uiCredits = null;
        }
    }
}
