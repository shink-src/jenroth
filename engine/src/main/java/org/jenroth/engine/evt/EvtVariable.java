package org.jenroth.engine.evt;

import static org.jenroth.library.serialization.CaseSensitivity.CASE_SENSITIVE;

import org.jenroth.library.serialization.EnumSerializer;
import org.jenroth.utility.IntEnum;

public enum EvtVariable implements IntEnum {
    VAR_Sex(1),
    VAR_Class(2),
    VAR_CurrentHP(3),
    VAR_MaxHP(4), // TODO(captainurist): rename to VAR_FullHP, compare checks that HP is full and set heals to full.
    VAR_CurrentSP(5),
    VAR_MaxSP(6), // TODO(captainurist): rename to VAR_FullSP, compare checks that SP is full and set restores it.
    VAR_ActualAC(7),
    VAR_ACModifier(8),
    VAR_BaseLevel(9),
    VAR_LevelModifier(10),
    VAR_Age(11),
    VAR_Award(12),
    VAR_Experience(13),
    VAR_Race(14),
    VAR_QBits_QuestsDone(16),
    VAR_PlayerItemInHands(17),
    VAR_Hour(18),
    VAR_DayOfYear(19),
    VAR_DayOfWeek(20),
    VAR_FixedGold(21),
    VAR_RandomGold(22),
    VAR_FixedFood(23),
    VAR_RandomFood(24),
    VAR_MightBonus(25),
    VAR_IntellectBonus(26),
    VAR_PersonalityBonus(27),
    VAR_EnduranceBonus(28),
    VAR_SpeedBonus(29),
    VAR_AccuracyBonus(30),
    VAR_LuckBonus(31),
    VAR_BaseMight(32),
    VAR_BaseIntellect(33),
    VAR_BasePersonality(34),
    VAR_BaseEndurance(35),
    VAR_BaseSpeed(36),
    VAR_BaseAccuracy(37),
    VAR_BaseLuck(38),
    VAR_ActualMight(39),
    VAR_ActualIntellect(40),
    VAR_ActualPersonality(41),
    VAR_ActualEndurance(42),
    VAR_ActualSpeed(43),
    VAR_ActualAccuracy(44),
    VAR_ActualLuck(45),
    VAR_FireResistance(46),
    VAR_AirResistance(47),
    VAR_WaterResistance(48),
    VAR_EarthResistance(49),
    VAR_SpiritResistance(50),
    VAR_MindResistance(51),
    VAR_BodyResistance(52),
    VAR_LightResistance(53),
    VAR_DarkResistance(54),
    VAR_PhysicalResistance(55),
    VAR_MagicResistance(56),
    VAR_FireResistanceBonus(57),
    VAR_AirResistanceBonus(58),
    VAR_WaterResistanceBonus(59),
    VAR_EarthResistanceBonus(60),
    VAR_SpiritResistanceBonus(61),
    VAR_MindResistanceBonus(62),
    VAR_BodyResistanceBonus(63),
    VAR_LightResistanceBonus(64),
    VAR_DarkResistanceBonus(65),
    VAR_PhysicalResistanceBonus(66),
    VAR_MagicResistanceBonus(67),
    VAR_StaffSkill(68),
    VAR_SwordSkill(69),
    VAR_DaggerSkill(70),
    VAR_AxeSkill(71),
    VAR_SpearSkill(72),
    VAR_BowSkill(73),
    VAR_MaceSkill(74),
    VAR_BlasterSkill(75),
    VAR_ShieldSkill(76),
    VAR_LeatherSkill(77),
    VAR_SkillChain(78),
    VAR_PlateSkill(79),
    VAR_FireSkill(80),
    VAR_AirSkill(81),
    VAR_WaterSkill(82),
    VAR_EarthSkill(83),
    VAR_SpiritSkill(84),
    VAR_MindSkill(85),
    VAR_BodySkill(86),
    VAR_LightSkill(87),
    VAR_DarkSkill(88),
    VAR_IdentifyItemSkill(89),
    VAR_MerchantSkill(90),
    VAR_RepairSkill(91),
    VAR_BodybuildingSkill(92),
    VAR_MeditationSkill(93),
    VAR_PerceptionSkill(94),
    VAR_DiplomacySkill(95),
    VAR_ThieverySkill(96),
    VAR_DisarmTrapSkill(97),
    VAR_DodgeSkill(98),
    VAR_UnarmedSkill(99),
    VAR_IdentifyMonsterSkill(100),
    VAR_ArmsmasterSkill(101),
    VAR_StealingSkill(102),
    VAR_AlchemySkill(103),
    VAR_LearningSkill(104),
    VAR_Cursed(105),
    VAR_Weak(106),
    VAR_Asleep(107),
    VAR_Afraid(108),
    VAR_Drunk(109),
    VAR_Insane(110),
    VAR_PoisonedGreen(111),
    VAR_DiseasedGreen(112),
    VAR_PoisonedYellow(113),
    VAR_DiseasedYellow(114),
    VAR_PoisonedRed(115),
    VAR_DiseasedRed(116),
    VAR_Paralyzed(117),
    VAR_Unconsious(118),
    VAR_Dead(119),
    VAR_Stoned(120),
    VAR_Eradicated(121),
    VAR_MajorCondition(122),
    VAR_MapPersistentVariable_0(123),
    VAR_MapPersistentVariable_1(124),
    VAR_MapPersistentVariable_2(125),
    VAR_MapPersistentVariable_3(126),
    VAR_MapPersistentVariable_4(127),
    VAR_MapPersistentVariable_5(128),
    VAR_MapPersistentVariable_6(129),
    VAR_MapPersistentVariable_7(130),
    VAR_MapPersistentVariable_8(131),
    VAR_MapPersistentVariable_9(132),
    VAR_MapPersistentVariable_10(133),
    VAR_MapPersistentVariable_11(134),
    VAR_MapPersistentVariable_12(135),
    VAR_MapPersistentVariable_13(136),
    VAR_MapPersistentVariable_14(137),
    VAR_MapPersistentVariable_15(138),
    VAR_MapPersistentVariable_16(139),
    VAR_MapPersistentVariable_17(140),
    VAR_MapPersistentVariable_18(141),
    VAR_MapPersistentVariable_19(142),
    VAR_MapPersistentVariable_20(143),
    VAR_MapPersistentVariable_21(144),
    VAR_MapPersistentVariable_22(145),
    VAR_MapPersistentVariable_23(146),
    VAR_MapPersistentVariable_24(147),
    VAR_MapPersistentVariable_25(148),
    VAR_MapPersistentVariable_26(149),
    VAR_MapPersistentVariable_27(150),
    VAR_MapPersistentVariable_28(151),
    VAR_MapPersistentVariable_29(152),
    VAR_MapPersistentVariable_30(153),
    VAR_MapPersistentVariable_31(154),
    VAR_MapPersistentVariable_32(155),
    VAR_MapPersistentVariable_33(156),
    VAR_MapPersistentVariable_34(157),
    VAR_MapPersistentVariable_35(158),
    VAR_MapPersistentVariable_36(159),
    VAR_MapPersistentVariable_37(160),
    VAR_MapPersistentVariable_38(161),
    VAR_MapPersistentVariable_39(162),
    VAR_MapPersistentVariable_40(163),
    VAR_MapPersistentVariable_41(164),
    VAR_MapPersistentVariable_42(165),
    VAR_MapPersistentVariable_43(166),
    VAR_MapPersistentVariable_44(167),
    VAR_MapPersistentVariable_45(168),
    VAR_MapPersistentVariable_46(169),
    VAR_MapPersistentVariable_47(170),
    VAR_MapPersistentVariable_48(171),
    VAR_MapPersistentVariable_49(172),
    VAR_MapPersistentVariable_50(173),
    VAR_MapPersistentVariable_51(174),
    VAR_MapPersistentVariable_52(175),
    VAR_MapPersistentVariable_53(176),
    VAR_MapPersistentVariable_54(177),
    VAR_MapPersistentVariable_55(178),
    VAR_MapPersistentVariable_56(179),
    VAR_MapPersistentVariable_57(180),
    VAR_MapPersistentVariable_58(181),
    VAR_MapPersistentVariable_59(182),
    VAR_MapPersistentVariable_60(183),
    VAR_MapPersistentVariable_61(184),
    VAR_MapPersistentVariable_62(185),
    VAR_MapPersistentVariable_63(186),
    VAR_MapPersistentVariable_64(187),
    VAR_MapPersistentVariable_65(188),
    VAR_MapPersistentVariable_66(189),
    VAR_MapPersistentVariable_67(190),
    VAR_MapPersistentVariable_68(191),
    VAR_MapPersistentVariable_69(192),
    VAR_MapPersistentVariable_70(193),
    VAR_MapPersistentVariable_71(194),
    VAR_MapPersistentVariable_72(195),
    VAR_MapPersistentVariable_73(196),
    VAR_MapPersistentVariable_74(197),
    VAR_MapPersistentDecorVariable_0(198),
    VAR_MapPersistentDecorVariable_1(199),
    VAR_MapPersistentDecorVariable_2(200),
    VAR_MapPersistentDecorVariable_3(201),
    VAR_MapPersistentDecorVariable_4(202),
    VAR_MapPersistentDecorVariable_5(203),
    VAR_MapPersistentDecorVariable_6(204),
    VAR_MapPersistentDecorVariable_7(205),
    VAR_MapPersistentDecorVariable_8(206),
    VAR_MapPersistentDecorVariable_9(207),
    VAR_MapPersistentDecorVariable_10(208),
    VAR_MapPersistentDecorVariable_11(209),
    VAR_MapPersistentDecorVariable_12(210),
    VAR_MapPersistentDecorVariable_13(211),
    VAR_MapPersistentDecorVariable_14(212),
    VAR_MapPersistentDecorVariable_15(213),
    VAR_MapPersistentDecorVariable_16(214),
    VAR_MapPersistentDecorVariable_17(215),
    VAR_MapPersistentDecorVariable_18(216),
    VAR_MapPersistentDecorVariable_19(217),
    VAR_MapPersistentDecorVariable_20(218),
    VAR_MapPersistentDecorVariable_21(219),
    VAR_MapPersistentDecorVariable_22(220),
    VAR_MapPersistentDecorVariable_23(221),
    VAR_MapPersistentDecorVariable_24(222),
    VAR_AutoNotes(223),
    VAR_IsMightMoreThanBase(224),
    VAR_IsIntellectMoreThanBase(225),
    VAR_IsPersonalityMoreThanBase(226),
    VAR_IsEnduranceMoreThanBase(227),
    VAR_IsSpeedMoreThanBase(228),
    VAR_IsAccuracyMoreThanBase(229),
    VAR_IsLuckMoreThanBase(230),
    VAR_PlayerBits(231),
    VAR_NPCs2(232),
    VAR_IsFlying(240),
    VAR_HiredNPCHasSpeciality(241),
    VAR_CircusPrizes(242),
    VAR_NumSkillPoints(243),
    VAR_MonthIs(244),
    VAR_Counter1(245),
    VAR_Counter2(246),
    VAR_Counter3(247),
    VAR_Counter4(248),
    VAR_Counter5(249),
    VAR_Counter6(250),
    VAR_Counter7(251),
    VAR_Counter8(252),
    VAR_Counter9(253),
    VAR_Counter10(254),
    VAR_UnknownTimeEvent0(255),
    VAR_UnknownTimeEvent1(256),
    VAR_UnknownTimeEvent2(257),
    VAR_UnknownTimeEvent3(258),
    VAR_UnknownTimeEvent4(259),
    VAR_UnknownTimeEvent5(260),
    VAR_UnknownTimeEvent6(261),
    VAR_UnknownTimeEvent7(262),
    VAR_UnknownTimeEvent8(263),
    VAR_UnknownTimeEvent9(264),
    VAR_UnknownTimeEvent10(265),
    VAR_UnknownTimeEvent11(266),
    VAR_UnknownTimeEvent12(267),
    VAR_UnknownTimeEvent13(268),
    VAR_UnknownTimeEvent14(269),
    VAR_UnknownTimeEvent15(270),
    VAR_UnknownTimeEvent16(271),
    VAR_UnknownTimeEvent17(272),
    VAR_UnknownTimeEvent18(273),
    VAR_UnknownTimeEvent19(274),
    VAR_ReputationInCurrentLocation(275),
    VAR_History_0(276),
    VAR_History_1(277),
    VAR_History_2(278),
    VAR_History_3(279),
    VAR_History_4(280),
    VAR_History_5(281),
    VAR_History_6(282),
    VAR_History_7(283),
    VAR_History_8(284),
    VAR_History_9(285),
    VAR_History_10(286),
    VAR_History_11(287),
    VAR_History_12(288),
    VAR_History_13(289),
    VAR_History_14(290),
    VAR_History_15(291),
    VAR_History_16(292),
    VAR_History_17(293),
    VAR_History_18(294),
    VAR_History_19(295),
    VAR_History_20(296),
    VAR_History_21(297),
    VAR_History_22(298),
    VAR_History_23(299),
    VAR_History_24(300),
    VAR_History_25(301),
    VAR_History_26(302),
    VAR_History_27(303),
    // TODO(captainurist): MM7's history.txt only has text for History_0..History_27, so History_28 reads past
    //                     historyLines. No MM7 script uses History_18 or History_28.
    VAR_History_28(304),
    VAR_AlertStatus(305),
    VAR_GoldInBank(306),
    VAR_NumDeaths(307),
    VAR_NumBounties(308),
    VAR_PrisonTerms(309),
    VAR_ArenaWinsPage(310),
    VAR_ArenaWinsSquire(311),
    VAR_ArenaWinsKnight(312),
    VAR_ArenaWinsLord(313),
    VAR_Invisible(314),
    VAR_ItemEquipped(315);

