package org.jenroth.engine.objects;

/**
 * HP/SP regeneration from items and spell
 *
 * TODO(pskelton): maybe expand so we can handle different strength enchantments
 */
public class RegenData {
    public int hpRegen = 0; // From all sources except for regeneration buff, hp / 5 ticks.
    public int hpSpellRegen = 0; // From regeneration buff, hp / 5 ticks.
    public int spRegen = 0; // From all sources, mp / 5 ticks.

    public RegenData copy() {
        RegenData result = new RegenData();
        result.hpRegen = hpRegen;
        result.hpSpellRegen = hpSpellRegen;
        result.spRegen = spRegen;
        return result;
    }
}
