package org.jenroth.engine.evt;

import static org.jenroth.library.serialization.CaseSensitivity.CASE_SENSITIVE;

import org.jenroth.library.serialization.EnumSerializer;
import org.jenroth.utility.IntEnum;

public enum EvtOpcode implements IntEnum {
    EVENT_Invalid(0),
    EVENT_Exit(1),
    EVENT_SpeakInHouse(2),
    EVENT_PlaySound(3),
    EVENT_MouseOver(4),
    EVENT_LocationName(5),
    EVENT_MoveToMap(6),
    EVENT_OpenChest(7),
    EVENT_ShowFace(8),
    EVENT_ReceiveDamage(9),
    EVENT_SetSnow(10),
    EVENT_SetTexture(11),
    EVENT_ShowMovie(12),
    EVENT_SetSprite(13),
    EVENT_Compare(14),
    EVENT_ChangeDoorState(15),
    EVENT_Add(16),
    EVENT_Subtract(17),
    EVENT_Set(18),
    EVENT_SummonMonsters(19),

    EVENT_CastSpell(21),
    EVENT_SpeakNPC(22),
    EVENT_SetFacesBit(23),
    EVENT_ToggleActorFlag(24),
    EVENT_RandomGoTo(25),
    EVENT_InputString(26),

    EVENT_StatusText(29),
    EVENT_ShowMessage(30),
    EVENT_OnTimer(31),
    EVENT_ToggleIndoorLight(32),
    EVENT_PressAnyKey(33),
    EVENT_SummonItem(34),
    EVENT_ForPartyMember(35),
    EVENT_Jmp(36),
    EVENT_OnMapReload(37),
    EVENT_OnLongTimer(38),
    EVENT_SetNPCTopic(39),
    EVENT_MoveNPC(40),
    EVENT_GiveItem(41),
    EVENT_ChangeEvent(42),
    EVENT_CheckSkill(43),
    EVENT_OnCanShowDialogItemCmp(44),
    EVENT_EndCanShowDialogItem(45),
    EVENT_SetCanShowDialogItem(46),
    EVENT_SetNPCGroupNews(47),
    EVENT_SetActorGroup(48),
    EVENT_NPCSetItem(49),
    EVENT_SetNPCGreeting(50),
    EVENT_IsActorKilled(51),
    EVENT_CanShowTopic_IsActorKilled(52),
    EVENT_OnMapLeave(53),
    EVENT_ChangeGroup(54),
    EVENT_ChangeGroupAlly(55),
    EVENT_CheckSeason(56),
    EVENT_ToggleActorGroupFlag(57),
    EVENT_ToggleChestFlag(58),
    EVENT_CharacterAnimation(59),
    EVENT_SetActorItem(60),
    EVENT_OnDateTimer(61),
    EVENT_EnableDateTimer(62),
    EVENT_StopAnimation(63), // MM8-only.
    EVENT_CheckItemsCount(64), // MM8-only.
    EVENT_RemoveItems(65), // MM8-only.
    EVENT_SpecialJump(66), // MM8-only.
    EVENT_IsTotalBountyHuntingAwardInRange(67), // MM8-only.
    EVENT_IsNPCInParty(68); // MM8-only.

