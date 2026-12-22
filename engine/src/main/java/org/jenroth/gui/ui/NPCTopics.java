package org.jenroth.gui.ui;

import static org.jenroth.engine.ArenaEnumFunctions.arenaLevelForDialogue;
import static org.jenroth.engine.ArenaEnumFunctions.awardForArenaLevel;
import static org.jenroth.engine.ArenaEnumFunctions.monsterLevelMultiplierForArenaLevel;
import static org.jenroth.engine.Engine.engine;
import static org.jenroth.engine.GoldReceivePolicy.GOLD_RECEIVE_SHARE;
import static org.jenroth.engine.Localization.localization;
import static org.jenroth.engine.Mm7_data.current_npc_text;
import static org.jenroth.engine.Mm7_data.dialogue_show_profession_details;
import static org.jenroth.engine.Mm7_data.skillMaxMasteryPerClass;
import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.data.HouseEnumFunctions.membershipAwardForGuild;
import static org.jenroth.engine.evt.Processor.canShowTopic;
import static org.jenroth.engine.evt.Processor.runEvent;
import static org.jenroth.engine.graphics.IndoorLocation.pIndoor;
import static org.jenroth.engine.graphics.LocationFunctions.uCurrentlyLoadedLevelType;
import static org.jenroth.engine.graphics.OutdoorLocation.pOutdoor;
import static org.jenroth.engine.graphics.renderer.Renderer.render;
import static org.jenroth.engine.objects.Actor.pActors;
import static org.jenroth.engine.objects.CharacterEnumFunctions.getTier2Class;
import static org.jenroth.engine.objects.CharacterEnumFunctions.getTier3DarkClass;
import static org.jenroth.engine.objects.CharacterEnumFunctions.getTier3LightClass;
import static org.jenroth.engine.objects.MonsterEnumFunctions.allArenaMonsters;
import static org.jenroth.engine.objects.MonsterStats.pMonsterStats;
import static org.jenroth.engine.objects.NPC.GetProfessionActionText;
import static org.jenroth.engine.objects.NPC.UseNPCSkill;
import static org.jenroth.engine.random.EngineRandom.grng;
import static org.jenroth.engine.tables.ItemTable.pItemTable;
import static org.jenroth.engine.tables.NPCStats.pNPCStats;
import static org.jenroth.engine.tables.NPCStats.pNPCTopics;
import static org.jenroth.gui.GUIWindow.pDialogueWindow;
import static org.jenroth.library.color.ColorTable.colorTable;
import static org.jenroth.media.audio.AudioPlayer.pAudioPlayer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.jenroth.engine.ArenaLevel;
import org.jenroth.engine.ArenaState;
import org.jenroth.engine.LevelType;
import org.jenroth.engine.LstrId;
import org.jenroth.engine.ObjectType;
import org.jenroth.engine.QuestBit;
import org.jenroth.engine.data.AwardId;
import org.jenroth.engine.data.GuildId;
import org.jenroth.engine.data.SoundId;
import org.jenroth.engine.evt.EvtContext;
import org.jenroth.engine.evt.EvtSource;
import org.jenroth.engine.objects.AIState;
import org.jenroth.engine.objects.Actor;
import org.jenroth.engine.objects.CharacterClass;
import org.jenroth.engine.objects.CombinedSkillValue;
import org.jenroth.engine.objects.InventoryEntry;
import org.jenroth.engine.objects.Item;
import org.jenroth.engine.objects.ItemFlag;
import org.jenroth.engine.objects.ItemId;
import org.jenroth.engine.objects.ItemSource;
import org.jenroth.engine.objects.Mastery;
import org.jenroth.engine.objects.MonsterId;
import org.jenroth.engine.objects.NpcProfession;
import org.jenroth.engine.objects.OeCharacter;
import org.jenroth.engine.objects.Skill;
import org.jenroth.engine.objects.SpeechId;
import org.jenroth.engine.tables.NPCData;
import org.jenroth.engine.tables.NpcFlag;
import org.jenroth.gui.DialogueId;
import org.jenroth.gui.UIMessageType;
import org.jenroth.library.geometry.Vec2f;
import org.jenroth.library.geometry.Vec3f;
import org.jenroth.utility.Flags;
import org.jenroth.utility.IndexedArray;
import org.jenroth.utility.Segment;
import org.jenroth.utility.string.Ascii;
import org.jenroth.utility.string.Format;

public final class NPCTopics {
    public static int gold_transaction_amount;

    static boolean membershipOrTrainingApproved;
    static int topicEventId; // event id of currently viewed scripted NPC event
    static DialogueId guildMembershipNPCTopicId;

    private static final Vec2f[] pMonsterArenaPlacements = {
            new Vec2f(1524, 8332), new Vec2f(2186, 8844),
            new Vec2f(3219, 9339), new Vec2f(4500, 9339),
            new Vec2f(5323, 9004), new Vec2f(0x177D, 0x2098),
            new Vec2f(0x50B, 0x1E15), new Vec2f(0x18FF, 0x1E15),
            new Vec2f(0x50B, 0xD69), new Vec2f(0x18FF, 0x1B15),
            new Vec2f(0x50B, 0x1021), new Vec2f(0x18FF, 0x1848),
            new Vec2f(0x50B, 0x12D7), new Vec2f(0x18FF, 0x15A3),
            new Vec2f(0x50B, 0x14DB), new Vec2f(0x18FF, 0x12D7),
            new Vec2f(0x50B, 0x1848), new Vec2f(0x18FF, 0x1021),
            new Vec2f(0x50B, 0x1B15), new Vec2f(0x18FF, 0xD69),
    };

