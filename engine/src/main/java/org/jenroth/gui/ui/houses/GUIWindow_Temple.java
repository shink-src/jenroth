package org.jenroth.gui.ui.houses;

import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.Localization.localization;
import static org.jenroth.engine.Party.pParty;import static org.jenroth.engine.graphics.LocationFunctions.currentLocationInfo;
import static org.jenroth.engine.spells.CastSpellInfo.pushTempleSpell;
import static org.jenroth.engine.tables.HouseTable.houseTable;
import static org.jenroth.gui.ui.UIHouses.*;
import static org.jenroth.library.color.ColorTable.colorTable;
import static org.jenroth.media.audio.AudioPlayer.pAudioPlayer;

import java.util.List;

import org.jenroth.core.time.Duration;
import org.jenroth.engine.LocationInfo;
import org.jenroth.engine.LstrId;
import org.jenroth.engine.PriceCalculator;
import org.jenroth.engine.data.HouseId;
import org.jenroth.engine.data.SoundId;
import org.jenroth.engine.objects.CharacterClass;
import org.jenroth.engine.objects.CharacterEnumFunctions;
import org.jenroth.engine.objects.Condition;
import org.jenroth.engine.objects.OeCharacter;
import org.jenroth.engine.objects.Skill;
import org.jenroth.engine.objects.SpeechId;
import org.jenroth.engine.spells.SpellId;
import org.jenroth.gui.DialogueId;
import org.jenroth.gui.GUIDialogues;
import org.jenroth.gui.UIMessageType;
import org.jenroth.gui.ui.GUIWindow_House;
import org.jenroth.gui.ui.HouseSoundType;
import org.jenroth.utility.string.Format;

public class GUIWindow_Temple extends GUIWindow_House {
    private final int[] _templeSpellCounter;

    public GUIWindow_Temple(HouseId houseId) {
        super(houseId);
        _templeSpellCounter = new int[pParty.pCharacters.length];
    }

    protected void mainDialogue() {
        if (!checkIfPlayerCanInteract()) {
            return;
        }

        int pPrice = PriceCalculator.templeHealingCostForPlayer(pParty.activeCharacter(), houseTable.get(houseId()).fPriceMultiplier);
        String healText = isPlayerHealableByTemple(pParty.activeCharacter())
                ? Format.format("{} {} {}", localization.str(LstrId.LSTR_HEAL), pPrice, localization.str(LstrId.LSTR_GOLD))
                : "";

        drawOptions(List.of(healText, localization.str(LstrId.LSTR_DONATE), localization.str(LstrId.LSTR_LEARN_SKILLS)),
                colorTable.PaleCanary);
    }

    protected void healDialogue() {
        OeCharacter character = pParty.activeCharacter();
        if (!isPlayerHealableByTemple(character)) {
            return;
        }

        int price = PriceCalculator.templeHealingCostForPlayer(character, houseTable.get(houseId()).fPriceMultiplier);
        if (pParty.GetGold() < price) {
            engine._statusBar.setEvent(LstrId.LSTR_YOU_DONT_HAVE_ENOUGH_GOLD);
            playHouseSound(houseId(), HouseSoundType.HOUSE_SOUND_GENERAL_NOT_ENOUGH_GOLD);
            engine._messageQueue.addMessageCurrentFrame(UIMessageType.UIMSG_Escape, 1, 0);
            return;
        }

        boolean keepZombie = isEvil() && character.IsZombie(); // Evil temples don't cure zombies.
        boolean makeZombie = isEvil() && !keepZombie && character.classType != CharacterClass.CLASS_LICH
                && character.conditions.hasAny(Condition.CONDITION_ERADICATED, Condition.CONDITION_PETRIFIED, Condition.CONDITION_DEAD);

        for (Condition condition : CharacterEnumFunctions.allConditions()) {
            if (condition != Condition.CONDITION_ZOMBIE || !keepZombie) {
                character.resetCondition(condition);
            }
        }
        if (makeZombie) {
            character.SetCondition(Condition.CONDITION_ZOMBIE, 0);
        }

        pParty.TakeGold(price);
        character.health = character.GetMaxHealth();
        character.mana = character.GetMaxMana();
        pAudioPlayer.playExclusiveSound(SoundId.SOUND_heal);
        character.playReaction(SpeechId.SPEECH_TEMPLE_HEAL);
        engine._messageQueue.addMessageCurrentFrame(UIMessageType.UIMSG_Escape, 1, 0);
    }

