package org.jenroth.application.gamestates;

import org.jenroth.library.fsm.Fsm;
import org.jenroth.library.fsm.FsmBuilder;

public final class GameFsmBuilder {
    private GameFsmBuilder() {}

    public static Fsm buildFsm(String startingState) {
        return buildFsm(startingState, new GameStateDeps() {});
    }

    public static Fsm buildFsm(String startingState, GameStateDeps deps) {
        FsmBuilder fsmBuilder = new FsmBuilder();
        buildIntroVideoSequence(fsmBuilder, deps);
        buildMainMenu(fsmBuilder, deps);
        return fsmBuilder.build(startingState);
    }

    private static void buildIntroVideoSequence(FsmBuilder builder, GameStateDeps deps) {
        builder
            .state("Start", new StartState())
                .on("proceed").jumpTo("3DOVideo")

            .state("3DOVideo", new VideoState(deps, VideoState.Type.VIDEO_LOGO, "3dologo"))
                .on("videoEnd").jumpTo("NWCVideo")

            .state("NWCVideo", new VideoState(deps, VideoState.Type.VIDEO_LOGO, "new world logo"))
                .on("videoEnd").jumpTo("JVCVideo")

            .state("JVCVideo", new VideoState(deps, VideoState.Type.VIDEO_LOGO, "jvc"))
                .on("videoEnd").jumpTo("IntroVideo")

            .state("IntroVideo", new VideoState(deps, VideoState.Type.VIDEO_INTRO, "Intro"))
                .on("videoEnd").jumpTo("LoadStep2")

            .state("LoadStep2", new LoadStep2State(deps))
                .on("done").jumpTo("MainMenu");
    }

    private static void buildMainMenu(FsmBuilder builder, GameStateDeps deps) {
        builder
            .state("MainMenu", new MainMenuState(deps))
                .on("newGame").exitFsm()
                .on("loadGame").jumpTo("LoadSlot")
                .on("quickLoadGame").exitFsm()
                .on("credits").jumpTo("Credits")
                .on("exitGame").exitFsm()

            .state("LoadSlot", new LoadSlotState(deps))
                .on("slotConfirmed").exitFsm()
                .on("back").jumpTo("MainMenu")

            .state("Credits", new CreditsState(deps))
                .on("back").jumpTo("MainMenu");
    }
}