    private static final IndexedArray<GuildId, Integer> priceForMembership =
            IndexedArray.<GuildId, Integer>builder(Segment.of(GuildId.GUILD_FIRST, GuildId.GUILD_LAST))
                    .put(GuildId.GUILD_OF_ELEMENTS, 100)
                    .put(GuildId.GUILD_OF_SELF, 100)
                    .put(GuildId.GUILD_OF_AIR, 50)
                    .put(GuildId.GUILD_OF_EARTH, 50)
                    .put(GuildId.GUILD_OF_FIRE, 50)
                    .put(GuildId.GUILD_OF_WATER, 50)
                    .put(GuildId.GUILD_OF_BODY, 50)
                    .put(GuildId.GUILD_OF_MIND, 50)
                    .put(GuildId.GUILD_OF_SPIRIT, 50)
                    .put(GuildId.GUILD_OF_LIGHT, 1000)
                    .put(GuildId.GUILD_OF_DARK, 1000)
                    .build();

    private record MasteryCost(int expert, int master, int grandmaster) {}

    // Blaster, diplomacy, thievery and the hidden misc skill aren't taught.
    private static final IndexedArray<Skill, MasteryCost> skillMasteryCost =
            IndexedArray.<Skill, MasteryCost>builder(Segment.of(Skill.SKILL_FIRST, Skill.SKILL_LAST))
                    .put(Skill.SKILL_STAFF, new MasteryCost(2000, 5000, 8000))
                    .put(Skill.SKILL_SWORD, new MasteryCost(2000, 5000, 8000))
                    .put(Skill.SKILL_DAGGER, new MasteryCost(2000, 5000, 8000))
                    .put(Skill.SKILL_AXE, new MasteryCost(2000, 5000, 8000))
                    .put(Skill.SKILL_SPEAR, new MasteryCost(2000, 5000, 8000))
                    .put(Skill.SKILL_BOW, new MasteryCost(2000, 5000, 8000))
                    .put(Skill.SKILL_MACE, new MasteryCost(2000, 5000, 8000))
                    .put(Skill.SKILL_BLASTER, new MasteryCost(0, 0, 0))
                    .put(Skill.SKILL_SHIELD, new MasteryCost(1000, 3000, 7000))
                    .put(Skill.SKILL_LEATHER, new MasteryCost(1000, 3000, 7000))
                    .put(Skill.SKILL_CHAIN, new MasteryCost(1000, 3000, 7000))
                    .put(Skill.SKILL_PLATE, new MasteryCost(1000, 3000, 7000))
                    .put(Skill.SKILL_FIRE, new MasteryCost(1000, 4000, 8000))
                    .put(Skill.SKILL_AIR, new MasteryCost(1000, 4000, 8000))
                    .put(Skill.SKILL_WATER, new MasteryCost(1000, 4000, 8000))
                    .put(Skill.SKILL_EARTH, new MasteryCost(1000, 4000, 8000))
                    .put(Skill.SKILL_SPIRIT, new MasteryCost(1000, 4000, 8000))
                    .put(Skill.SKILL_MIND, new MasteryCost(1000, 4000, 8000))
                    .put(Skill.SKILL_BODY, new MasteryCost(1000, 4000, 8000))
                    .put(Skill.SKILL_LIGHT, new MasteryCost(2000, 5000, 8000))
                    .put(Skill.SKILL_DARK, new MasteryCost(2000, 5000, 8000))
                    .put(Skill.SKILL_ITEM_ID, new MasteryCost(500, 2500, 6000))
                    .put(Skill.SKILL_MERCHANT, new MasteryCost(2000, 5000, 8000))
                    .put(Skill.SKILL_REPAIR, new MasteryCost(500, 2500, 6000))
                    .put(Skill.SKILL_BODYBUILDING, new MasteryCost(500, 2500, 6000))
                    .put(Skill.SKILL_MEDITATION, new MasteryCost(500, 2500, 6000))
                    .put(Skill.SKILL_PERCEPTION, new MasteryCost(500, 2500, 6000))
                    .put(Skill.SKILL_DIPLOMACY, new MasteryCost(0, 0, 0))
                    .put(Skill.SKILL_THIEVERY, new MasteryCost(0, 0, 0))
                    .put(Skill.SKILL_TRAP_DISARM, new MasteryCost(500, 2500, 6000))
                    .put(Skill.SKILL_DODGE, new MasteryCost(2000, 5000, 8000))
                    .put(Skill.SKILL_UNARMED, new MasteryCost(2000, 5000, 8000))
                    .put(Skill.SKILL_MONSTER_ID, new MasteryCost(500, 2500, 6000))
                    .put(Skill.SKILL_ARMSMASTER, new MasteryCost(2000, 5000, 8000))
                    .put(Skill.SKILL_STEALING, new MasteryCost(500, 2500, 6000))
                    .put(Skill.SKILL_ALCHEMY, new MasteryCost(500, 2500, 6000))
                    .put(Skill.SKILL_LEARNING, new MasteryCost(2000, 5000, 8000))
                    .put(Skill.SKILL_CLUB, new MasteryCost(500, 2500, 6000))
                    .put(Skill.SKILL_MISC, new MasteryCost(0, 0, 0))
                    .build();

    private record OracleItem(QuestBit quest, ItemId item) {}

