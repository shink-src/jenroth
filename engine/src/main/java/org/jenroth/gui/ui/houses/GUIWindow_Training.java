package org.jenroth.gui.ui.houses;

import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.Engine.timeUntilDawn;
import static org.jenroth.engine.Localization.localization;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.Party.restAndHeal;
import static org.jenroth.engine.graphics.LocationFunctions.uCurrentlyLoadedLevelType;
import static org.jenroth.engine.graphics.OutdoorLocation.pOutdoor;
import static org.jenroth.engine.tables.HouseTable.houseTable;
import static org.jenroth.gui.ui.UIHouses.*;
import static org.jenroth.library.color.ColorTable.colorTable;

import java.util.Arrays;
import java.util.List;

import org.jenroth.core.time.Duration;
import org.jenroth.engine.LstrId;
import org.jenroth.engine.PriceCalculator;
import org.jenroth.engine.data.HouseId;
import org.jenroth.engine.LevelType;
import org.jenroth.engine.objects.OeCharacter;
import org.jenroth.engine.objects.Skill;
import org.jenroth.engine.objects.SpeechId;
import org.jenroth.gui.DialogueId;
import org.jenroth.gui.GUIDialogues;
import org.jenroth.gui.UIMessageType;
import org.jenroth.gui.ui.GUIWindow_House;
import org.jenroth.gui.ui.HouseSoundType;
import org.jenroth.utility.IndexedArray;
import org.jenroth.utility.Segment;
import org.jenroth.utility.string.Format;

public class GUIWindow_Training extends GUIWindow_House {
    private static final IndexedArray<HouseId, Integer> trainingHallMaxLevels = IndexedArray.<HouseId, Integer>builder(
            Segment.of(HouseId.HOUSE_FIRST_TRAINING_HALL, HouseId.HOUSE_LAST_TRAINING_HALL, HouseId::of))
            .put(HouseId.HOUSE_TRAINING_HALL_EMERALD_ISLAND, 5)
            .put(HouseId.HOUSE_TRAINING_HALL_HARMONDALE, 15)
            .put(HouseId.HOUSE_TRAINING_HALL_ERATHIA, 25)
            .put(HouseId.HOUSE_TRAINING_HALL_TULAREAN_FOREST, 25)
            .put(HouseId.HOUSE_TRAINING_HALL_CELESTE, 200)
            .put(HouseId.HOUSE_TRAINING_HALL_PIT, 200)
            .put(HouseId.HOUSE_TRAINING_HALL_MOUNT_NIGHON, Integer.MAX_VALUE) // no limit
            .put(HouseId.HOUSE_TRAINING_HALL_TATALIA, 50)
            .put(HouseId.HOUSE_TRAINING_HALL_AVLEE, 50)
            .put(HouseId.HOUSE_TRAINING_HALL_STONE_CITY, 100)
            .build();

    private final int[] _charactersTrainedLevels;

    public GUIWindow_Training(HouseId houseId) {
        super(houseId);
        _charactersTrainedLevels = new int[pParty.pCharacters.length];
    }

    protected void mainDialogue() {
        if (!checkIfPlayerCanInteract()) {
            return;
        }

        OeCharacter character = pParty.activeCharacter();
        int pPrice = PriceCalculator.trainingCostForPlayer(character, houseTable.get(houseId()));
        long expForNextLevel = 1000L * character.uLevel * (character.uLevel + 1) / 2;
        String trainText;

        if (character.uLevel >= trainingHallMaxLevels.get(houseId())) {
            trainText = Format.format("{}\n \n{}", localization.str(LstrId.LSTR_WITH_YOUR_SKILLS_YOU_SHOULD_BE_WORKING),
                    localization.str(LstrId.LSTR_SORRY_BUT_WE_ARE_UNABLE_TO_TRAIN_YOU));
        } else if (character.experience < expForNextLevel) {
            trainText = localization.format(LstrId.LSTR_YOU_NEED_D_MORE_EXPERIENCE_TO_TRAIN_TO,
                    expForNextLevel - character.experience, character.uLevel + 1);
        } else {
            trainText = localization.format(LstrId.LSTR_TRAIN_TO_LEVEL_D_FOR_D_GOLD, character.uLevel + 1, pPrice);
        }

        drawOptions(List.of(trainText, localization.str(LstrId.LSTR_LEARN_SKILLS)), colorTable.Sunflower);
    }