    public static final EnumSerializer<EvtOpcode> SERIALIZER =
            EnumSerializer.builder(EvtOpcode.class, CASE_SENSITIVE)
                .add(EVENT_Exit, "Exit")
                .add(EVENT_SpeakInHouse, "EnterHouse")
                .add(EVENT_PlaySound, "PlaySound")
                .add(EVENT_MouseOver, "Hint")
                .add(EVENT_LocationName, "MazeInfo")
                .add(EVENT_MoveToMap, "MoveToMap")
                .add(EVENT_OpenChest, "OpenChest")
                .add(EVENT_ShowFace, "FaceExpression")
                .add(EVENT_ReceiveDamage, "DamagePlayer")
                .add(EVENT_SetSnow, "SetSnow")
                .add(EVENT_SetTexture, "SetTexture")
                .add(EVENT_ShowMovie, "ShowMovie")
                .add(EVENT_SetSprite, "SetSprite")
                .add(EVENT_Compare, "Cmp")
                .add(EVENT_ChangeDoorState, "SetDoorState")
                .add(EVENT_Add, "Add")
                .add(EVENT_Subtract, "Subtract")
                .add(EVENT_Set, "Set")
                .add(EVENT_SummonMonsters, "SummonMonsters")
                .add(EVENT_CastSpell, "CastSpell")
                .add(EVENT_SpeakNPC, "SpeakNPC")
                .add(EVENT_SetFacesBit, "SetFacetBit")
                .add(EVENT_ToggleActorFlag, "SetMonsterBit")
                .add(EVENT_RandomGoTo, "RandomGoTo")
                .add(EVENT_InputString, "Question")
                .add(EVENT_StatusText, "StatusText")
                .add(EVENT_ShowMessage, "SetMessage")
                .add(EVENT_OnTimer, "OnTimer")
                .add(EVENT_ToggleIndoorLight, "SetLight")
                .add(EVENT_PressAnyKey, "SimpleMessage")
                .add(EVENT_SummonItem, "SummonObject")
                .add(EVENT_ForPartyMember, "ForPlayer")
                .add(EVENT_Jmp, "GoTo")
                .add(EVENT_OnMapReload, "OnLoadMap")
                .add(EVENT_OnLongTimer, "OnRefillTimer")
                .add(EVENT_SetNPCTopic, "SetNPCTopic")
                .add(EVENT_MoveNPC, "MoveNPC")
                .add(EVENT_GiveItem, "GiveItem")
                .add(EVENT_ChangeEvent, "ChangeEvent")
                .add(EVENT_CheckSkill, "CheckSkill")
                .add(EVENT_OnCanShowDialogItemCmp, "CanShowTopic.Cmp")
                .add(EVENT_EndCanShowDialogItem, "CanShowTopic.Exit")
                .add(EVENT_SetCanShowDialogItem, "CanShowTopic.Set")
                .add(EVENT_SetNPCGroupNews, "SetNPCGroupNews")
                .add(EVENT_SetActorGroup, "SetMonsterGroup")
                .add(EVENT_NPCSetItem, "SetNPCItem")
                .add(EVENT_SetNPCGreeting, "SetNPCGreeting")
                .add(EVENT_IsActorKilled, "CheckMonstersKilled")
                .add(EVENT_CanShowTopic_IsActorKilled, "CanShowTopic.CheckMonstersKilled")
                .add(EVENT_OnMapLeave, "OnLeaveMap")
                .add(EVENT_ChangeGroup, "ChangeGroupToGroup")
                .add(EVENT_ChangeGroupAlly, "ChangeGroupAlly")
                .add(EVENT_CheckSeason, "CheckSeason")
                .add(EVENT_ToggleActorGroupFlag, "SetMonGroupBit")
                .add(EVENT_ToggleChestFlag, "SetChestBit")
                .add(EVENT_CharacterAnimation, "FaceAnimation")
                .add(EVENT_SetActorItem, "SetMonsterItem")
                .add(EVENT_OnDateTimer, "OnDateTimer")
                .add(EVENT_EnableDateTimer, "EnableDateTimer")
                .add(EVENT_StopAnimation, "StopDoor") // TODO(captainurist): the two names disagree, find out which one is right.
                .add(EVENT_CheckItemsCount, "CheckItemsCount")
                .add(EVENT_RemoveItems, "RemoveItems")
                .add(EVENT_SpecialJump, "Jump")
                .add(EVENT_IsTotalBountyHuntingAwardInRange, "IsTotalBountyInRange")
                .add(EVENT_IsNPCInParty, "CanPlayerAct") // TODO(captainurist): the two names disagree, find out which one is right.
                .register();

    private final int value;

    EvtOpcode(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static EvtOpcode of(int value) {
        return IntEnum.of(EvtOpcode.class, value);
    }
}