    private static final OracleItem[] _4F0882_evt_VAR_PlayerItemInHands_vals = {
            new OracleItem(QuestBit.QBIT_ORACLE_RECOVERS_VASE, ItemId.ITEM_QUEST_VASE),
            new OracleItem(QuestBit.QBIT_ORACLE_RECOVERS_LADY_CARMINES_DAGGER, ItemId.ITEM_SPECIAL_LADY_CARMINES_DAGGER),
            new OracleItem(QuestBit.QBIT_ORACLE_RECOVERS_SCROLL_OF_WAVES, ItemId.ITEM_MESSAGE_SCROLL_OF_WAVES),
            new OracleItem(QuestBit.QBIT_ORACLE_RECOVERS_CIPHER, ItemId.ITEM_MESSAGE_CIPHER),
            new OracleItem(QuestBit.QBIT_ORACLE_RECOVERS_WORN_BELT, ItemId.ITEM_QUEST_WORN_BELT),
            new OracleItem(QuestBit.QBIT_ORACLE_RECOVERS_HEART_OF_THE_WOOD, ItemId.ITEM_QUEST_HEART_OF_THE_WOOD),
            new OracleItem(QuestBit.QBIT_ORACLE_RECOVERS_EVENMORN_MAP, ItemId.ITEM_MESSAGE_MAP_TO_EVENMORN_ISLAND),
            new OracleItem(QuestBit.QBIT_ORACLE_RECOVERS_GOLEM_HEAD, ItemId.ITEM_QUEST_GOLEM_HEAD),
            new OracleItem(QuestBit.QBIT_ORACLE_RECOVERS_ABBEY_NORMAL_GOLEM_HEAD,
                    ItemId.ITEM_QUEST_ABBEY_NORMAL_GOLEM_HEAD),
            new OracleItem(QuestBit.QBIT_ORACLE_RECOVERS_GOLEM_RIGHT_ARM, ItemId.ITEM_QUEST_GOLEM_RIGHT_ARM),
            new OracleItem(QuestBit.QBIT_ORACLE_RECOVERS_GOLEM_LEFT_ARM, ItemId.ITEM_QUEST_GOLEM_LEFT_ARM),
            new OracleItem(QuestBit.QBIT_ORACLE_RECOVERS_GOLEM_RIGHT_LEG, ItemId.ITEM_QUEST_GOLEM_RIGHT_LEG),
            new OracleItem(QuestBit.QBIT_ORACLE_RECOVERS_GOLEM_LEFT_LEG, ItemId.ITEM_QUEST_GOLEM_LEFT_LEG),
            new OracleItem(QuestBit.QBIT_ORACLE_RECOVERS_GOLEM_CHEST, ItemId.ITEM_QUEST_GOLEM_CHEST),
            new OracleItem(QuestBit.QBIT_ORACLE_RECOVERS_DIVINE_INTERVENTION_BOOK,
                    ItemId.ITEM_SPELLBOOK_DIVINE_INTERVENTION),
            new OracleItem(QuestBit.QBIT_ORACLE_RECOVERS_DRAGON_EGG, ItemId.ITEM_QUEST_DRAGON_EGG),
            new OracleItem(QuestBit.QBIT_ORACLE_RECOVERS_ZOKARR_IVS_SKULL, ItemId.ITEM_QUEST_ZOKARR_IVS_SKULL),
            new OracleItem(QuestBit.QBIT_ORACLE_RECOVERS_LICH_JAR_EMPTY, ItemId.ITEM_QUEST_LICH_JAR_EMPTY),
            new OracleItem(QuestBit.QBIT_ORACLE_RECOVERS_ELIXIR, ItemId.ITEM_QUEST_ELIXIR),
            new OracleItem(QuestBit.QBIT_ORACLE_RECOVERS_CASE_OF_SOUL_JARS, ItemId.ITEM_QUEST_CASE_OF_SOUL_JARS),
            new OracleItem(QuestBit.QBIT_ORACLE_RECOVERS_ALTAR_PIECE_LIGHT, ItemId.ITEM_QUEST_ALTAR_PIECE_LIGHT),
            new OracleItem(QuestBit.QBIT_ORACLE_RECOVERS_ALTAR_PIECE_DARK, ItemId.ITEM_QUEST_ALTAR_PIECE_DARK),
            new OracleItem(QuestBit.QBIT_ORACLE_RECOVERS_CONTROL_CUBE, ItemId.ITEM_QUEST_CONTROL_CUBE),
            new OracleItem(QuestBit.QBIT_ORACLE_RECOVERS_WETSUIT, ItemId.ITEM_QUEST_WETSUIT),
            new OracleItem(QuestBit.QBIT_ORACLE_RECOVERS_OSCILLATION_OVERTHRUSTER,
                    ItemId.ITEM_QUEST_OSCILLATION_OVERTHRUSTER),
            new OracleItem(QuestBit.QBIT_ORACLE_RECOVERS_LICH_JAR_FULL, ItemId.ITEM_QUEST_LICH_JAR_FULL),
            new OracleItem(QuestBit.QBIT_ORACLE_RECOVERS_PERFECT_BOW, ItemId.ITEM_SPECIAL_THE_PERFECT_BOW),
    };

    private NPCTopics() {}

    private static void teleportPartyToArena() {
        pParty.pos = new Vec3f(3849, 5770, 1);
        pParty.velocity = new Vec3f();
        pParty.uFallStartZ = 1;
        pParty._viewYaw = 512;
        pParty._viewPitch = 0;
    }

