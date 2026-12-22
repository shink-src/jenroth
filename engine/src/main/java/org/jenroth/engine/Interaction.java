package org.jenroth.engine;

import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.graphics.IndoorLocation.pIndoor;
import static org.jenroth.engine.graphics.LocationFunctions.uCurrentlyLoadedLevelType;
import static org.jenroth.engine.graphics.OutdoorLocation.pOutdoor;
import static org.jenroth.engine.objects.Actor.pActors;
import static org.jenroth.engine.objects.LevelDecoration.pLevelDecorations;
import static org.jenroth.engine.objects.SpriteObject.pSpriteObjects;
import static org.jenroth.engine.tables.ItemTable.pItemTable;
import static org.jenroth.engine.tables.NPCStats.pNPCStats;
import static org.jenroth.library.logger.Logger.MM_WARNING;

import org.jenroth.engine.graphics.BLVFace;
import org.jenroth.engine.graphics.FaceAttribute;
import org.jenroth.engine.objects.AIState;
import org.jenroth.engine.objects.Actor;
import org.jenroth.engine.objects.ItemId;
import org.jenroth.engine.objects.ItemType;
import org.jenroth.engine.objects.LevelDecoration;
import org.jenroth.engine.objects.LevelDecorationFlag;
import org.jenroth.engine.objects.MonsterHostility;
import org.jenroth.engine.objects.SpriteObject;
import org.jenroth.gui.ScreenType;
import org.jenroth.gui.UIMessageType;

/**
 * What happens when the party interacts with the thing it points at.
 */
public final class Interaction {
    private static final InteractionDeps ENGINE_DEPS = new InteractionDeps() {};

    private Interaction() {}

    public static void ItemInteraction(int item_id) {
        ItemInteraction(item_id, ENGINE_DEPS);
    }

    static void ItemInteraction(int item_id, InteractionDeps deps) {
        SpriteObject sprite = pSpriteObjects.get(item_id);
        ItemId itemId = sprite.containing_item.itemId;
        if (pItemTable.items.get(itemId).type == ItemType.ITEM_TYPE_GOLD) {
            pParty.partyFindsGold(sprite.containing_item.goldAmount, GoldReceivePolicy.GOLD_RECEIVE_SHARE);
        } else {
            if (pParty.pPickedItem.itemId != ItemId.ITEM_NULL)
                return;

            deps.setStatusEvent(LstrId.LSTR_YOU_FOUND_AN_ITEM_S, pItemTable.items.get(itemId).unidentifiedName);

            // TODO(captainurist): #mm6 remnant. MM6 sets bits 184 and 185 when the party picks up the Devil Plans (506)
            //                     and the Dragon Claw (455), the seer's quest items. Vanilla MM7 kept the code with
            //                     MM7's items 506 and 455, while its scripts use these bits for the Harmondale raid.
            if (itemId == ItemId.ITEM_ARTIFACT_SPLITTER)
                pParty._questBits.set(QuestBit.QBIT_CASTLE_HARMONDALE_RAIDERS_KILLED);
            if (itemId == ItemId.ITEM_SPELLBOOK_REMOVE_FEAR)
                pParty._questBits.set(QuestBit.QBIT_HARMONDALE_RAIDERS_KILLED);
            if (!pParty.addItemToParty(sprite.containing_item))
                pParty.setHoldingItem(sprite.containing_item);
        }
        SpriteObject.Remove(item_id);
    }

    public static boolean CanInteractWithActor(int id) {
        Actor actor = pActors.get(id);
        return actor.GetActorsRelation(null) == MonsterHostility.HOSTILITY_FRIENDLY && actor.ActorFriend()
                && actor.CanAct();
    }

    public static void InteractWithActor(int id) {
        InteractWithActor(id, ENGINE_DEPS);
    }

    static void InteractWithActor(int id, InteractionDeps deps) {
        assert CanInteractWithActor(id);

        Actor.AI_FaceObject(id, Pid.character(0), null);
        Actor actor = pActors.get(id);
        if (actor.npcId != 0) {
            deps.addMessageCurrentFrame(UIMessageType.UIMSG_StartNPCDialogue, id, 0);
        } else if (pNPCStats.pGroups[actor.group] != 0) {
            String catchPhrase = pNPCStats.pCatchPhrases[pNPCStats.pGroups[actor.group]];
            if (!catchPhrase.isEmpty()) {
                Mm7_data.branchless_dialogue_str = catchPhrase;
                deps.startBranchlessDialogue();
            }
        }
    }

    public static void DecorationInteraction(int id, Pid pid) {
        DecorationInteraction(id, pid, ENGINE_DEPS);
    }

    static void DecorationInteraction(int id, Pid pid, InteractionDeps deps) {
        LevelDecoration decoration = pLevelDecorations.get(id);
        if (decoration.uEventID != 0) {
            deps.runMapEvent(decoration.uEventID, pid);
            decoration.uFlags = decoration.uFlags.with(LevelDecorationFlag.LEVEL_DECORATION_VISIBLE_ON_MAP);
        } else if (decoration.IsInteractive()) {
            // 380 is the MM7 dispatch base, see EVENT_ChangeEvent.
            int eventId = (engine._persistentVariables.decorVars[decoration.eventVarId] & 0xFF) + 380;
            deps.runGlobalEvent(eventId, pid);
        }
    }

    //----- (0046A334) --------------------------------------------------------
    public static void DoInteractionWithTopmostZObject(Pid pid) {
        DoInteractionWithTopmostZObject(pid, ENGINE_DEPS);
    }

    static void DoInteractionWithTopmostZObject(Pid pid, InteractionDeps deps) {
        int id = pid.id();

        // was SCREEN_BRANCHLESS_NPC_DIALOG
        if (deps.currentScreenType() != ScreenType.SCREEN_GAME)
            return;

        switch (pid.type()) {
            case OBJECT_Sprite -> { // take the item
                if (id >= pSpriteObjects.size() || pSpriteObjects.get(id).IsUnpickable()
                        || pSpriteObjects.get(id).uObjectDescID == 0)
                    return;

                ItemInteraction(id, deps);
            }
            case OBJECT_Actor -> {
                Actor actor = pActors.get(id);
                if (actor.aiState == AIState.Dying || actor.aiState == AIState.Materializing)
                    return;
                if (actor.aiState == AIState.Dead) {
                    actor.LootActor();
                } else if (CanInteractWithActor(id)) {
                    if (pParty.hasActiveCharacter())
                        InteractWithActor(id, deps);
                    else
                        deps.setStatusEvent(LstrId.LSTR_NOBODY_IS_IN_CONDITION);
                }
            }
            case OBJECT_Decoration -> {
                if (pParty.hasActiveCharacter())
                    DecorationInteraction(id, pid, deps);
                else
                    deps.setStatusEvent(LstrId.LSTR_NOBODY_IS_IN_CONDITION);
            }
            case OBJECT_Face -> {
                BLVFace face = uCurrentlyLoadedLevelType == LevelType.LEVEL_OUTDOOR
                        ? pOutdoor.faces.get(id)
                        : pIndoor.faces.get(id);

                if (!face.Clickable()) {
                    deps.statusNothingHere();
                    return;
                }
                if (face.attributes.has(FaceAttribute.FACE_EVENT_IS_HINT) || face.eventId == 0)
                    return;

                if (pParty.hasActiveCharacter())
                    deps.runMapEvent(face.eventId, pid);
                else
                    deps.setStatusEvent(LstrId.LSTR_NOBODY_IS_IN_CONDITION);
            }
            default -> MM_WARNING("Warning: Invalid ID reached!");
        }
    }
}