    protected void trainDialogue() {
        OeCharacter character = pParty.activeCharacter();
        int pPrice = PriceCalculator.trainingCostForPlayer(character, houseTable.get(houseId()));
        long expForNextLevel = 1000L * character.uLevel * (character.uLevel + 1) / 2;

        if (!checkIfPlayerCanInteract()) {
            engine._messageQueue.addMessageCurrentFrame(UIMessageType.UIMSG_Escape, 1, 0);
            return;
        }

        if (character.uLevel < trainingHallMaxLevels.get(houseId()) && character.experience >= expForNextLevel) {
            if (pParty.GetGold() >= pPrice) {
                pParty.TakeGold(pPrice);
                playHouseSound(houseId(), HouseSoundType.HOUSE_SOUND_TRAINING_TRAIN);
                character.uLevel++;
                character.uSkillPoints += character.uLevel / 10 + 5;
                character.health = character.GetMaxHealth();
                character.mana = character.GetMaxMana();
                int maxLevelStepsBefore = Arrays.stream(_charactersTrainedLevels).max().getAsInt();
                _charactersTrainedLevels[pParty.activeCharacterIndex()]++;
                int maxLevelStepsAfter = Arrays.stream(_charactersTrainedLevels).max().getAsInt();
                if (maxLevelStepsAfter > maxLevelStepsBefore) {
                    Duration trainingTime = timeUntilDawn().plus(Duration.fromHours(4));
                    if (houseId().equals(HouseId.HOUSE_TRAINING_HALL_PIT)
                            || houseId().equals(HouseId.HOUSE_TRAINING_HALL_MOUNT_NIGHON)) {
                        trainingTime = trainingTime.plus(Duration.fromHours(12));
                    }
                    restAndHeal(trainingTime.plus(Duration.fromDays(7)));
                    if (uCurrentlyLoadedLevelType == LevelType.LEVEL_OUTDOOR) {
                        pOutdoor.SetFog();
                    }
                }
                character.playReaction(SpeechId.SPEECH_LEVEL_UP);

                engine._statusBar.setEvent(LstrId.LSTR_S_IS_NOW_LEVEL_LU_AND_HAS_EARNED_LU, character.name,
                        character.uLevel, character.uLevel / 10 + 5);

                engine._messageQueue.addMessageCurrentFrame(UIMessageType.UIMSG_Escape, 1, 0);
                return;
            }

            engine._statusBar.setEvent(LstrId.LSTR_YOU_DONT_HAVE_ENOUGH_GOLD);
            playHouseSound(houseId(), HouseSoundType.HOUSE_SOUND_TRAINING_NOT_ENOUGH_GOLD);
            engine._messageQueue.addMessageCurrentFrame(UIMessageType.UIMSG_Escape, 1, 0);
            return;
        }

        playHouseSound(houseId(), HouseSoundType.HOUSE_SOUND_TRAINING_CANT_TRAIN);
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
            case DIALOGUE_TRAINING_HALL_TRAIN -> trainDialogue();
            case DIALOGUE_LEARN_SKILLS -> learnSkillsDialogue(colorTable.Sunflower);
            default -> engine._messageQueue.addMessageCurrentFrame(UIMessageType.UIMSG_Escape, 1, 0);
        }
    }

    @Override
    public List<DialogueId> listDialogueOptions() {
        return switch (_currentDialogue) {
            case DIALOGUE_MAIN -> List.of(DialogueId.DIALOGUE_TRAINING_HALL_TRAIN, DialogueId.DIALOGUE_LEARN_SKILLS);
            case DIALOGUE_LEARN_SKILLS -> List.of(DialogueId.DIALOGUE_LEARN_ARMSMASTER, DialogueId.DIALOGUE_LEARN_BODYBUILDING);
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
}