    static DialogueId arenaMainDialogue() {
        if (pParty.arenaState == ArenaState.ARENA_STATE_INITIAL)
            return DialogueId.DIALOGUE_ARENA_WELCOME;

        if (pParty.arenaState == ArenaState.ARENA_STATE_WON)
            return DialogueId.DIALOGUE_ARENA_ALREADY_WON;

        assert pParty.arenaState == ArenaState.ARENA_STATE_FIGHTING;

        int killedMonsters = 0;
        for (Actor actor : pActors) {
            if (actor.aiState == AIState.Dead ||
                    actor.aiState == AIState.Removed ||
                    actor.aiState == AIState.Disabled ||
                    (actor.summonerId.isValid() && actor.summonerId.type() == ObjectType.OBJECT_Character)) {
                killedMonsters++;
            }
        }

        if (killedMonsters >= pActors.size() || pActors.isEmpty()) {
            pParty.uNumArenaWins.set(pParty.arenaLevel, pParty.uNumArenaWins.get(pParty.arenaLevel) + 1);
            for (OeCharacter player : pParty.pCharacters)
                player.giveAward(awardForArenaLevel(pParty.arenaLevel));
            pParty.partyFindsGold(gold_transaction_amount, GOLD_RECEIVE_SHARE);
            pAudioPlayer.playUISound(SoundId.SOUND_51heroism03);
            pParty.arenaState = ArenaState.ARENA_STATE_WON;
            pParty.arenaLevel = ArenaLevel.ARENA_LEVEL_INVALID;
            return DialogueId.DIALOGUE_ARENA_REWARD;
        } else {
            teleportPartyToArena();
            pAudioPlayer.playUISound(SoundId.SOUND_51heroism03);
            engine._messageQueue.addMessageCurrentFrame(UIMessageType.UIMSG_Escape, 1, 0);
            return DialogueId.DIALOGUE_NULL;
        }
    }

    /** {@code @offset 0x4BC109}. */
    static void prepareArenaFight(ArenaLevel level) {
        pParty.arenaState = ArenaState.ARENA_STATE_FIGHTING;
        pParty.arenaLevel = level;

        // TODO(pskelton): This doesnt work properly and we dont want draw calls here
        render.BeginScene3D();
        if (uCurrentlyLoadedLevelType == LevelType.LEVEL_INDOOR) {
            pIndoor.Draw();
        } else if (uCurrentlyLoadedLevelType == LevelType.LEVEL_OUTDOOR) {
            pOutdoor.Draw();
        }
        render.DrawBillboards_And_MaybeRenderSpecialEffects_And_EndScene();
        render.BeginScene2D();
        pDialogueWindow.DrawDialoguePanel(localization.str(LstrId.LSTR_PLEASE_WAIT_WHILE_I_SUMMON_THE_MONSTERS));
        render.Present();

        teleportPartyToArena();
        engine._messageQueue.addMessageCurrentFrame(UIMessageType.UIMSG_Escape, 1, 0);

        int characterMaxLevel = Arrays.stream(pParty.pCharacters).mapToInt(OeCharacter::GetActualLevel).max().orElse(0);
        int monsterMinLevel = Math.clamp(characterMaxLevel / 2, 2, 100);
        int monsterMaxLevel =
                Math.clamp((int) (characterMaxLevel * monsterLevelMultiplierForArenaLevel(level)), 2, 100);

        List<MonsterId> candidateIds = new ArrayList<>();
        for (MonsterId i : allArenaMonsters())
            if (pMonsterStats.infos.get(i).level >= monsterMinLevel && pMonsterStats.infos.get(i).level <= monsterMaxLevel)
                candidateIds.add(i);
        assert !candidateIds.isEmpty();

        int maxIdsNum = Math.min(6, candidateIds.size());

        List<MonsterId> monsterIds = new ArrayList<>();
        for (int i = 0; i < maxIdsNum; i++)
            monsterIds.add(grng.randomSample(candidateIds));

        int baseReward = 0, monstersNum = 0;

        if (level == ArenaLevel.ARENA_LEVEL_PAGE) {
            baseReward = 50;
            monstersNum = grng.random(3) + 6; // [6:8] monsters
        } else if (level == ArenaLevel.ARENA_LEVEL_SQUIRE) {
            baseReward = 100;
            monstersNum = grng.random(7) + 6; // [6:12] monsters
        } else if (level == ArenaLevel.ARENA_LEVEL_KNIGHT) {
            baseReward = 200;
            monstersNum = grng.random(11) + 10; // [10:19] monsters
        } else if (level == ArenaLevel.ARENA_LEVEL_LORD) {
            baseReward = 500;
            monstersNum = 20;
        }

        gold_transaction_amount = characterMaxLevel * baseReward;

        for (int i = 0; i < monstersNum; ++i) {
            Vec2f pos = pMonsterArenaPlacements[i];
            Actor.Arena_summon_actor(grng.randomSample(monsterIds), new Vec3f(pos.x(), pos.y(), 1));
        }
        pAudioPlayer.playUISound(SoundId.SOUND_51heroism03);
    }

    /**
     * Oracle's 'I lost it!' dialog option. {@code @offset 0x004B1ECE}.
     */
    static void oracleDialogue() {
        ItemId item_id = ItemId.ITEM_NULL;

        // display "You never had it" if nothing missing will be found
        current_npc_text = pNPCTopics[667].pText;

        // only items with special subquest in range 212-237 and also 241 are recoverable
        for (OracleItem pair : _4F0882_evt_VAR_PlayerItemInHands_vals) {
            if (pParty._questBits.test(pair.quest())) {
                ItemId search_item_id = pair.item();
                if (!pParty.hasItem(search_item_id) && pParty.pPickedItem.itemId != search_item_id) {
                    item_id = search_item_id;
                    break;
                }
            }
        }

        // missing item found
        if (item_id != ItemId.ITEM_NULL) {
            Item item = new Item();
            item.itemId = item_id;
            item.flags = Flags.of(ItemFlag.ITEM_IDENTIFIED);
            item.postGenerate(ItemSource.ITEM_SOURCE_SCRIPT);
            pParty.setHoldingItem(item);
            // TODO(captainurist): what if fmt throws?
            current_npc_text = Format.sprintf(pNPCTopics[666].pText, // "Here's %s that you lost. Be careful"
                    Format.format("{::}{}\f00000", colorTable.Sunflower.tag(),
                            pItemTable.items.get(item_id).unidentifiedName));
        }

        // missing item is lich jar and we need to bind soul vessel to lich class character
        // TODO(Nik-RE-dev): this code is walking only through inventory, but item was added to hand, so it will not bind
        //                   new item if it was acquired rather this code will bind jars that already present in
        //                   inventory to liches that currently do not have binded jars
        if (item_id == ItemId.ITEM_QUEST_LICH_JAR_FULL) {
            for (int i = 0; i < pParty.pCharacters.length; i++) {
                if (pParty.pCharacters[i].classType == CharacterClass.CLASS_LICH) {
                    boolean have_vessels_soul = false;
                    InventoryEntry jar = new InventoryEntry();
                    for (OeCharacter player : pParty.pCharacters) {
                        for (InventoryEntry entry : player.inventory.entries(ItemId.ITEM_QUEST_LICH_JAR_FULL)) {
                            if (entry.get().lichJarCharacterIndex == -1)
                                jar = entry;
                            if (entry.get().lichJarCharacterIndex == i)
                                have_vessels_soul = true;
                        }
                    }

                    if (jar.isValid() && !have_vessels_soul) {
                        jar.get().lichJarCharacterIndex = i;
                        break;
                    }
                }
            }
        }
    }