    public static final EvtVariable VAR_FIRST_SKILL = VAR_StaffSkill;
    public static final EvtVariable VAR_LAST_SKILL = VAR_LearningSkill;

    public static final EnumSerializer<EvtVariable> SERIALIZER =
            EnumSerializer.builder(EvtVariable.class, CASE_SENSITIVE)
                .add(VAR_Sex, "SexIs")
                .add(VAR_Class, "ClassIs")
                .add(VAR_CurrentHP, "HP")
                .add(VAR_MaxHP, "HasFullHP")
                .add(VAR_CurrentSP, "SP")
                .add(VAR_MaxSP, "HasFullSP")
                .add(VAR_ActualAC, "ArmorClass")
                .add(VAR_ACModifier, "ArmorClassBonus")
                .add(VAR_BaseLevel, "BaseLevel")
                .add(VAR_LevelModifier, "LevelBonus")
                .add(VAR_Age, "AgeBonus")
                .add(VAR_Award, "Awards")
                .add(VAR_Experience, "Experience")
                .add(VAR_Race, "RaceIs") // Has no name in MMExtension.
                .add(VAR_QBits_QuestsDone, "QBits")
                .add(VAR_PlayerItemInHands, "Inventory")
                .add(VAR_Hour, "HourIs")
                .add(VAR_DayOfYear, "DayOfYearIs")
                .add(VAR_DayOfWeek, "DayOfWeekIs")
                .add(VAR_FixedGold, "Gold")
                .add(VAR_RandomGold, "GoldAddRandom")
                .add(VAR_FixedFood, "Food")
                .add(VAR_RandomFood, "FoodAddRandom")
                .add(VAR_MightBonus, "MightBonus")
                .add(VAR_IntellectBonus, "IntellectBonus")
                .add(VAR_PersonalityBonus, "PersonalityBonus")
                .add(VAR_EnduranceBonus, "EnduranceBonus")
                .add(VAR_SpeedBonus, "SpeedBonus")
                .add(VAR_AccuracyBonus, "AccuracyBonus")
                .add(VAR_LuckBonus, "LuckBonus")
                .add(VAR_BaseMight, "BaseMight")
                .add(VAR_BaseIntellect, "BaseIntellect")
                .add(VAR_BasePersonality, "BasePersonality")
                .add(VAR_BaseEndurance, "BaseEndurance")
                .add(VAR_BaseSpeed, "BaseSpeed")
                .add(VAR_BaseAccuracy, "BaseAccuracy")
                .add(VAR_BaseLuck, "BaseLuck")
                .add(VAR_ActualMight, "CurrentMight")
                .add(VAR_ActualIntellect, "CurrentIntellect")
                .add(VAR_ActualPersonality, "CurrentPersonality")
                .add(VAR_ActualEndurance, "CurrentEndurance")
                .add(VAR_ActualSpeed, "CurrentSpeed")
                .add(VAR_ActualAccuracy, "CurrentAccuracy")
                .add(VAR_ActualLuck, "CurrentLuck")
                .add(VAR_FireResistance, "FireResistance")
                .add(VAR_AirResistance, "AirResistance")
                .add(VAR_WaterResistance, "WaterResistance")
                .add(VAR_EarthResistance, "EarthResistance")
                .add(VAR_SpiritResistance, "SpiritResistance")
                .add(VAR_MindResistance, "MindResistance")
                .add(VAR_BodyResistance, "BodyResistance")
                .add(VAR_LightResistance, "LightResistance")
                .add(VAR_DarkResistance, "DarkResistance")
                .add(VAR_PhysicalResistance, "PhysicalResistance") // Has no name in MMExtension.
                .add(VAR_MagicResistance, "MagicResistance")
                .add(VAR_FireResistanceBonus, "FireResBonus")
                .add(VAR_AirResistanceBonus, "AirResBonus")
                .add(VAR_WaterResistanceBonus, "WaterResBonus")
                .add(VAR_EarthResistanceBonus, "EarthResBonus")
                .add(VAR_SpiritResistanceBonus, "SpiritResBonus")
                .add(VAR_MindResistanceBonus, "MindResBonus")
                .add(VAR_BodyResistanceBonus, "BodyResBonus")
                .add(VAR_LightResistanceBonus, "LightResBonus")
                .add(VAR_DarkResistanceBonus, "DarkResBonus")
                .add(VAR_PhysicalResistanceBonus, "PhysicalResBonus") // Has no name in MMExtension.
                .add(VAR_MagicResistanceBonus, "MagicResBonus")
                .add(VAR_StaffSkill, "StaffSkill")
                .add(VAR_SwordSkill, "SwordSkill")
                .add(VAR_DaggerSkill, "DaggerSkill")
                .add(VAR_AxeSkill, "AxeSkill")
                .add(VAR_SpearSkill, "SpearSkill")
                .add(VAR_BowSkill, "BowSkill")
                .add(VAR_MaceSkill, "MaceSkill")
                .add(VAR_BlasterSkill, "BlasterSkill")
                .add(VAR_ShieldSkill, "ShieldSkill")
                .add(VAR_LeatherSkill, "LeatherSkill")
                .add(VAR_SkillChain, "ChainSkill")
                .add(VAR_PlateSkill, "PlateSkill")
                .add(VAR_FireSkill, "FireSkill")
                .add(VAR_AirSkill, "AirSkill")
                .add(VAR_WaterSkill, "WaterSkill")
                .add(VAR_EarthSkill, "EarthSkill")
                .add(VAR_SpiritSkill, "SpiritSkill")
                .add(VAR_MindSkill, "MindSkill")
                .add(VAR_BodySkill, "BodySkill")
                .add(VAR_LightSkill, "LightSkill")
                .add(VAR_DarkSkill, "DarkSkill")
                .add(VAR_IdentifyItemSkill, "IdentifyItemSkill")
                .add(VAR_MerchantSkill, "MerchantSkill")
                .add(VAR_RepairSkill, "RepairSkill")
                .add(VAR_BodybuildingSkill, "BodybuildingSkill")
                .add(VAR_MeditationSkill, "MeditationSkill")
                .add(VAR_PerceptionSkill, "PerceptionSkill")
                .add(VAR_DiplomacySkill, "DiplomacySkill")
                .add(VAR_ThieverySkill, "ThieverySkill")
                .add(VAR_DisarmTrapSkill, "DisarmTrapSkill")
                .add(VAR_DodgeSkill, "DodgingSkill")
                .add(VAR_UnarmedSkill, "UnarmedSkill")
                .add(VAR_IdentifyMonsterSkill, "IdentifyMonsterSkill")
                .add(VAR_ArmsmasterSkill, "ArmsmasterSkill")
                .add(VAR_StealingSkill, "StealingSkill")
                .add(VAR_AlchemySkill, "AlchemySkill")
                .add(VAR_LearningSkill, "LearningSkill")
                .add(VAR_Cursed, "Cursed")
                .add(VAR_Weak, "Weak")
                .add(VAR_Asleep, "Asleep")
                .add(VAR_Afraid, "Afraid")
                .add(VAR_Drunk, "Drunk")
                .add(VAR_Insane, "Insane")
                .add(VAR_PoisonedGreen, "PoisonedGreen")
                .add(VAR_DiseasedGreen, "DiseasedGreen")
                .add(VAR_PoisonedYellow, "PoisonedYellow")
                .add(VAR_DiseasedYellow, "DiseasedYellow")
                .add(VAR_PoisonedRed, "PoisonedRed")
                .add(VAR_DiseasedRed, "DiseasedRed")
                .add(VAR_Paralyzed, "Paralyzed")
                .add(VAR_Unconsious, "Unconscious")
                .add(VAR_Dead, "Dead")
                .add(VAR_Stoned, "Stoned")
                .add(VAR_Eradicated, "Eradicated")
                .add(VAR_MajorCondition, "MainCondition")
                .add(VAR_MapPersistentVariable_0, "MapVar0")
                .add(VAR_MapPersistentVariable_1, "MapVar1")
                .add(VAR_MapPersistentVariable_2, "MapVar2")
                .add(VAR_MapPersistentVariable_3, "MapVar3")
                .add(VAR_MapPersistentVariable_4, "MapVar4")
                .add(VAR_MapPersistentVariable_5, "MapVar5")
                .add(VAR_MapPersistentVariable_6, "MapVar6")
                .add(VAR_MapPersistentVariable_7, "MapVar7")
                .add(VAR_MapPersistentVariable_8, "MapVar8")
                .add(VAR_MapPersistentVariable_9, "MapVar9")
                .add(VAR_MapPersistentVariable_10, "MapVar10")
                .add(VAR_MapPersistentVariable_11, "MapVar11")
                .add(VAR_MapPersistentVariable_12, "MapVar12")
                .add(VAR_MapPersistentVariable_13, "MapVar13")
                .add(VAR_MapPersistentVariable_14, "MapVar14")
                .add(VAR_MapPersistentVariable_15, "MapVar15")
                .add(VAR_MapPersistentVariable_16, "MapVar16")
                .add(VAR_MapPersistentVariable_17, "MapVar17")
                .add(VAR_MapPersistentVariable_18, "MapVar18")
                .add(VAR_MapPersistentVariable_19, "MapVar19")
                .add(VAR_MapPersistentVariable_20, "MapVar20")
                .add(VAR_MapPersistentVariable_21, "MapVar21")
                .add(VAR_MapPersistentVariable_22, "MapVar22")
                .add(VAR_MapPersistentVariable_23, "MapVar23")
                .add(VAR_MapPersistentVariable_24, "MapVar24")
                .add(VAR_MapPersistentVariable_25, "MapVar25")
                .add(VAR_MapPersistentVariable_26, "MapVar26")
                .add(VAR_MapPersistentVariable_27, "MapVar27")
                .add(VAR_MapPersistentVariable_28, "MapVar28")
                .add(VAR_MapPersistentVariable_29, "MapVar29")
                .add(VAR_MapPersistentVariable_30, "MapVar30")
                .add(VAR_MapPersistentVariable_31, "MapVar31")
                .add(VAR_MapPersistentVariable_32, "MapVar32")
                .add(VAR_MapPersistentVariable_33, "MapVar33")
                .add(VAR_MapPersistentVariable_34, "MapVar34")
                .add(VAR_MapPersistentVariable_35, "MapVar35")
                .add(VAR_MapPersistentVariable_36, "MapVar36")
                .add(VAR_MapPersistentVariable_37, "MapVar37")
                .add(VAR_MapPersistentVariable_38, "MapVar38")
                .add(VAR_MapPersistentVariable_39, "MapVar39")
                .add(VAR_MapPersistentVariable_40, "MapVar40")
                .add(VAR_MapPersistentVariable_41, "MapVar41")
                .add(VAR_MapPersistentVariable_42, "MapVar42")
                .add(VAR_MapPersistentVariable_43, "MapVar43")
                .add(VAR_MapPersistentVariable_44, "MapVar44")
                .add(VAR_MapPersistentVariable_45, "MapVar45")
                .add(VAR_MapPersistentVariable_46, "MapVar46")
                .add(VAR_MapPersistentVariable_47, "MapVar47")
                .add(VAR_MapPersistentVariable_48, "MapVar48")
                .add(VAR_MapPersistentVariable_49, "MapVar49")
                .add(VAR_MapPersistentVariable_50, "MapVar50")
                .add(VAR_MapPersistentVariable_51, "MapVar51")
                .add(VAR_MapPersistentVariable_52, "MapVar52")
                .add(VAR_MapPersistentVariable_53, "MapVar53")
                .add(VAR_MapPersistentVariable_54, "MapVar54")
                .add(VAR_MapPersistentVariable_55, "MapVar55")
                .add(VAR_MapPersistentVariable_56, "MapVar56")
                .add(VAR_MapPersistentVariable_57, "MapVar57")
                .add(VAR_MapPersistentVariable_58, "MapVar58")
                .add(VAR_MapPersistentVariable_59, "MapVar59")
                .add(VAR_MapPersistentVariable_60, "MapVar60")
                .add(VAR_MapPersistentVariable_61, "MapVar61")
                .add(VAR_MapPersistentVariable_62, "MapVar62")
                .add(VAR_MapPersistentVariable_63, "MapVar63")
                .add(VAR_MapPersistentVariable_64, "MapVar64")
                .add(VAR_MapPersistentVariable_65, "MapVar65")
                .add(VAR_MapPersistentVariable_66, "MapVar66")
                .add(VAR_MapPersistentVariable_67, "MapVar67")
                .add(VAR_MapPersistentVariable_68, "MapVar68")
                .add(VAR_MapPersistentVariable_69, "MapVar69")
                .add(VAR_MapPersistentVariable_70, "MapVar70")
                .add(VAR_MapPersistentVariable_71, "MapVar71")
                .add(VAR_MapPersistentVariable_72, "MapVar72")
                .add(VAR_MapPersistentVariable_73, "MapVar73")
                .add(VAR_MapPersistentVariable_74, "MapVar74")
                .add(VAR_MapPersistentDecorVariable_0, "MapVar75") // MMExtension has 100 map variables, the decoration ones are the last 25.
                .add(VAR_MapPersistentDecorVariable_1, "MapVar76")
                .add(VAR_MapPersistentDecorVariable_2, "MapVar77")
                .add(VAR_MapPersistentDecorVariable_3, "MapVar78")
                .add(VAR_MapPersistentDecorVariable_4, "MapVar79")
                .add(VAR_MapPersistentDecorVariable_5, "MapVar80")
                .add(VAR_MapPersistentDecorVariable_6, "MapVar81")
                .add(VAR_MapPersistentDecorVariable_7, "MapVar82")
                .add(VAR_MapPersistentDecorVariable_8, "MapVar83")
                .add(VAR_MapPersistentDecorVariable_9, "MapVar84")
                .add(VAR_MapPersistentDecorVariable_10, "MapVar85")
                .add(VAR_MapPersistentDecorVariable_11, "MapVar86")
                .add(VAR_MapPersistentDecorVariable_12, "MapVar87")
                .add(VAR_MapPersistentDecorVariable_13, "MapVar88")
                .add(VAR_MapPersistentDecorVariable_14, "MapVar89")
                .add(VAR_MapPersistentDecorVariable_15, "MapVar90")
                .add(VAR_MapPersistentDecorVariable_16, "MapVar91")
                .add(VAR_MapPersistentDecorVariable_17, "MapVar92")
                .add(VAR_MapPersistentDecorVariable_18, "MapVar93")
                .add(VAR_MapPersistentDecorVariable_19, "MapVar94")
                .add(VAR_MapPersistentDecorVariable_20, "MapVar95")
                .add(VAR_MapPersistentDecorVariable_21, "MapVar96")
                .add(VAR_MapPersistentDecorVariable_22, "MapVar97")
                .add(VAR_MapPersistentDecorVariable_23, "MapVar98")
                .add(VAR_MapPersistentDecorVariable_24, "MapVar99")
                .add(VAR_AutoNotes, "AutonotesBits")
                .add(VAR_IsMightMoreThanBase, "IsMightMoreThanBase")
                .add(VAR_IsIntellectMoreThanBase, "IsIntellectMoreThanBase")
                .add(VAR_IsPersonalityMoreThanBase, "IsPersonalityMoreThanBase")
                .add(VAR_IsEnduranceMoreThanBase, "IsEnduranceMoreThanBase")
                .add(VAR_IsSpeedMoreThanBase, "IsSpeedMoreThanBase")
                .add(VAR_IsAccuracyMoreThanBase, "IsAccuracyMoreThanBase")
                .add(VAR_IsLuckMoreThanBase, "IsLuckMoreThanBase")
                .add(VAR_PlayerBits, "PlayerBits")
                .add(VAR_NPCs2, "NPCs")
                .add(VAR_IsFlying, "Flying")
                .add(VAR_HiredNPCHasSpeciality, "HasNPCProfession")
                .add(VAR_CircusPrizes, "TotalCircusPrize")
                .add(VAR_NumSkillPoints, "SkillPoints")
                .add(VAR_MonthIs, "MonthIs")
                .add(VAR_Counter1, "Counter1")
                .add(VAR_Counter2, "Counter2")
                .add(VAR_Counter3, "Counter3")
                .add(VAR_Counter4, "Counter4")
                .add(VAR_Counter5, "Counter5")
                .add(VAR_Counter6, "Counter6")
                .add(VAR_Counter7, "Counter7")
                .add(VAR_Counter8, "Counter8")
                .add(VAR_Counter9, "Counter9")
                .add(VAR_Counter10, "Counter10")
                .add(VAR_UnknownTimeEvent0, "SpecialDate1") // TODO(captainurist): rename the twenty VAR_UnknownTimeEvent values to VAR_SpecialDate.
                .add(VAR_UnknownTimeEvent1, "SpecialDate2")
                .add(VAR_UnknownTimeEvent2, "SpecialDate3")
                .add(VAR_UnknownTimeEvent3, "SpecialDate4")
                .add(VAR_UnknownTimeEvent4, "SpecialDate5")
                .add(VAR_UnknownTimeEvent5, "SpecialDate6")
                .add(VAR_UnknownTimeEvent6, "SpecialDate7")
                .add(VAR_UnknownTimeEvent7, "SpecialDate8")
                .add(VAR_UnknownTimeEvent8, "SpecialDate9")
                .add(VAR_UnknownTimeEvent9, "SpecialDate10")
                .add(VAR_UnknownTimeEvent10, "SpecialDate11")
                .add(VAR_UnknownTimeEvent11, "SpecialDate12")
                .add(VAR_UnknownTimeEvent12, "SpecialDate13")
                .add(VAR_UnknownTimeEvent13, "SpecialDate14")
                .add(VAR_UnknownTimeEvent14, "SpecialDate15")
                .add(VAR_UnknownTimeEvent15, "SpecialDate16")
                .add(VAR_UnknownTimeEvent16, "SpecialDate17")
                .add(VAR_UnknownTimeEvent17, "SpecialDate18")
                .add(VAR_UnknownTimeEvent18, "SpecialDate19")
                .add(VAR_UnknownTimeEvent19, "SpecialDate20")
                .add(VAR_ReputationInCurrentLocation, "Reputation")
                .add(VAR_History_0, "History1")
                .add(VAR_History_1, "History2")
                .add(VAR_History_2, "History3")
                .add(VAR_History_3, "History4")
                .add(VAR_History_4, "History5")
                .add(VAR_History_5, "History6")
                .add(VAR_History_6, "History7")
                .add(VAR_History_7, "History8")
                .add(VAR_History_8, "History9")
                .add(VAR_History_9, "History10")
                .add(VAR_History_10, "History11")
                .add(VAR_History_11, "History12")
                .add(VAR_History_12, "History13")
                .add(VAR_History_13, "History14")
                .add(VAR_History_14, "History15")
                .add(VAR_History_15, "History16")
                .add(VAR_History_16, "History17")
                .add(VAR_History_17, "History18")
                .add(VAR_History_18, "History19")
                .add(VAR_History_19, "History20")
                .add(VAR_History_20, "History21")
                .add(VAR_History_21, "History22")
                .add(VAR_History_22, "History23")
                .add(VAR_History_23, "History24")
                .add(VAR_History_24, "History25")
                .add(VAR_History_25, "History26")
                .add(VAR_History_26, "History27")
                .add(VAR_History_27, "History28")
                .add(VAR_History_28, "History29")
                .add(VAR_AlertStatus, "MapAlert")
                .add(VAR_GoldInBank, "BankGold")
                .add(VAR_NumDeaths, "Deaths")
                .add(VAR_NumBounties, "MonstersHunted")
                .add(VAR_PrisonTerms, "PrisonTerms")
                .add(VAR_ArenaWinsPage, "ArenaWinsPage")
                .add(VAR_ArenaWinsSquire, "ArenaWinsSquire")
                .add(VAR_ArenaWinsKnight, "ArenaWinsKnight")
                .add(VAR_ArenaWinsLord, "ArenaWinsLord")
                .add(VAR_Invisible, "Invisible")
                .add(VAR_ItemEquipped, "IsWearingItem")
                // Other names that MMExtension takes from a script. They are only read.
                .add(VAR_DisarmTrapSkill, "DisarmTrapsSkill") // MMExtension writes this one, and calls "DisarmTrap" the proper name since 2.3.
                .add(VAR_Paralyzed, "Paralysed") // MMExtension writes this one, and takes the American spelling too.
                .add(VAR_NumBounties, "MontersHunted") // MMExtension's only name for it, a typo.
                .register();

    private final int value;

    EvtVariable(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static EvtVariable of(int value) {
        return IntEnum.of(EvtVariable.class, value);
    }
}
