package org.jenroth.engine.objects;

import static org.jenroth.engine.random.EngineRandom.vrng;
import static org.jenroth.engine.tables.PortraitFrameTable.pPortraitFrameTable;

import org.jenroth.core.time.Duration;

public class TalkAnimation {
    private PortraitId _currentPortrait = PortraitId.PORTRAIT_INVALID;
    private Duration _currentTime = new Duration();

    private static PortraitId randomTalkPortrait() {
        return vrng.randomSample(PortraitId.PORTRAIT_TALK, PortraitId.PORTRAIT_MOUTH_OPEN_WIDE,
                PortraitId.PORTRAIT_MOUTH_OPEN_A, PortraitId.PORTRAIT_MOUTH_OPEN_O);
    }

    public void init() {
        _currentPortrait = randomTalkPortrait();
        _currentTime = new Duration();
    }

    public void update(Duration dt) {
        _currentTime = _currentTime.plus(dt);

        while (true) {
            Duration currentDuration = pPortraitFrameTable.animationDuration(_currentPortrait);
            if (_currentTime.compareTo(currentDuration) < 0)
                break;

            _currentTime = _currentTime.minus(currentDuration);
            _currentPortrait = randomTalkPortrait();
        }
    }

    public int currentFrameIndex() {
        return pPortraitFrameTable.animationFrameIndex(pPortraitFrameTable.animationId(_currentPortrait), _currentTime);
    }

    public TalkAnimation copy() {
        TalkAnimation result = new TalkAnimation();
        result._currentPortrait = _currentPortrait;
        result._currentTime = _currentTime;
        return result;
    }
}