    /** {@code @offset 0x4B29F2}. */
    static String joinGuildOptionString() {
        GuildId guild_id = GuildId.of(topicEventId - 400);
        final int dialogue_base = 110;
        AwardId guildMembershipAwardBit = membershipAwardForGuild(guild_id);

        membershipOrTrainingApproved = false;
        gold_transaction_amount = priceForMembership.get(guild_id);

        // TODO(pskelton): check this behaviour
        if (!pParty.hasActiveCharacter())
            pParty.setActiveToFirstCanAct(); // avoid nzi

        if (pParty.activeCharacter().CanAct()) {
            if (pParty.activeCharacter()._achievedAwardsBits.test(guildMembershipAwardBit)) {
                return pNPCTopics[dialogue_base + 13].pText;
            } else if (gold_transaction_amount <= pParty.GetGold()) {
                membershipOrTrainingApproved = true;
                return pNPCTopics[dialogue_base + guild_id.value()].pText;
            } else {
                return pNPCTopics[dialogue_base + 14].pText;
            }
        } else {
            return pNPCTopics[dialogue_base + 12].pText;
        }
    }

    /** {@code @offset 0x4B254D}. */
    static String masteryTeacherOptionString() {
        int teacherLevel = (topicEventId - 200) % 3;
        Skill skillBeingTaught = Skill.of((topicEventId - 200) / 3);
        OeCharacter activePlayer = pParty.activeCharacter();
        CharacterClass pClassType = activePlayer.classType;
        Mastery currClassMaxMastery = skillMaxMasteryPerClass.get(pClassType).get(skillBeingTaught);
        Mastery masteryLevelBeingTaught = Mastery.of(teacherLevel + 2);

        membershipOrTrainingApproved = false;

        if (currClassMaxMastery.value() < masteryLevelBeingTaught.value()) {
            if (canMaster(getTier2Class(pClassType), skillBeingTaught, masteryLevelBeingTaught)) {
                return localization.format(LstrId.LSTR_YOU_HAVE_TO_BE_PROMOTED_TO_S_TO_LEARN,
                        localization.className(getTier2Class(pClassType)));
            } else if (canMaster(getTier3LightClass(pClassType), skillBeingTaught, masteryLevelBeingTaught) &&
                    canMaster(getTier3DarkClass(pClassType), skillBeingTaught, masteryLevelBeingTaught)) {
                return localization.format(LstrId.LSTR_YOU_HAVE_TO_BE_PROMOTED_TO_S_OR_S_TO,
                        localization.className(getTier3LightClass(pClassType)),
                        localization.className(getTier3DarkClass(pClassType)));
            } else if (canMaster(getTier3LightClass(pClassType), skillBeingTaught, masteryLevelBeingTaught)) {
                return localization.format(LstrId.LSTR_YOU_HAVE_TO_BE_PROMOTED_TO_S_TO_LEARN,
                        localization.className(getTier3LightClass(pClassType)));
            } else if (canMaster(getTier3DarkClass(pClassType), skillBeingTaught, masteryLevelBeingTaught)) {
                return localization.format(LstrId.LSTR_YOU_HAVE_TO_BE_PROMOTED_TO_S_TO_LEARN,
                        localization.className(getTier3DarkClass(pClassType)));
            } else {
                return localization.format(LstrId.LSTR_THIS_SKILL_LEVEL_CAN_NOT_BE_LEARNED_BY,
                        localization.className(pClassType));
            }
        }

        // Not in your condition!
        if (!activePlayer.CanAct())
            return pNPCTopics[122].pText;

        // You must know the skill before you can become an expert in it!
        int skillLevel = activePlayer.getSkillValue(skillBeingTaught).level();
        if (skillLevel == 0)
            return pNPCTopics[131].pText;

        // You are already have this mastery in this skill.
        Mastery skillMastery = activePlayer.getSkillValue(skillBeingTaught).mastery();
        if (skillMastery.value() > teacherLevel + 1)
            return pNPCTopics[teacherLevel + 128].pText;

        boolean canLearn = true;

        if (masteryLevelBeingTaught == Mastery.MASTERY_EXPERT) {
            canLearn = skillLevel >= 4;
            gold_transaction_amount = skillMasteryCost.get(skillBeingTaught).expert();
        }

        if (masteryLevelBeingTaught == Mastery.MASTERY_MASTER) {
            switch (skillBeingTaught) {
                case SKILL_LIGHT -> canLearn = pParty._questBits.test(QuestBit.QBIT_LIGHT_GUILD_JOINED);
                case SKILL_DARK -> canLearn = pParty._questBits.test(QuestBit.QBIT_DARK_GUILD_JOINED);
                case SKILL_MERCHANT -> canLearn = activePlayer.GetBasePersonality() >= 50;
                case SKILL_BODYBUILDING -> canLearn = activePlayer.GetBaseEndurance() >= 50;
                case SKILL_LEARNING -> canLearn = activePlayer.GetBaseIntelligence() >= 50;
                default -> {}
            }
            canLearn = canLearn && (skillLevel >= 7) && (skillMastery == Mastery.MASTERY_EXPERT);
            gold_transaction_amount = skillMasteryCost.get(skillBeingTaught).master();
        }

        if (masteryLevelBeingTaught == Mastery.MASTERY_GRANDMASTER) {
            switch (skillBeingTaught) {
                case SKILL_LIGHT -> canLearn = activePlayer.isClass(CharacterClass.CLASS_ARCHAMGE) ||
                        activePlayer.isClass(CharacterClass.CLASS_PRIEST_OF_SUN);
                case SKILL_DARK -> canLearn = activePlayer.isClass(CharacterClass.CLASS_LICH) ||
                        activePlayer.isClass(CharacterClass.CLASS_PRIEST_OF_MOON);
                case SKILL_DODGE -> canLearn = activePlayer.pActiveSkills.get(Skill.SKILL_UNARMED).level() >= 10;
                case SKILL_UNARMED -> canLearn = activePlayer.pActiveSkills.get(Skill.SKILL_DODGE).level() >= 10;
                default -> {}
            }
            canLearn = canLearn && (skillLevel >= 10) && (skillMastery == Mastery.MASTERY_MASTER);
            gold_transaction_amount = skillMasteryCost.get(skillBeingTaught).grandmaster();
        }

        // You don't meet the requirements, and cannot be taught until you do.
        if (!canLearn)
            return pNPCTopics[127].pText;

        // You don't have enough gold!
        if (gold_transaction_amount > pParty.GetGold())
            return pNPCTopics[124].pText;

        membershipOrTrainingApproved = true;

        return localization.format(LstrId.LSTR_BECOME_S_IN_S_FOR_LU_GOLD,
                localization.masteryNameLong(masteryLevelBeingTaught), localization.skillName(skillBeingTaught),
                gold_transaction_amount);
    }

