package org.jenroth.engine.data;

import org.jenroth.engine.MapId;
import org.jenroth.engine.QuestBit;

public final class HouseData {
    public HouseType uType = HouseType.HOUSE_TYPE_INVALID;
    public int uAnimationID = 0;
    public String name = "";
    public String pProprieterName = "";
    public String pProprieterTitle = "";
    public short generation_interval_days = 0;
    public float fPriceMultiplier = 0; // shop price multiplier
    public float flt_24 = 0; // skills price multiplier
    public int uOpenTime = 0;
    public int uCloseTime = 0;
    public short uExitPicID = 0;
    public MapId uExitMapID = MapId.MAP_INVALID;
    public QuestBit _quest_bit = QuestBit.QBIT_INVALID;
}
