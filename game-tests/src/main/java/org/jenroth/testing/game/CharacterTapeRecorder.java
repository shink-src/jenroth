package org.jenroth.testing.game;

import static org.jenroth.engine.Party.pParty;

import java.util.function.Function;

import org.jenroth.engine.objects.Attribute;
import org.jenroth.engine.objects.CharacterBuff;
import org.jenroth.engine.objects.CharacterClass;
import org.jenroth.engine.objects.Condition;
import org.jenroth.engine.objects.ItemId;
import org.jenroth.engine.objects.OeCharacter;
import org.jenroth.engine.objects.PortraitId;
import org.jenroth.engine.objects.Skill;
import org.jenroth.engine.spells.SpellId;

/**
 * Makes tapes of character state, either of one character, or of all of them with a value per character.
 */
public final class CharacterTapeRecorder {
    private final TestController _controller;

    public CharacterTapeRecorder(TestController controller) {
        assert controller != null;
        _controller = controller;
    }

    public <T> TestTape<T> custom(int characterIndex, Function<OeCharacter, ? extends T> callback) {
        return _controller.recordTape(() -> callback.apply(pParty.pCharacters[characterIndex]));
    }

    public <T> TestTape<AccessibleVector<T>> custom(Function<OeCharacter, ? extends T> callback) {
        return _controller.recordTape(() -> {
            AccessibleVector<T> result = new AccessibleVector<>();
            for (OeCharacter character : pParty.pCharacters)
                result.add(callback.apply(character));
            return result;
        });
    }

    public TestTape<Long> experience(int characterIndex) {
        return custom(characterIndex, c -> c.experience);
    }

    public TestTape<AccessibleVector<Long>> experiences() {
        return custom(c -> c.experience);
    }

    public TestTape<PortraitId> portrait(int characterIndex) {
        return custom(characterIndex, c -> c.portrait);
    }

    public TestTape<AccessibleVector<PortraitId>> portraits() {
        return custom(c -> c.portrait);
    }

    public TestTape<Integer> face(int characterIndex) {
        return custom(characterIndex, c -> c.uCurrentFace);
    }

    public TestTape<AccessibleVector<Integer>> faces() {
        return custom(c -> c.uCurrentFace);
    }

    public TestTape<Integer> voice(int characterIndex) {
        return custom(characterIndex, c -> c.uVoiceID);
    }

    public TestTape<AccessibleVector<Integer>> voices() {
        return custom(c -> c.uVoiceID);
    }

    public TestTape<Integer> hp(int characterIndex) {
        return custom(characterIndex, c -> c.health);
    }

    public TestTape<AccessibleVector<Integer>> hps() {
        return custom(c -> c.health);
    }

    public TestTape<Integer> mp(int characterIndex) {
        return custom(characterIndex, c -> c.mana);
    }

    public TestTape<AccessibleVector<Integer>> mps() {
        return custom(c -> c.mana);
    }

    public TestTape<Integer> ac(int characterIndex) {
        return custom(characterIndex, OeCharacter::GetActualAC);
    }

    public TestTape<AccessibleVector<Integer>> acs() {
        return custom(OeCharacter::GetActualAC);
    }

    public TestTape<Integer> level(int characterIndex) {
        return custom(characterIndex, OeCharacter::GetActualLevel);
    }

    public TestTape<AccessibleVector<Integer>> levels() {
        return custom(OeCharacter::GetActualLevel);
    }

    public TestTape<Integer> skillLevel(int characterIndex, Skill skill) {
        return custom(characterIndex, c -> c.actualSkillLevel(skill));
    }

    public TestTape<AccessibleVector<Integer>> skillLevels(Skill skill) {
        return custom(c -> c.actualSkillLevel(skill));
    }

    public TestTape<Boolean> hasSkill(int characterIndex, Skill skill) {
        return custom(characterIndex, c -> c.HasSkill(skill));
    }

    public TestTape<AccessibleVector<Boolean>> haveSkills(Skill skill) {
        return custom(c -> c.HasSkill(skill));
    }

    public TestTape<Condition> condition(int characterIndex) {
        return custom(characterIndex, OeCharacter::GetMajorConditionIdx);
    }

    public TestTape<AccessibleVector<Condition>> conditions() {
        return custom(OeCharacter::GetMajorConditionIdx);
    }

    public TestTape<Boolean> hasCondition(int characterIndex, Condition condition) {
        return custom(characterIndex, c -> c.conditions.has(condition));
    }

    public TestTape<AccessibleVector<Boolean>> haveConditions(Condition condition) {
        return custom(c -> c.conditions.has(condition));
    }

    public TestTape<Integer> resistance(int characterIndex, Attribute resistance) {
        return custom(characterIndex, c -> c.GetActualResistance(resistance));
    }

    public TestTape<AccessibleVector<Integer>> resistances(Attribute resistance) {
        return custom(c -> c.GetActualResistance(resistance));
    }

    public TestTape<Integer> stat(int characterIndex, Attribute stat) {
        return custom(characterIndex, c -> c.GetActualStat(stat));
    }

    public TestTape<AccessibleVector<Integer>> stats(Attribute stat) {
        return custom(c -> c.GetActualStat(stat));
    }

    public TestTape<Boolean> hasBuff(int characterIndex, CharacterBuff buff) {
        return custom(characterIndex, c -> c.pCharacterBuffs.get(buff).Active());
    }

    public TestTape<AccessibleVector<Boolean>> haveBuffs(CharacterBuff buff) {
        return custom(c -> c.pCharacterBuffs.get(buff).Active());
    }

    public TestTape<Boolean> hasBeacon(int characterIndex, int slot) {
        return custom(characterIndex, c -> c.vBeacons[slot] != null);
    }

    public TestTape<AccessibleVector<Boolean>> haveBeacons(int slot) {
        return custom(c -> c.vBeacons[slot] != null);
    }

    public TestTape<SpellId> quickSpell(int characterIndex) {
        return custom(characterIndex, c -> c.uQuickSpell);
    }

    public TestTape<AccessibleVector<SpellId>> quickSpells() {
        return custom(c -> c.uQuickSpell);
    }

    public TestTape<Boolean> hasItem(int characterIndex, ItemId itemId) {
        return custom(characterIndex, c -> c.inventory.find(itemId).isValid());
    }

    public TestTape<AccessibleVector<Boolean>> haveItem(ItemId itemId) {
        return custom(c -> c.inventory.find(itemId).isValid());
    }

    public TestTape<CharacterClass> clazz(int characterIndex) {
        return custom(characterIndex, c -> c.classType);
    }

    public TestTape<AccessibleVector<CharacterClass>> classes() {
        return custom(c -> c.classType);
    }

    public TestTape<Boolean> isRecovering(int characterIndex) {
        return custom(characterIndex, c -> c.timeToRecovery.ticks() > 0);
    }

    public TestTape<AccessibleVector<Boolean>> areRecovering() {
        return custom(c -> c.timeToRecovery.ticks() > 0);
    }
}