    private static boolean canMaster(CharacterClass classType, Skill skill, Mastery mastery) {
        return skillMaxMasteryPerClass.get(classType).get(skill).value() >= mastery.value();
    }

    public static String npcDialogueOptionString(DialogueId topic, NPCData npcData) {
        switch (topic) {
            case DIALOGUE_SCRIPTED_LINE_1:
                return pNPCTopics[npcData.dialogue_1_evt_id].pTopic;
            case DIALOGUE_SCRIPTED_LINE_2:
                return pNPCTopics[npcData.dialogue_2_evt_id].pTopic;
            case DIALOGUE_SCRIPTED_LINE_3:
                return pNPCTopics[npcData.dialogue_3_evt_id].pTopic;
            case DIALOGUE_SCRIPTED_LINE_4:
                return pNPCTopics[npcData.dialogue_4_evt_id].pTopic;
            case DIALOGUE_SCRIPTED_LINE_5:
                return pNPCTopics[npcData.dialogue_5_evt_id].pTopic;
            case DIALOGUE_SCRIPTED_LINE_6:
                return pNPCTopics[npcData.dialogue_6_evt_id].pTopic;
            case DIALOGUE_HIRE_FIRE:
                if (npcData.Hired()) {
                    return localization.format(LstrId.LSTR_DISMISS_S, npcData.name);
                } else {
                    return localization.str(LstrId.LSTR_HIRE);
                }
            case DIALOGUE_13_hiring_related:
                if (npcData.Hired()) {
                    return localization.format(LstrId.LSTR_DISMISS_S, npcData.name);
                } else {
                    return localization.str(LstrId.LSTR_JOIN);
                }
            case DIALOGUE_PROFESSION_DETAILS:
                return localization.str(LstrId.LSTR_MORE_INFORMATION);
            case DIALOGUE_MASTERY_TEACHER_LEARN:
                return masteryTeacherOptionString();
            case DIALOGUE_MAGIC_GUILD_JOIN:
                return joinGuildOptionString();
            case DIALOGUE_ARENA_SELECT_LORD:
                return localization.str(LstrId.LSTR_ARENA_DIFFICULTY_LORD);
            case DIALOGUE_ARENA_SELECT_KNIGHT:
                return localization.str(LstrId.LSTR_ARENA_DIFFICULTY_KNIGHT);
            case DIALOGUE_ARENA_SELECT_SQUIRE:
                return localization.str(LstrId.LSTR_ARENA_DIFFICULTY_SQUIRE);
            case DIALOGUE_ARENA_SELECT_PAGE:
                return localization.str(LstrId.LSTR_ARENA_DIFFICULTY_PAGE);
            case DIALOGUE_USE_HIRED_NPC_ABILITY:
                return GetProfessionActionText(npcData.profession);
            default:
                return "";
        }
    }