    protected void donateDialogue() {
        int price = (int) houseTable.get(houseId()).fPriceMultiplier;
        if (pParty.GetGold() >= price) {
            pParty.TakeGold(price);
            LocationInfo ddm = currentLocationInfo();

            if (ddm.reputation > -5) {
                ddm.reputation -= 1;
            }

            int day = pParty.uCurrentDayOfMonth % 7;
            int counter = _templeSpellCounter[pParty.activeCharacterIndex()] % 7;

            if (counter == day) {
                if (ddm.reputation <= -5) {
                    pushTempleSpell(SpellId.SPELL_AIR_WIZARD_EYE);
                }
                if (ddm.reputation <= -10) {
                    pushTempleSpell(SpellId.SPELL_SPIRIT_PRESERVATION);
                }
                if (ddm.reputation <= -15) {
                    pushTempleSpell(SpellId.SPELL_BODY_PROTECTION_FROM_MAGIC);
                }
                if (ddm.reputation <= -20) {
                    pushTempleSpell(SpellId.SPELL_LIGHT_HOUR_OF_POWER);
                }
                if (ddm.reputation <= -25) {
                    pushTempleSpell(SpellId.SPELL_LIGHT_DAY_OF_PROTECTION);
                }
            }
            _templeSpellCounter[pParty.activeCharacterIndex()]++;

            pParty.activeCharacter().playReaction(SpeechId.SPEECH_TEMPLE_DONATE);
            engine._statusBar.setEvent(LstrId.LSTR_THANK_YOU);
        } else {
            engine._statusBar.setEvent(LstrId.LSTR_YOU_DONT_HAVE_ENOUGH_GOLD);
            playHouseSound(houseId(), HouseSoundType.HOUSE_SOUND_GENERAL_NOT_ENOUGH_GOLD);
        }
        engine._messageQueue.addMessageCurrentFrame(UIMessageType.UIMSG_Escape, 1, 0);
    }

    @Override
    public void houseDialogueOptionSelected(DialogueId option) {
        _currentDialogue = option;
        if (GUIDialogues.IsSkillLearningDialogue(option)) {
            learnSelectedSkill(GUIDialogues.GetLearningDialogueSkill(option));
        }
    }

    @Override
    public void houseSpecificDialogue() {
        // TODO(pskelton): check this behaviour
        if (!pParty.hasActiveCharacter()) { // avoid nzi
            pParty.setActiveToFirstCanAct();
        }

        switch (_currentDialogue) {
            case DIALOGUE_MAIN -> mainDialogue();
            case DIALOGUE_TEMPLE_HEAL -> healDialogue();
            case DIALOGUE_TEMPLE_DONATE -> donateDialogue();
            case DIALOGUE_LEARN_SKILLS -> learnSkillsDialogue(colorTable.PaleCanary);
            default -> engine._messageQueue.addMessageCurrentFrame(UIMessageType.UIMSG_Escape, 1, 0);
        }
    }

    @Override
    public List<DialogueId> listDialogueOptions() {
        return switch (_currentDialogue) {
            case DIALOGUE_MAIN -> List.of(DialogueId.DIALOGUE_TEMPLE_HEAL, DialogueId.DIALOGUE_TEMPLE_DONATE,
                    DialogueId.DIALOGUE_LEARN_SKILLS);
            case DIALOGUE_LEARN_SKILLS -> List.of(DialogueId.DIALOGUE_LEARN_UNARMED, DialogueId.DIALOGUE_LEARN_DODGE,
                    DialogueId.DIALOGUE_LEARN_MERCHANT);
            default -> List.of();
        };
    }

    @Override
    public void updateDialogueOnEscape() {
        if (GUIDialogues.IsSkillLearningDialogue(_currentDialogue)) {
            _currentDialogue = DialogueId.DIALOGUE_LEARN_SKILLS;
            return;
        }
        if (_currentDialogue == DialogueId.DIALOGUE_MAIN) {
            _currentDialogue = DialogueId.DIALOGUE_NULL;
            return;
        }
        _currentDialogue = DialogueId.DIALOGUE_MAIN;
    }

    @Override
    public void playHouseGoodbyeSpeech() {
        playHouseSound(houseId(), HouseSoundType.HOUSE_SOUND_TEMPLE_GOODBYE);
    }

    private boolean isPlayerHealableByTemple(OeCharacter character) {
        if (character.health >= character.GetMaxHealth() && character.mana >= character.GetMaxMana()
                && character.GetMajorConditionIdx() == Condition.CONDITION_GOOD) {
            return false;
        }
        if (character.GetMajorConditionIdx() == Condition.CONDITION_ZOMBIE) {
            return !isEvil();
        }
        return true;
    }

    private boolean isEvil() {
        HouseId id = houseId();
        return id.equals(HouseId.HOUSE_TEMPLE_DEYJA) || id.equals(HouseId.HOUSE_TEMPLE_PIT)
                || id.equals(HouseId.HOUSE_TEMPLE_MOUNT_NIGHON);
    }
}
