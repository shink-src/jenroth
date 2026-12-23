package org.jenroth.engine.objects;

import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.tables.NPCStats.pNPCStats;

import org.jenroth.engine.tables.NPCData;
import org.jenroth.engine.tables.NPCSacrificeStatus;

public class FlatHirelings {
    /** Hireling / follower NPC ids.
     * If 0 or 1, then it's an index into {@code pParty->pHirelings}.
     * If 2 or more, then you have to subtract 2 to get an index into {@code pNPCStats->pNewNPCData}. */
    private final byte[] ids = new byte[1024];

    /** Number of valid ids in the array above. */
    private int count = 0;

    /**
     * Populates this structure.
     */
    public void prepare() {
        count = 0;

        for (int i = 0; i < 2; ++i)
            if (!pParty.pHirelings[i].name.isEmpty())
                ids[count++] = (byte) i;

        for (int i = 0; i < pNPCStats.uNumNewNPCs; ++i) {
            NPCData npc = pNPCStats.pNPCData[i];
            if (npc.hired()) {
                assert !npc.name.isEmpty(); // Important for the checks below.

                if (!npc.name.equals(pParty.pHirelings[0].name) && !npc.name.equals(pParty.pHirelings[1].name)) {
                    assert i + 2 < 256; // Won't fit into uint8_t otherwise.
                    ids[count++] = (byte) (i + 2);
                }
            }
        }
    }

    /**
     * @return                          Total number of hirelings in this structure.
     */
    public int size() {
        return count;
    }

    /**
     * @param index                     Hireling index.
     * @return                          Whether a hireling is actually a follower (doesn't count towards the total
     *                                  hireling count, e.g. Margaret the guide on Emerald island).
     */
    public boolean isFollower(int index) {
        assert index < count;

        return ids[index] >= 2;
    }

    /**
     * @param index                     Hireling index.
     * @return                          Associated {@code NPCData}.
     */
    public NPCData get(int index) {
        assert index < count;

        int id = ids[index] & 0xFF;

        if (id < 2) {
            return pParty.pHirelings[id];
        } else {
            return pNPCStats.pNPCData[id - 2];
        }
    }

    /**
     * @param index                     Hireling index.
     * @return                          Associated {@code NPCDarkSacrificeStatus}. Returns null for followers.
     */
    public NPCSacrificeStatus getSacrificeStatus(int index) {
        assert index < count;

        int id = ids[index] & 0xFF;
        if (id < 2) {
            return pParty.pHirelingsSacrifice[id];
        } else {
            return null;
        }
    }
}