    public static List<DialogueId> prepareScriptedNPCDialogueTopics(NPCData npcData) {
        List<DialogueId> optionList = new ArrayList<>();

        if (npcData.canJoin)
            optionList.add(DialogueId.DIALOGUE_13_hiring_related);

        // TODO(Nik-RE-dev): place NPC events in array
        addScriptedTopic(optionList, npcData.dialogue_1_evt_id, DialogueId.DIALOGUE_SCRIPTED_LINE_1);
        addScriptedTopic(optionList, npcData.dialogue_2_evt_id, DialogueId.DIALOGUE_SCRIPTED_LINE_2);
        addScriptedTopic(optionList, npcData.dialogue_3_evt_id, DialogueId.DIALOGUE_SCRIPTED_LINE_3);
        addScriptedTopic(optionList, npcData.dialogue_4_evt_id, DialogueId.DIALOGUE_SCRIPTED_LINE_4);
        addScriptedTopic(optionList, npcData.dialogue_5_evt_id, DialogueId.DIALOGUE_SCRIPTED_LINE_5);
        addScriptedTopic(optionList, npcData.dialogue_6_evt_id, DialogueId.DIALOGUE_SCRIPTED_LINE_6);

        return optionList;
    }

    private static void addScriptedTopic(List<DialogueId> optionList, int eventId, DialogueId topic) {
        if (eventId != 0 && optionList.size() < 4 && canShowTopic(eventId))
            optionList.add(topic);
    }

    public static DialogueId handleScriptedNPCTopicSelection(DialogueId topic, NPCData npcData) {
        int eventId;

        if (topic == DialogueId.DIALOGUE_SCRIPTED_LINE_1) {
            eventId = npcData.dialogue_1_evt_id;
        } else if (topic == DialogueId.DIALOGUE_SCRIPTED_LINE_2) {
            eventId = npcData.dialogue_2_evt_id;
        } else if (topic == DialogueId.DIALOGUE_SCRIPTED_LINE_3) {
            eventId = npcData.dialogue_3_evt_id;
        } else if (topic == DialogueId.DIALOGUE_SCRIPTED_LINE_4) {
            eventId = npcData.dialogue_4_evt_id;
        } else if (topic == DialogueId.DIALOGUE_SCRIPTED_LINE_5) {
            eventId = npcData.dialogue_5_evt_id;
        } else {
            assert topic == DialogueId.DIALOGUE_SCRIPTED_LINE_6;
            eventId = npcData.dialogue_6_evt_id;
        }

        if (eventId == 311) {
            // Original code also listed this event which presumably opened bounty dialogue but MM7
            // use event 311 for some teleport in Bracada
            assert false;
            return DialogueId.DIALOGUE_MAIN;
        }

        if (eventId == 139) {
            oracleDialogue();
        } else if (eventId == 399) {
            return arenaMainDialogue();
        } else if (eventId >= 400 && eventId <= 410) {
            guildMembershipNPCTopicId = topic;
            current_npc_text = pNPCTopics[eventId - 301].pText;
            topicEventId = eventId;
            return DialogueId.DIALOGUE_MAGIC_GUILD_OFFER;
        } else if (eventId >= 200 && eventId <= 310) {
            current_npc_text = pNPCTopics[eventId + 168].pText;
            topicEventId = eventId;
            return DialogueId.DIALOGUE_MASTERY_TEACHER_OFFER;
        } else {
            current_npc_text = "";
            runEvent(new EvtContext(EvtSource.EVT_SOURCE_GLOBAL, eventId));
        }

        return DialogueId.DIALOGUE_MAIN;
    }

    public static List<DialogueId> listNPCDialogueOptions(DialogueId topic) {
        switch (topic) {
            case DIALOGUE_MAGIC_GUILD_OFFER:
                return List.of(DialogueId.DIALOGUE_MAGIC_GUILD_JOIN);
            case DIALOGUE_MASTERY_TEACHER_OFFER:
                return List.of(DialogueId.DIALOGUE_MASTERY_TEACHER_LEARN);
            case DIALOGUE_ARENA_WELCOME:
                return List.of(DialogueId.DIALOGUE_ARENA_SELECT_PAGE, DialogueId.DIALOGUE_ARENA_SELECT_SQUIRE,
                        DialogueId.DIALOGUE_ARENA_SELECT_KNIGHT, DialogueId.DIALOGUE_ARENA_SELECT_LORD);
            default:
                return List.of();
        }
    }

