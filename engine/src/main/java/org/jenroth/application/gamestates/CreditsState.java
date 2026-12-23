package org.jenroth.application.gamestates;

import static org.jenroth.media.audio.AudioPlayer.pAudioPlayer;

import org.jenroth.engine.data.MusicId;
import org.jenroth.gui.MenuType;
import org.jenroth.gui.ScreenType;
import org.jenroth.gui.UIMessageType;
import org.jenroth.library.fsm.FsmAction;
import org.jenroth.library.fsm.FsmState;

public final class CreditsState implements FsmState, AutoCloseable {
    private final GameStateDeps deps;
    private GameStateDeps.Window uiCredits;

    public CreditsState(GameStateDeps deps) {
        this.deps = deps;
    }

    @Override
    public FsmAction enter() {
        pAudioPlayer.musicStop();
        deps.clearMessages();

        pAudioPlayer.musicPlayTrack(MusicId.MUSIC_CREDITS);

        uiCredits = deps.createCredits();
        deps.setCurrentScreenType(ScreenType.SCREEN_CREATORS);
        deps.setCurrentMenuId(MenuType.MENU_CREDITSPROC);
        return FsmAction.none();
    }

    @Override
    public FsmAction update() {
        while (deps.haveMessages()) {
            UIMessageType messageType = deps.popMessage().type();

            if (messageType == UIMessageType.UIMSG_Escape || messageType == UIMessageType.UIMSG_CreditsFinished)
                return FsmAction.transition("back");
        }

        return FsmAction.none();
    }

    @Override
    public void exit() {
        close();

        pAudioPlayer.musicStop();
        pAudioPlayer.stopSounds();
    }

    @Override
    public void close() {
        if (uiCredits != null) {
            uiCredits.close();
            uiCredits = null;
        }
    }
}
