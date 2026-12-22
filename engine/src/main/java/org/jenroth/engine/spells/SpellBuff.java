package org.jenroth.engine.spells;

import org.jenroth.core.time.Time;
import org.jenroth.engine.objects.Mastery;

// TODO(pskelton): style
public class SpellBuff {
    public Time expireTime = new Time();
    public int power = 0; // Spell power, semantics are spell-specific.
    public Mastery skillMastery = Mastery.MASTERY_NONE;
    public int overlayId = 0;
    public int caster = -1; // -1 when the buff came from a potion or an npc.
    public boolean isGM = false; // Buff was casted at grandmaster mastery

    /**
     * TODO(pskelton): check for inconsistent use of caster
     * caster is the 0-based party character index, or -1 for an external source like a potion or an npc
     */
    //----- (004584E0) --------------------------------------------------------
    public boolean Apply(Time time, Mastery uSkillMastery, int uPower, int uOverlayID, int caster) {
        // For bug catching
        assert uSkillMastery.compareTo(Mastery.MASTERY_NOVICE) >= 0
                && uSkillMastery.compareTo(Mastery.MASTERY_GRANDMASTER) <= 0;

        if (Active() && time.compareTo(this.expireTime) < 0)
            return false;

        this.skillMastery = uSkillMastery;
        this.power = uPower & 0xffff;
        this.expireTime = time;
        this.overlayId = uOverlayID & 0xffff;
        this.caster = caster;

        return true;
    }

    //----- (00458585) --------------------------------------------------------
    public void Reset() {
        skillMastery = Mastery.MASTERY_NONE;
        power = 0;
        expireTime = new Time();
        caster = -1;
        isGM = false;
        overlayId = 0;
    }

    //----- (004585CA) --------------------------------------------------------
    public boolean isExpired(Time now) {
        return Active() && expireTime.compareTo(now) < 0;
    }

    /**
     * @return                          Whether the buff is applied. A buff stays applied after it runs out, until
     *                                  it's reset.
     */
    //----- (0042EB31) --------------------------------------------------------
    public boolean Active() {
        return expireTime.isValid();
    }

    public Time GetExpireTime() {
        return expireTime;
    }

    public SpellBuff copy() {
        SpellBuff result = new SpellBuff();
        result.expireTime = expireTime;
        result.power = power;
        result.skillMastery = skillMastery;
        result.overlayId = overlayId;
        result.caster = caster;
        result.isGM = isGM;
        return result;
    }
}