    public static void selectSpecialNPCTopicSelection(DialogueId topic, NPCData npcData) {
        if (topic == DialogueId.DIALOGUE_MASTERY_TEACHER_LEARN) {
            if (membershipOrTrainingApproved) {
                if (pParty.hasActiveCharacter()) {
                    int teacherLevel = (topicEventId - 200) % 3;
                    Skill skillBeingTaught = Skill.of((topicEventId - 200) / 3);
                    Mastery newMastery = Mastery.of(teacherLevel + 2);
                    CombinedSkillValue skillValue = CombinedSkillValue.increaseMastery(
                            pParty.activeCharacter().getSkillValue(skillBeingTaught), newMastery);
                    pParty.activeCharacter().setSkillValue(skillBeingTaught, skillValue);
                    pParty.activeCharacter().playReaction(SpeechId.SPEECH_SKILL_MASTERY_INC);
                    pParty.TakeGold(gold_transaction_amount);
                    engine._messageQueue.addMessageCurrentFrame(UIMessageType.UIMSG_Escape, 1, 0);
                }
            }
        } else if (topic == DialogueId.DIALOGUE_MAGIC_GUILD_JOIN) {
            if (membershipOrTrainingApproved) {
                AwardId guildMembershipAwardBit = membershipAwardForGuild(GuildId.of(topicEventId - 400));
                pParty.TakeGold(gold_transaction_amount, true);
                for (OeCharacter player : pParty.pCharacters)
                    player.giveAward(guildMembershipAwardBit);

                switch (guildMembershipNPCTopicId) {
                    case DIALOGUE_SCRIPTED_LINE_1:
                        if (npcData.dialogue_1_evt_id >= 400 && npcData.dialogue_1_evt_id <= 416)
                            npcData.dialogue_1_evt_id = 0;
                        break;
                    case DIALOGUE_SCRIPTED_LINE_2:
                        if (npcData.dialogue_2_evt_id >= 400 && npcData.dialogue_2_evt_id <= 416)
                            npcData.dialogue_2_evt_id = 0;
                        break;
                    case DIALOGUE_SCRIPTED_LINE_3:
                        if (npcData.dialogue_3_evt_id >= 400 && npcData.dialogue_3_evt_id <= 416)
                            npcData.dialogue_3_evt_id = 0;
                        break;
                    case DIALOGUE_SCRIPTED_LINE_4:
                        if (npcData.dialogue_4_evt_id >= 400 && npcData.dialogue_4_evt_id <= 416)
                            npcData.dialogue_4_evt_id = 0;
                        break;
                    case DIALOGUE_SCRIPTED_LINE_5:
                        if (npcData.dialogue_5_evt_id >= 400 && npcData.dialogue_5_evt_id <= 416)
                            npcData.dialogue_5_evt_id = 0;
                        break;
                    case DIALOGUE_SCRIPTED_LINE_6:
                        if (npcData.dialogue_6_evt_id >= 400 && npcData.dialogue_6_evt_id <= 416)
                            npcData.dialogue_6_evt_id = 0;
                        break;
                    default:
                        break;
                }

                engine._messageQueue.addMessageCurrentFrame(UIMessageType.UIMSG_Escape, 1, 0);
                if (pParty.hasActiveCharacter())
                    pParty.activeCharacter().playReaction(SpeechId.SPEECH_JOINED_GUILD);
            }
        } else if (topic == DialogueId.DIALOGUE_PROFESSION_DETAILS) {
            dialogue_show_profession_details = ~dialogue_show_profession_details;
        } else if (topic.value() >= DialogueId.DIALOGUE_ARENA_SELECT_PAGE.value() &&
                topic.value() <= DialogueId.DIALOGUE_ARENA_SELECT_LORD.value()) {
            prepareArenaFight(arenaLevelForDialogue(topic));
        } else if (topic == DialogueId.DIALOGUE_USE_HIRED_NPC_ABILITY) {
            int hirelingId;
            for (hirelingId = 0; hirelingId < pParty.pHirelings.length; hirelingId++)
                if (Ascii.noCaseEquals(pParty.pHirelings[hirelingId].name, npcData.name)) // TODO(captainurist): #unicode
                    break;
            assert hirelingId < pParty.pHirelings.length;
            if (UseNPCSkill(npcData.profession, hirelingId) == 0) {
                if (npcData.profession != NpcProfession.NPC_PROFESSION_GATE_MASTER)
                    npcData.hasUsedAbility = 1;
                engine._messageQueue.addMessageCurrentFrame(UIMessageType.UIMSG_Escape, 1, 0);
            } else {
                engine._statusBar.setEvent(LstrId.LSTR_YOUR_PACKS_ARE_ALREADY_FULL);
            }
        } else if (topic == DialogueId.DIALOGUE_HIRE_FIRE) {
            if (npcData.Hired()) {
                if (pNPCStats.uNumNewNPCs > 0) {
                    for (int i = 0; i < pNPCStats.uNumNewNPCs; ++i)
                        if (pNPCStats.pNPCData[i].Hired() && npcData.name.equals(pNPCStats.pNPCData[i].name))
                            pNPCStats.pNPCData[i].flags = pNPCStats.pNPCData[i].flags.without(NpcFlag.NPC_HIRED);
                }
                // TODO(captainurist): #unicode
                if (Ascii.noCaseEquals(pParty.pHirelings[0].name, npcData.name)) {
                    pParty.pHirelings[0] = new NPCData();
                } else if (Ascii.noCaseEquals(pParty.pHirelings[1].name, npcData.name)) {
                    pParty.pHirelings[1] = new NPCData();
                }
                pParty.hirelingScrollPosition = 0;
                pParty.CountHirelings();
                engine._messageQueue.addMessageCurrentFrame(UIMessageType.UIMSG_Escape, 1, 0);
                return;
            }
            if (!pParty.pHirelings[0].name.isEmpty() && !pParty.pHirelings[1].name.isEmpty()) {
                engine._statusBar.setEvent(LstrId.LSTR_I_CANNOT_JOIN_YOU_YOURE_PARTY_IS_FULL);
            } else {
                if (npcData.profession != NpcProfession.NPC_PROFESSION_BURGLAR) {
                    // burglars have no hiring price
                    if (pParty.GetGold() < pNPCStats.pProfessions.get(npcData.profession).uHirePrice) {
                        engine._statusBar.setEvent(LstrId.LSTR_YOU_DONT_HAVE_ENOUGH_GOLD);
                        dialogue_show_profession_details = 0;
                        if (pParty.hasActiveCharacter())
                            pParty.activeCharacter().playReaction(SpeechId.SPEECH_NOT_ENOUGH_GOLD);
                        return;
                    }
                    pParty.TakeGold((int) pNPCStats.pProfessions.get(npcData.profession).uHirePrice);
                }
                npcData.flags = npcData.flags.with(NpcFlag.NPC_HIRED);
                if (!pParty.pHirelings[0].name.isEmpty()) {
                    pParty.pHirelings[1] = npcData.copy();
                    pParty.pHireling2Name = npcData.name;
                } else {
                    pParty.pHirelings[0] = npcData.copy();
                    pParty.pHireling1Name = npcData.name;
                }
                pParty.hirelingScrollPosition = 0;
                pParty.CountHirelings();
                engine._messageQueue.addMessageCurrentFrame(UIMessageType.UIMSG_Escape, 1, 0);
                if (pParty.hasActiveCharacter())
                    pParty.activeCharacter().playReaction(SpeechId.SPEECH_HIRE_NPC);
            }
        }
    }
}
