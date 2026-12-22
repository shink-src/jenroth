package org.jenroth.engine.tables;

import static org.jenroth.engine.data.FrameFlag.FRAME_HAS_MORE;

import java.util.ArrayList;
import java.util.List;

import org.jenroth.core.time.Duration;
import org.jenroth.engine.data.PortraitFrameData;
import org.jenroth.engine.objects.PortraitId;

public final class PortraitFrameTable {
    public static PortraitFrameTable pPortraitFrameTable = null;

    public List<PortraitFrameData> pFrames = new ArrayList<>();

    //----- (00494AED) --------------------------------------------------------
    public int animationId(PortraitId portrait) {
        for (int i = 0; i < pFrames.size(); i++)
            if (pFrames.get(i).portrait == portrait)
                return i;
        return 0;
    }

    public Duration animationDuration(PortraitId portrait) {
        int index = animationId(portrait);
        if (index == 0)
            return Duration.fromTicks(0);
        return pFrames.get(index).animationLength;
    }

    //----- (00494B10) --------------------------------------------------------
    public int animationFrameIndex(int animationId, Duration frameTime) {
        if (pFrames.get(animationId).flags.has(FRAME_HAS_MORE) && pFrames.get(animationId).animationLength.isNonZero()) {
            // Processing animated character expressions - e.g., PORTRAIT_YES & PORTRAIT_NO.
            Duration time = frameTime.mod(pFrames.get(animationId).animationLength);

            while (true) {
                Duration frameLength = pFrames.get(animationId).frameLength;
                if (time.compareTo(frameLength) < 0)
                    break;
                time = time.minus(frameLength);
                ++animationId;
                assert pFrames.get(animationId).portrait == PortraitId.PORTRAIT_INVALID; // Shouldn't jump into another portrait.
            }
        }
        return pFrames.get(animationId).textureIndex;
    }
}
