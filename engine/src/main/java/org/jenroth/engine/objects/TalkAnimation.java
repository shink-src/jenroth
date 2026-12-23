package org.jenroth.engine.objects;

import static org.jenroth.engine.random.EngineRandom.vrng;
import static org.jenroth.engine.tables.PortraitFrameTable.pPortraitFrameTable;

import org.jenroth.core.time.Duration;

public class TalkAnimation {
    private PortraitId currentPortrait = PortraitId.PORTRAIT_INVALID;
    private Duration currentTime = new Duration();

    private static PortraitId randomTalkPortrait() {
        return vrng.randomSample(PortraitId.PORTRAIT_TALK, PortraitId.PORTRAIT_MOUTH_OPEN_WIDE,
                PortraitId.PORTRAIT_MOUTH_OPEN_A, PortraitId.PORTRAIT_MOUTH_OPEN_O);
    }

    public void init() {
        currentPortrait = randomTalkPortrait();
        currentTime = new Duration();
    }

    public void update(Duration dt) {
        currentTime = currentTime.plus(dt);

        while (true) {
            Duration currentDuration = pPortraitFrameTable.animationDuration(currentPortrait);
            if (currentTime.compareTo(currentDuration) < 0)
                break;

            currentTime = currentTime.minus(currentDuration);
            currentPortrait = randomTalkPortrait();
        }
    }

    public int currentFrameIndex() {
        return pPortraitFrameTable.animationFrameIndex(pPortraitFrameTable.animationId(currentPortrait), currentTime);
    }

    public TalkAnimation copy() {
        TalkAnimation result = new TalkAnimation();
        result.currentPortrait = currentPortrait;
        result.currentTime = currentTime;
        return result;
    }
}
