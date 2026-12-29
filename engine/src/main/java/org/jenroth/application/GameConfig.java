package org.jenroth.application;

import static org.jenroth.io.InputAction.*;
import static org.jenroth.library.logger.LogLevel.LOG_INFO;

import java.util.ArrayList;
import java.util.List;

import org.jenroth.core.serialization.PlatformKeySerialization;
import org.jenroth.core.serialization.PlatformWindowModeSerialization;
import org.jenroth.engine.graphics.renderer.RendererType;
import org.jenroth.engine.graphics.renderer.TextureUpscalingMode;
import org.jenroth.engine.graphics.renderer.WidescreenMode;
import org.jenroth.engine.random.RandomEngineType;
import org.jenroth.library.color.Color;
import org.jenroth.library.config.Config;
import org.jenroth.library.config.ConfigEntry;
import org.jenroth.library.config.ConfigSection;
import org.jenroth.library.logger.LogLevel;
import org.jenroth.library.platform.PlatformKey;
import org.jenroth.library.platform.PlatformWindowMode;
import org.jenroth.utility.string.Format;

// TODO(captainurist): apply codestyle here.
public final class GameConfig extends Config {
    static {
        PlatformKeySerialization.init();
        PlatformWindowModeSerialization.init();
    }

    public static final class Audio extends ConfigSection {
        public Audio(GameConfig config) {
            super(config, "audio");
        }

        public final ConfigEntry<Boolean> DisableHRTF = new ConfigEntry<>(this, "disable_hrtf", true, "Disable HRTF for headphones.");
    }

    public final Audio audio = new Audio(this);

    public static final class Debug extends ConfigSection {
        public Debug(GameConfig config) {
            super(config, "debug");
        }

        public final ConfigEntry<Boolean> AllMagic = new ConfigEntry<>(this, "all_magic", false,
            "Enable all available spells for each character in spellbook bypassing all class restrictions. "
            + "Currently also all skills will behave like they are on GM level.");

        public final ConfigEntry<Boolean> InfiniteFood = new ConfigEntry<>(this, "infinite_food", false,
            "Enable unlimited food, using food won't spend it.");

        public final ConfigEntry<Boolean> InfiniteGold = new ConfigEntry<>(this, "infinite_gold", false,
            "Enable unlimited gold, paying in shops won't spend it.");

        public final ConfigEntry<Boolean> LightmapDecals = new ConfigEntry<>(this, "lightmap_decals", false,
            "Draw lightmap and decals outlines.");

        public final ConfigEntry<Boolean> PortalOutlines = new ConfigEntry<>(this, "portal_outlines", false,
            "Draw BLV portal outlines.");

        public final ConfigEntry<Boolean> Terrain = new ConfigEntry<>(this, "terrain", false,
            "Draw terrain as wireframe.");

        public final ConfigEntry<Boolean> TownPortal = new ConfigEntry<>(this, "town_portal", false,
            "Make all game locations reachable via town portal spell without requiring to visit them first.");

        public final ConfigEntry<Boolean> TurboSpeed = new ConfigEntry<>(this, "turbo_speed", false,
            "Increase party movement speed by 12x. Most likely you want to use that option with "
            + "no_damage option enabled as collision physics often will shoot you in the air.");

        public final ConfigEntry<Boolean> WizardEye = new ConfigEntry<>(this, "wizard_eye", false,
            "Activate wizard eye spell that never expires.");

        public final ConfigEntry<Boolean> ShowFPS = new ConfigEntry<>(this, "show_fps", false,
            "Show debug HUD with FPS and other debug information.");

        public final ConfigEntry<Boolean> ShowPickedFace = new ConfigEntry<>(this, "show_picked_face", false,
            "Face pointed with mouse will flash with red for buildings or green for dungeons.");

        public final ConfigEntry<Boolean> NoIntro = new ConfigEntry<>(this, "no_intro", false,
            "Skip intro movie on startup.");

        public final ConfigEntry<Boolean> NoLogo = new ConfigEntry<>(this, "no_logo", false,
            "Skip 3do logo on startup.");

        // TODO(captainurist): Move to [audio]?
        public final ConfigEntry<Boolean> NoSound = new ConfigEntry<>(this, "no_sound", false,
            "Don't play any sounds. Currently in-house movies are not affected.");

        public final ConfigEntry<Boolean> NoVideo = new ConfigEntry<>(this, "no_video", false,
            "Don't play any movies.");

        public final ConfigEntry<Boolean> NoActors = new ConfigEntry<>(this, "no_actors", false,
            "Disable all actors.");

        public final ConfigEntry<Boolean> NoDamage = new ConfigEntry<>(this, "no_damage", false,
            "Disable all incoming damage to party.");

        public final ConfigEntry<Boolean> NoDecorations = new ConfigEntry<>(this, "no_decorations", false,
            "Disable all decorations.");

        public final ConfigEntry<Boolean> NoMargaret = new ConfigEntry<>(this, "no_margareth", false,
            "Disable Margaret's tour messages on Emerald Island.");

        public final ConfigEntry<Boolean> CollisionOutlines = new ConfigEntry<>(this, "collision_outlines", false,
            "Draw actor and decoration collision cylinders for debugging.");

        public final ConfigEntry<LogLevel> LogLevel = new ConfigEntry<>(this, "log_level", LOG_INFO,
            "Default log level. One of 'none', 'trace', 'debug', 'info', 'warning', 'error' and 'critical'.");

        // TODO(captainurist): move all Trace* options into a separate section.

        public final ConfigEntry<Integer> TraceFrameTimeMs = new ConfigEntry<>(this, "trace_frame_time_ms", 100, Debug::validateFrameTime,
            "Number of milliseconds per frame when recording game traces.");

        public final ConfigEntry<RandomEngineType> TraceRandomEngine = new ConfigEntry<>(this, "trace_random_engine",
            RandomEngineType.RANDOM_ENGINE_MERSENNE_TWISTER,
            "Random engine to use for trace recording, 'sequential' or 'mersenne_twister'.");

        public final ConfigEntry<Boolean> TraceNoVideo = new ConfigEntry<>(this, "trace_no_video", true,
            "Don't play movies when recording traces.");

        public final ConfigEntry<Boolean> TraceNoPartyActorCollisions = new ConfigEntry<>(this, "trace_no_party_actor_collisions", false,
            "Disable collisions between the party and monsters on the map when recording traces.");

        public final ConfigEntry<Boolean> FullMonsterID = new ConfigEntry<>(this, "full_monster_id", false,
            "Full monster info on popup.");

        public final ConfigEntry<Boolean> OverrideBuiltInResources = new ConfigEntry<>(this, "override_built_in_resources", false,
            "Allow overriding built-in game resources (shaders and scripts) with files in game data folder.");

        public final ConfigEntry<Integer> FloorChecksEps = new ConfigEntry<>(this, "floor_checks_eps", 3, Debug::validateFloorChecksEps,
            "Maximum allowed slack for point-inside-a-polygon checks when calculating floor z level. "
            + "This is needed because there are actual holes in level geometry sometimes, up to several units wide.");

        public final ConfigEntry<Boolean> NoPartyActorCollisions = new ConfigEntry<>(this, "no_party_actor_collisions", false,
            "Disable collisions between the party and monsters on the map. Mainly useful for debugging and tests.");

        private static int validateFrameTime(int frameTime) {
            return Math.max(frameTime, 1);
        }

        private static int validateFloorChecksEps(int eps) {
            return Math.clamp(eps, 0, 10);
        }
    }

    public final Debug debug = new Debug(this);

    public static final class Gameplay extends ConfigSection {
        public Gameplay(GameConfig config) {
            super(config, "gameplay");
        }

        public final ConfigEntry<Boolean> AlternativeConditionPriorities = new ConfigEntry<>(this, "alternative_condition_priorities", true,
            "Use condition priorities from Grayface patches (e.g. Zombie has the lowest priority).");

        public final ConfigEntry<Integer> ArtifactLimit = new ConfigEntry<>(this, "artifact_limit", 13, Gameplay::validateArtifactLimit,
            "Max number of artifacts that the game can generate as loot in any one playthrough. Use 0 for unlimited.");

        public final ConfigEntry<Integer> ChestTryPlaceItems = new ConfigEntry<>(this, "chest_try_place_items", 2,
            "Fix problems with item loss in high-level chests. "
            + "Use 0 for vanilla behaviour, items that don't fit will be lost. "
            + "Use 1 to try to place items that didn't fit every time the chest is opened again. "
            + "Use 2 to try to place items that didn't fit every time an item is picked up from the chest.");

        public final ConfigEntry<Integer> Gravity = new ConfigEntry<>(this, "gravity", 5,
            "Gravity strength, the higher the more gravity, 0 disables gravity completely.");

        public final ConfigEntry<Integer> KeyboardInteractionDepth = new ConfigEntry<>(this, "keyboard_interaction_depth", 512,
            Gameplay::validateInteractionDepth,
            "Maximum range for item pickup / opening chests / activating levers / etc "
            + "with a keyboard (by pressing the interaction key, see keybindings.event_trigger).");

        public final ConfigEntry<Integer> MouseInteractionDepth = new ConfigEntry<>(this, "mouse_interaction_depth", 512,
            Gameplay::validateInteractionDepth,
            "Maximum range for item pickup / opening chests / activating levers / etc with a mouse.");

        public final ConfigEntry<Integer> MouseInfoDepthIndoor = new ConfigEntry<>(this, "mouse_info_depth_indoor", 16192,
            Gameplay::validateInteractionDepth,
            "Maximum range at which right clicking on a monster produces a popup indoors. "
            + "Status bar tips on mouse over use the same depth.");

        public final ConfigEntry<Integer> MouseInfoDepthOutdoor = new ConfigEntry<>(this, "mouse_info_depth_outdoor", 12800,
            Gameplay::validateInteractionDepth,
            "Maximum range at which right clicking on a monster produces a popup outdoors. "
            + "Default value is 12800 = 25 * 512, 25 map cells. "
            + "Status bar tips on mouse over use the same depth.");

        public final ConfigEntry<Integer> RangedAttackDepth = new ConfigEntry<>(this, "ranged_attack_depth", 5120,
            Gameplay::validateRangedAttackDepth,
            "Max depth for ranged attacks and ranged spells. "
            + "It's impossible to target monsters that are further away than this value.");

        public final ConfigEntry<Integer> MassSpellDepth = new ConfigEntry<>(this, "mass_spell_depth", 4096, Gameplay::validateRangedAttackDepth,
            "Max depth for mass spells, the ones that hit every monster in the viewport - Inferno, Turn Undead, "
            + "Mass Fear, Dispel Magic, Prismatic Light and Souldrinker. Vanilla used 4096 for all of them except "
            + "Souldrinker, which reached to the mouse info depth of 12800 outdoors and 16192 indoors.");

        public final ConfigEntry<Integer> MinRecoveryMelee = new ConfigEntry<>(this, "minimum_recovery_melee", 30, Gameplay::validateRecovery,
            "Minimum recovery time for melee weapons. Was 30 in vanilla.");

        public final ConfigEntry<Integer> MinRecoveryRanged = new ConfigEntry<>(this, "minimum_recovery_ranged", 5, Gameplay::validateRecovery,
            "Minimum recovery time for ranged weapons. Was 0 in vanilla, 5 in GrayFace patches.");

        public final ConfigEntry<Integer> MinRecoveryBlasters = new ConfigEntry<>(this, "minimum_recovery_blasters", 5, Gameplay::validateRecovery,
            "Minimum recovery time for blasters. Was 0 in vanilla, 5 in Grayface patches.");

        public final ConfigEntry<Integer> MaxFlightHeight = new ConfigEntry<>(this, "max_flight_height", 4000, Gameplay::validateMaxFlightHeight,
            "Maximum height for the fly spell.");

        public final ConfigEntry<Integer> NewGameFood = new ConfigEntry<>(this, "new_game_food", 7,
            "Starting food.");

        public final ConfigEntry<Integer> NewGameGold = new ConfigEntry<>(this, "new_game_gold", 200,
            "Starting gold.");

        public final ConfigEntry<Integer> PartyEyeLevel = new ConfigEntry<>(this, "party_eye_level", 160,
            "Party eye level.");

        public final ConfigEntry<Integer> PartyHeight = new ConfigEntry<>(this, "party_height", 192,
            "Party height.");

        public final ConfigEntry<Integer> PartyWalkSpeed = new ConfigEntry<>(this, "party_walk_speed", 384,
            "Party walk speed.");

        public final ConfigEntry<Integer> AoeDamageDistance = new ConfigEntry<>(this, "aoe_damage_distance", 512, Gameplay::validateAoeDistance,
            "Distance from point of impact of harmful AOE spell. "
            + "Characters and monsters will suffer damage if they are close to point of impact by this value.");

        public final ConfigEntry<Integer> ShrinkRayAoeDistance = new ConfigEntry<>(this, "shrink_ray_aoe_distance", 256,
            Gameplay::validateAoeDistance,
            "Distance from point of impact of Shrinking Ray cast at GM mastery. "
            + "Monsters will be affected by this spell if they are close to point of impact by this value.");

        public final ConfigEntry<Boolean> ShowUndentifiedItem = new ConfigEntry<>(this, "show_unidentified_item", true,
            "Show unidentified items with a green tint in inventory. "
            + "If not set, vanilla behavior will be used with green tint applied in shops only.");

        public final ConfigEntry<Boolean> TreatClubAsMace = new ConfigEntry<>(this, "treat_club_as_mace", false,
            "Treat clubs as maces. "
            + "In vanilla clubs are using a separate hidden skill and can be equipped without learning the mace skill.");

        public final ConfigEntry<Boolean> FixWaterWalkManaDrain = new ConfigEntry<>(this, "fix_water_walk_mana_drain", true,
            "Change water walk mana drain interval to 20 minutes. "
            + "Spell description says that mana is drained every 20 minutes, but in vanilla, it was every 5 minutes.");

        public final ConfigEntry<Float> SpellFailureRecoveryMod = new ConfigEntry<>(this, "spell_failure_recovery_mod", 0.5f,
            Gameplay::validateSpellFailureRecoveryMod,
            "Recovery time modifier when spell casting ended in failure for the reason where spell cannot be cast at all in current context. "
            + "Context include situation where outdoor spell is casted indoor or targeted spell is casted with no characters on screen.");

        public final ConfigEntry<Integer> QuickSavesCount = new ConfigEntry<>(this, "quick_saves_count", 4, Gameplay::validateQuickSaveCount,
            "How many quick saves have currently been used."
            + "This will rotate back to 0 when 5 saves has been reached.");

        public final ConfigEntry<Boolean> NoIndoorFallDamage = new ConfigEntry<>(this, "no_indoor_fall_damage", false,
            "Disable fall damage for indoor maps.");

        // TODO(captainurist): Needs a validator that maps NaN and out-of-range values into a finite range.
        public final ConfigEntry<Float> SpawnCountMultiplier = new ConfigEntry<>(this, "spawn_count_multiplier", 1.0f,
            "Multiplication factor for how many enemies are spawned over original.");

        public final ConfigEntry<Integer> MaxActors = new ConfigEntry<>(this, "max_actors", 500, Gameplay::validateMaxActors,
            "Limit to how many total actors are possible on a map.");

        public final ConfigEntry<Integer> MaxActiveAIActors = new ConfigEntry<>(this, "max_active_ai_actors", 30, Gameplay::validateMaxActiveAIActors,
            "Limit to how many actors can be in full AI state at once.");

        public final ConfigEntry<Boolean> RegenStacking = new ConfigEntry<>(this, "regen_stacking", true,
            "Disable for vanilla like mode where only one item will trigger HP/SP regeneration.");

        public final ConfigEntry<Boolean> DestroyDischargedWands = new ConfigEntry<>(this, "destroy_discharged_wands", false,
            "Destroy wands when they reach 0 charges.");

        public final ConfigEntry<Boolean> ShowProtectionMagicPower = new ConfigEntry<>(this, "show_prot_magic_power", true,
            "Display the remaining power of Protection from Magic in the Party Buffs popup.");

        public final ConfigEntry<Boolean> NoPotionsForEradicated = new ConfigEntry<>(this, "no_potions_for_eradicated", true,
            "Don't let eradicated characters drink potions. In vanilla a potion dropped on an eradicated "
            + "character's portrait is drunk normally.");

        public final ConfigEntry<Boolean> TurnBasedFocusSkipsIncapacitated = new ConfigEntry<>(this, "turn_based_focus_skips_incapacitated", true,
            "In turn-based mode move the focus off the active character as soon as it can no longer act. "
            + "In vanilla this check only runs on a turn tick, so a character incapacitated during the movement "
            + "phase keeps the focus until the next turn starts.");

        public final ConfigEntry<Boolean> AttackPreferencesIncludePromotions = new ConfigEntry<>(this, "attack_preferences_include_promotions", true,
            "Monster attack preferences for a class also match its promotions, so a monster that hunts clerics "
            + "also hunts priests. In vanilla only the base class matches.");

        public final ConfigEntry<Boolean> RegenKeepsOverflow = new ConfigEntry<>(this, "regen_keeps_overflow", true,
            "Regeneration never lowers HP or SP that is above the maximum, it only stops adding. "
            + "In vanilla the next regeneration tick snaps such values down to the maximum.");

        private static int validateMaxFlightHeight(int max_flight_height) {
            if (max_flight_height <= 0 || max_flight_height > 16192)
                return 4000;

            return max_flight_height;
        }

        private static int validateArtifactLimit(int artifact_limit) {
            if (artifact_limit < 0)
                return 0;

            return artifact_limit;
        }

        private static int validateInteractionDepth(int depth) {
            return Math.clamp(depth, 64, 16192);
        }

        private static int validateRangedAttackDepth(int depth) {
            return Math.clamp(depth, 64, 16192);
        }

        private static int validateAoeDistance(int depth) {
            return Math.clamp(depth, 64, 16192);
        }

        private static float validateSpellFailureRecoveryMod(float mod) {
            return Math.clamp(mod, 0.0f, 1.0f);
        }

        private static int validateRecovery(int recovery) {
            if (recovery < 0)
                return 0;

            return recovery;
        }

        private static int validateQuickSaveCount(int num) {
            return Math.clamp(num, 0, 4);
        }

        private static int validateMaxActors(int num) {
            return Math.clamp(num, 500, 5000);
        }

        private static int validateMaxActiveAIActors(int num) {
            return Math.clamp(num, 30, 500);
        }
    }

    public final Gameplay gameplay = new Gameplay(this);

    public static final class Gamepad extends ConfigSection {
        public Gamepad(GameConfig config) {
            super(config, "gamepad");
        }

        public final KeyConfigEntry AlwaysRun = new KeyConfigEntry(this, INPUT_ACTION_TOGGLE_ALWAYS_RUN, "always_run", PlatformKey.KEY_GAMEPAD_L3, "Always run toggle key.");
        public final KeyConfigEntry Attack = new KeyConfigEntry(this, INPUT_ACTION_ATTACK, "attack", PlatformKey.KEY_GAMEPAD_L1, "Attack key.");
        public final KeyConfigEntry AutoNotes = new KeyConfigEntry(this, INPUT_ACTION_OPEN_AUTONOTES, "auto_notes", PlatformKey.KEY_GAMEPAD_UP, "Open autonotes key.");
        public final KeyConfigEntry Backward = new KeyConfigEntry(this, INPUT_ACTION_MOVE_BACKWARDS, "backward", PlatformKey.KEY_GAMEPAD_LEFTSTICK_DOWN, "Walk backwards key.");
        public final KeyConfigEntry Cast = new KeyConfigEntry(this, INPUT_ACTION_OPEN_SPELLBOOK, "cast", PlatformKey.KEY_GAMEPAD_DOWN, "Cast a spell from spellbook key.");
        public final KeyConfigEntry CastReady = new KeyConfigEntry(this, INPUT_ACTION_QUICK_CAST, "cast_ready", PlatformKey.KEY_GAMEPAD_R1, "Cast a quick spell key.");
        public final KeyConfigEntry CenterView = new KeyConfigEntry(this, INPUT_ACTION_CENTER_VIEW, "center_view", PlatformKey.KEY_NONE, "Center view key.");
        public final KeyConfigEntry CharCycle = new KeyConfigEntry(this, INPUT_ACTION_NEXT_CHAR, "char_cycle", PlatformKey.KEY_NONE, "Switch between characters key.");
        public final KeyConfigEntry Combat = new KeyConfigEntry(this, INPUT_ACTION_TOGGLE_TURN_BASED, "combat", PlatformKey.KEY_GAMEPAD_START, "Switch between realtime and turn-based modes key.");
        public final KeyConfigEntry EventTrigger = new KeyConfigEntry(this, INPUT_ACTION_INTERACT, "event_trigger", PlatformKey.KEY_GAMEPAD_A, "Interaction key.");
        public final KeyConfigEntry FlyDown = new KeyConfigEntry(this, INPUT_ACTION_FLY_DOWN, "fly_down", PlatformKey.KEY_GAMEPAD_L2, "Fly down key.");
        public final KeyConfigEntry FlyUp = new KeyConfigEntry(this, INPUT_ACTION_FLY_UP, "fly_up", PlatformKey.KEY_GAMEPAD_R2, "Fly up key.");
        public final KeyConfigEntry Forward = new KeyConfigEntry(this, INPUT_ACTION_MOVE_FORWARD, "forward", PlatformKey.KEY_GAMEPAD_LEFTSTICK_UP, "Move forward key.");
        public final KeyConfigEntry Jump = new KeyConfigEntry(this, INPUT_ACTION_JUMP, "jump", PlatformKey.KEY_GAMEPAD_Y, "Jump key.");
        public final KeyConfigEntry Land = new KeyConfigEntry(this, INPUT_ACTION_FLY_LAND, "land", PlatformKey.KEY_GAMEPAD_R3, "Land key.");
        public final KeyConfigEntry Left = new KeyConfigEntry(this, INPUT_ACTION_TURN_LEFT, "left", PlatformKey.KEY_GAMEPAD_RIGHTSTICK_LEFT, "Turn left key.");
        public final KeyConfigEntry LookDown = new KeyConfigEntry(this, INPUT_ACTION_LOOK_DOWN, "look_down", PlatformKey.KEY_GAMEPAD_RIGHTSTICK_DOWN, "Look down key.");
        public final KeyConfigEntry LookUp = new KeyConfigEntry(this, INPUT_ACTION_LOOK_UP, "look_up", PlatformKey.KEY_GAMEPAD_RIGHTSTICK_UP, "Look up key.");
        public final KeyConfigEntry MapBook = new KeyConfigEntry(this, INPUT_ACTION_OPEN_MAP, "map_book", PlatformKey.KEY_GAMEPAD_LEFT, "Open map key.");
        public final KeyConfigEntry Pass = new KeyConfigEntry(this, INPUT_ACTION_PASS, "pass", PlatformKey.KEY_GAMEPAD_GUIDE, "Pass turn key.");
        public final KeyConfigEntry Quest = new KeyConfigEntry(this, INPUT_ACTION_OPEN_QUESTS, "quest", PlatformKey.KEY_GAMEPAD_RIGHT, "Open quest book key.");
        public final KeyConfigEntry QuickReference = new KeyConfigEntry(this, INPUT_ACTION_OPEN_QUICK_REFERENCE, "quick_reference", PlatformKey.KEY_NONE, "Open quick reference menu key.");
        public final KeyConfigEntry Rest = new KeyConfigEntry(this, INPUT_ACTION_REST, "rest", PlatformKey.KEY_GAMEPAD_BACK, "Rest key.");
        public final KeyConfigEntry Right = new KeyConfigEntry(this, INPUT_ACTION_TURN_RIGHT, "right", PlatformKey.KEY_GAMEPAD_RIGHTSTICK_RIGHT, "Turn right key.");
        public final KeyConfigEntry StepLeft = new KeyConfigEntry(this, INPUT_ACTION_STRAFE_LEFT, "step_left", PlatformKey.KEY_GAMEPAD_LEFTSTICK_LEFT, "Strafe left key.");
        public final KeyConfigEntry StepRight = new KeyConfigEntry(this, INPUT_ACTION_STRAFE_RIGHT, "step_right", PlatformKey.KEY_GAMEPAD_LEFTSTICK_RIGHT, "Strafe right key.");
        public final KeyConfigEntry TimeCalendar = new KeyConfigEntry(this, INPUT_ACTION_OPEN_CALENDAR, "time_calendar", PlatformKey.KEY_NONE, "Open calendar key.");
        public final KeyConfigEntry Yell = new KeyConfigEntry(this, INPUT_ACTION_YELL, "yell", PlatformKey.KEY_GAMEPAD_X, "Yell key.");
        public final KeyConfigEntry ZoomIn = new KeyConfigEntry(this, INPUT_ACTION_ZOOM_IN, "zoom_in", PlatformKey.KEY_NONE, "Zoom in automap key.");
        public final KeyConfigEntry ZoomOut = new KeyConfigEntry(this, INPUT_ACTION_ZOOM_OUT, "zoom_out", PlatformKey.KEY_NONE, "Zoom out automap key.");
        public final KeyConfigEntry QuickSave = new KeyConfigEntry(this, INPUT_ACTION_QUICK_SAVE, "quick_save", PlatformKey.KEY_NONE, "Quick save key.");
        public final KeyConfigEntry QuickLoad = new KeyConfigEntry(this, INPUT_ACTION_QUICK_LOAD, "quick_load", PlatformKey.KEY_NONE, "Quick load key.");
        public final KeyConfigEntry History = new KeyConfigEntry(this, INPUT_ACTION_OPEN_HISTORY, "history", PlatformKey.KEY_NONE, "History book key.");
        public final KeyConfigEntry Stats = new KeyConfigEntry(this, INPUT_ACTION_OPEN_STATS, "stats", PlatformKey.KEY_GAMEPAD_A, "Stats tab key.");
        public final KeyConfigEntry Skills = new KeyConfigEntry(this, INPUT_ACTION_OPEN_SKILLS, "skills", PlatformKey.KEY_GAMEPAD_X, "Skills tab key.");
        public final KeyConfigEntry Inventory = new KeyConfigEntry(this, INPUT_ACTION_OPEN_INVENTORY, "inventory", PlatformKey.KEY_GAMEPAD_Y, "Inventory tab key.");
        public final KeyConfigEntry Awards = new KeyConfigEntry(this, INPUT_ACTION_OPEN_AWARDS, "awards", PlatformKey.KEY_GAMEPAD_L1, "Stats tab key.");
        public final KeyConfigEntry NewGame = new KeyConfigEntry(this, INPUT_ACTION_NEW_GAME, "new_game", PlatformKey.KEY_GAMEPAD_A, "New Game menu key.");
        public final KeyConfigEntry SaveGame = new KeyConfigEntry(this, INPUT_ACTION_SAVE_GAME, "save_game", PlatformKey.KEY_GAMEPAD_Y, "Save Game menu key.");
        public final KeyConfigEntry LoadGame = new KeyConfigEntry(this, INPUT_ACTION_LOAD_GAME, "load_game", PlatformKey.KEY_GAMEPAD_X, "Load Game menu key.");
        public final KeyConfigEntry ExitGame = new KeyConfigEntry(this, INPUT_ACTION_EXIT_GAME, "exit_game", PlatformKey.KEY_GAMEPAD_B, "Exit Game key.");
        public final KeyConfigEntry ReturnToGame = new KeyConfigEntry(this, INPUT_ACTION_BACK_TO_GAME, "return_to_game", PlatformKey.KEY_GAMEPAD_B, "Return to Game mode key.");
        public final KeyConfigEntry Controls = new KeyConfigEntry(this, INPUT_ACTION_OPEN_CONTROLS, "controls", PlatformKey.KEY_GAMEPAD_L1, "Controls change menu key.");
        public final KeyConfigEntry Options = new KeyConfigEntry(this, INPUT_ACTION_OPEN_OPTIONS, "options", PlatformKey.KEY_GAMEPAD_R1, "Options menu key.");
        public final KeyConfigEntry Credits = new KeyConfigEntry(this, INPUT_ACTION_SHOW_CREDITS, "credits", PlatformKey.KEY_GAMEPAD_Y, "Credits menu key.");
        public final KeyConfigEntry Clear = new KeyConfigEntry(this, INPUT_ACTION_PARTY_CREATION_CLEAR, "clear", PlatformKey.KEY_GAMEPAD_Y, "Clear button in New Party Creation menu.");
        public final KeyConfigEntry Return = new KeyConfigEntry(this, INPUT_ACTION_PARTY_CREATION_DONE, "return", PlatformKey.KEY_GAMEPAD_A, "Ok button in New Party Creation menu.");
        public final KeyConfigEntry Minus = new KeyConfigEntry(this, INPUT_ACTION_PARTY_CREATION_DEC, "minus", PlatformKey.KEY_GAMEPAD_L1, "Minus button in New Party Creation menu.");
        public final KeyConfigEntry Plus = new KeyConfigEntry(this, INPUT_ACTION_PARTY_CREATION_INC, "plus", PlatformKey.KEY_GAMEPAD_R1, "Plus button in New Party Creation menu.");
        public final KeyConfigEntry Yes = new KeyConfigEntry(this, INPUT_ACTION_TRANSITION_YES, "yes", PlatformKey.KEY_GAMEPAD_A, "Yes answer key.");
        public final KeyConfigEntry No = new KeyConfigEntry(this, INPUT_ACTION_TRANSITION_NO, "no", PlatformKey.KEY_GAMEPAD_B, "No answer key.");
        public final KeyConfigEntry Rest8Hours = new KeyConfigEntry(this, INPUT_ACTION_REST_HEAL, "rest_8_hours", PlatformKey.KEY_GAMEPAD_BACK, "Rest for 8 hours key in Rest menu.");
        public final KeyConfigEntry WaitTillDawn = new KeyConfigEntry(this, INPUT_ACTION_REST_WAIT_TILL_DAWN, "wait_till_dawn", PlatformKey.KEY_GAMEPAD_Y, "Wait till dawn key in Rest menu.");
        public final KeyConfigEntry WaitHour = new KeyConfigEntry(this, INPUT_ACTION_REST_WAIT_1_HOUR, "wait_hour", PlatformKey.KEY_GAMEPAD_X, "Wait one hour key in Rest menu.");
        public final KeyConfigEntry Wait5Minutes = new KeyConfigEntry(this, INPUT_ACTION_REST_WAIT_5_MINUTES, "wait_5_minutes", PlatformKey.KEY_GAMEPAD_A, "Wait 5 minutes key in Rest menu.");
        public final KeyConfigEntry Screenshot = new KeyConfigEntry(this, INPUT_ACTION_TAKE_SCREENSHOT, "screenshot", PlatformKey.KEY_NONE, "Make screenshot key.");
        public final KeyConfigEntry Console = new KeyConfigEntry(this, INPUT_ACTION_OPEN_CONSOLE, "console", PlatformKey.KEY_NONE, "Show/Hide overlays key.");
        public final KeyConfigEntry SelectChar1 = new KeyConfigEntry(this, INPUT_ACTION_SELECT_CHAR_1, "select_char_1", PlatformKey.KEY_NONE, "Select 1 character key.");
        public final KeyConfigEntry SelectChar2 = new KeyConfigEntry(this, INPUT_ACTION_SELECT_CHAR_2, "select_char_2", PlatformKey.KEY_NONE, "Select 2 character key.");
        public final KeyConfigEntry SelectChar3 = new KeyConfigEntry(this, INPUT_ACTION_SELECT_CHAR_3, "select_char_3", PlatformKey.KEY_NONE, "Select 3 character key.");
        public final KeyConfigEntry SelectChar4 = new KeyConfigEntry(this, INPUT_ACTION_SELECT_CHAR_4, "select_char_4", PlatformKey.KEY_NONE, "Select 4 character key.");
        public final KeyConfigEntry SelectNPC1 = new KeyConfigEntry(this, INPUT_ACTION_SELECT_NPC_1, "select_npc_1", PlatformKey.KEY_NONE, "Select 1 hireling key.");
        public final KeyConfigEntry SelectNPC2 = new KeyConfigEntry(this, INPUT_ACTION_SELECT_NPC_2, "select_npc_2", PlatformKey.KEY_NONE, "Select 2 hireling key.");
        public final KeyConfigEntry DialogUp = new KeyConfigEntry(this, INPUT_ACTION_DIALOG_UP, "dialog_up", PlatformKey.KEY_GAMEPAD_UP, "Dialog up key.");
        public final KeyConfigEntry DialogDown = new KeyConfigEntry(this, INPUT_ACTION_DIALOG_DOWN, "dialog_down", PlatformKey.KEY_GAMEPAD_DOWN, "Dialog down key.");
        public final KeyConfigEntry DialogLeft = new KeyConfigEntry(this, INPUT_ACTION_DIALOG_LEFT, "dialog_left", PlatformKey.KEY_GAMEPAD_LEFT, "Dialog left key.");
        public final KeyConfigEntry DialogRight = new KeyConfigEntry(this, INPUT_ACTION_DIALOG_RIGHT, "dialog_right", PlatformKey.KEY_GAMEPAD_RIGHT, "Dialog right key.");
        public final KeyConfigEntry DialogSelect = new KeyConfigEntry(this, INPUT_ACTION_DIALOG_PRESS, "dialog_select", PlatformKey.KEY_GAMEPAD_A, "Dialog select key.");
        public final KeyConfigEntry Escape = new KeyConfigEntry(this, INPUT_ACTION_ESCAPE, "escape", PlatformKey.KEY_GAMEPAD_B, "Escape key.");
        public final KeyConfigEntry ToggleWindowMode = new KeyConfigEntry(this, INPUT_ACTION_TOGGLE_WINDOW_MODE, "toggle_window_mode", PlatformKey.KEY_NONE, "Toggle window mode key.");
    }

    public final Gamepad gamepad = new Gamepad(this);

    public static final class Graphics extends ConfigSection {
        public Graphics(GameConfig config) {
            super(config, "graphics");
        }

        public final ConfigEntry<RendererType> Renderer = new ConfigEntry<>(this, "renderer", RendererType.RENDERER_VULKAN, "Renderer to use, 'Vulkan', 'OpenGL' or 'OpenGLES'.");

        public final ConfigEntry<Boolean> BloodSplats = new ConfigEntry<>(this, "bloodsplats", true, "Enable bloodsplats under corpses.");

        public final ConfigEntry<Float> BloodSplatsMultiplier = new ConfigEntry<>(this, "bloodsplats_multiplier", 1.0f, "Bloodsplats radius multiplier.");

        public final ConfigEntry<Boolean> BloodSplatsFade = new ConfigEntry<>(this, "bloodsplats_fade", true, "Enable bloodsplats fading.");

        public final ConfigEntry<Float> ClipFarDistance = new ConfigEntry<>(this, "clip_far_distance", 16192.0f, "Far clip distance.");
        public final ConfigEntry<Float> ClipNearDistance = new ConfigEntry<>(this, "clip_near_distance", 32.0f, "Near clip distance.");

        public final ConfigEntry<Boolean> ColoredLights = new ConfigEntry<>(this, "colored_lights", true, "Enable colored lights.");

        public final ConfigEntry<Boolean> Fog = new ConfigEntry<>(this, "fog", true, "Enable fog effect. Used at far clip and in foggy weather.");

        public final ConfigEntry<Integer> FogHorizon = new ConfigEntry<>(this, "fog_horizon", 39, "Fog height for bottom sky horizon.");

        public final ConfigEntry<Float> FogDepthRatio = new ConfigEntry<>(this, "fog_ratio", 0.75f, "Starting depth ratio of distance fog.");

        public final ConfigEntry<Integer> FPSLimit = new ConfigEntry<>(this, "fps_limit", 60, "FPS limit. Use 0 for unlimited.");

        public final ConfigEntry<Integer> Gamma = new ConfigEntry<>(this, "gamma", 4, Graphics::validateGamma, "Gamma level, can be used to adjust brightness.");

        public final ConfigEntry<Integer> HouseMovieX1 = new ConfigEntry<>(this, "house_movie_x1", 8, "Viewport top-left offset for in-house movies.");
        public final ConfigEntry<Integer> HouseMovieY1 = new ConfigEntry<>(this, "house_movie_y1", 8, "Viewport top-left offset for in-house movies.");

        public final ConfigEntry<Integer> HouseMovieX2 = new ConfigEntry<>(this, "house_movie_x2", 172, "Viewport bottom-right offset for in-house movies.");
        public final ConfigEntry<Integer> HouseMovieY2 = new ConfigEntry<>(this, "house_movie_y2", 128, "Viewport bottom-right offset for in-house movies.");

        public final ConfigEntry<Integer> MaxVisibleSectors = new ConfigEntry<>(this, "maxvisiblesectors", 10, Graphics::validateMaxSectors, "Max number of BSP sectors to display.");

        public final ConfigEntry<Boolean> SeasonsChange = new ConfigEntry<>(this, "seasons_change", true,
            "Allow changing trees/ground depending on current season (originally was only used in MM6).");

        public final ConfigEntry<Boolean> Snow = new ConfigEntry<>(this, "snow", false,
            "Snow effect from MM6 (where it was activated by events). Currently it shows every third day in winter.");

        public final ConfigEntry<Boolean> Tinting = new ConfigEntry<>(this, "tinting", false,
            "Enable vanilla's monster coloring method from hardware mode. "
            + "Where monsters look as if a bucket of paint was thrown at them.");

        public final ConfigEntry<Integer> TorchlightDistance = new ConfigEntry<>(this, "torchlight_distance", 800, Graphics::validateTorchlight,
            "Torchlight distance per power level. Use 0 to disable torchlight.");

        public final ConfigEntry<Integer> TorchlightFlicker = new ConfigEntry<>(this, "torchlight_flicker", 0, Graphics::validateTorchlight,
            "Torchlight lighting flicker effect distance. Use 0 to disable flicker.");

        public final ConfigEntry<Boolean> VSync = new ConfigEntry<>(this, "vsync", false, "Enable synchronization of framerate with monitor vertical refresh rate.");

        public final ConfigEntry<Integer> ViewPortX1 = new ConfigEntry<>(this, "viewport_x1", 8, "Viewport top-left offset.");
        public final ConfigEntry<Integer> ViewPortY1 = new ConfigEntry<>(this, "viewport_y1", 8, "Viewport top-left offset.");

        public final ConfigEntry<Integer> ViewPortX2 = new ConfigEntry<>(this, "viewport_x2", 172, "Viewport bottom-right offset.");
        public final ConfigEntry<Integer> ViewPortY2 = new ConfigEntry<>(this, "viewport_y2", 128, "Viewport bottom-right offset.");

        public final ConfigEntry<Integer> RenderWidth = new ConfigEntry<>(this, "render_width", 640, Graphics::validateRenderWidth, "Internal rendered resolution width");
        public final ConfigEntry<Integer> RenderHeight = new ConfigEntry<>(this, "render_height", 480, Graphics::validateRenderHeight, "Internal rendered resolution height");

        // TODO(captainurist): #enum, will need to support cycleIncrement for enums entries.
        public final ConfigEntry<Integer> RenderFilter = new ConfigEntry<>(this, "render_filter", 2, Graphics::validateRenderFilter,
            "Filtering method when scaling rendered framebuffer to window dimensions if they differ."
            + " 0 - disabled (render dimensions will always match window dimensions), 1 - linear filter, 2 - nearest filter");

        public final ConfigEntry<WidescreenMode> WidescreenMode = new ConfigEntry<>(this, "widescreen_mode",
            org.jenroth.engine.graphics.renderer.WidescreenMode.WIDESCREEN_ANCHORED_HUD,
            "Widescreen aspect ratio mode: 'anchored_hud' (1a, default - native widescreen 3D with anchored HUD), "
            + "'floating_hud' (1b - edge-to-edge 3D with translucent floating HUD), or 'classic' (4:3).");

        public final ConfigEntry<Boolean> Fsr3NativeAA = new ConfigEntry<>(this, "fsr3_native_aa", true,
            "Enable FSR 3 Native AA (temporal anti-aliasing with sub-pixel jitter and RCAS sharpening) for 3D rendering.");

        public final ConfigEntry<Float> Fsr3Sharpness = new ConfigEntry<>(this, "fsr3_sharpness", 0.5f,
            Graphics::validateFsr3Sharpness,
            "RCAS sharpening strength for FSR 3 Native AA, from 0.0 (none) to 1.0 (maximum).");

        public final ConfigEntry<TextureUpscalingMode> TextureUpscaling = new ConfigEntry<>(this, "texture_upscaling",
            TextureUpscalingMode.TEXTURE_UPSCALING_GPU,
            "Texture upscaling mode: 'off' (disabled), 'gpu' (default - live GPU edge-directed upscaling), "
            + "or 'jscyl' (AI ncnn upscaling via io.github.jscyl with disk caching). Legacy 'true'/'false' values are accepted.");

        public final ConfigEntry<Boolean> JscylVulkan = new ConfigEntry<>(this, "jscyl_vulkan", true,
            "Use Vulkan GPU acceleration for jscyl ncnn texture upscaling when texture_upscaling = 'jscyl'.");

        public final ConfigEntry<String> JscylModel = new ConfigEntry<>(this, "jscyl_model", "",
            "Optional custom ncnn model base path (without .param/.bin extension) or bundled model name "
            + "(e.g. 'realesrgan-x4plus', 'realesr-animevideov3-x4', 'realesr-animevideov3-x2') for jscyl upscaling. "
            + "Leave empty to use the bundled realesrgan-x4plus 4x model.");

        public final ConfigEntry<Boolean> RayTracing = new ConfigEntry<>(this, "ray_tracing", false,
            "Enable hardware-accelerated Vulkan ray tracing (shadows, water reflections, ambient occlusion, "
            + "and single-bounce indirect lighting). Requires a Vulkan 1.2+ GPU with VK_KHR_ray_query support.");

        public final ConfigEntry<Boolean> PathTracing = new ConfigEntry<>(this, "path_tracing", false,
            "Enable hardware-accelerated Vulkan multi-bounce path tracing (physically-based global illumination, "
            + "soft shadows, water reflections, and temporal-spatial denoising). Requires a Vulkan 1.2+ GPU with "
            + "VK_KHR_ray_query support. Takes precedence over ray_tracing when both are enabled.");

        public final ConfigEntry<Integer> PathTracingBounces = new ConfigEntry<>(this, "path_tracing_bounces", 3,
            Graphics::validatePathTracingBounces,
            "Maximum light bounces per path when path_tracing is enabled (1 to 6).");

        public final ConfigEntry<Boolean> PathTracingDenoise = new ConfigEntry<>(this, "path_tracing_denoise", true,
            "Enable SVGF spatiotemporal wavelet denoiser (albedo demodulation, HDR temporal accumulation, "
            + "and 4-pass A-Trous edge-stopping filter) to remove Monte Carlo path tracing noise.");

        public final ConfigEntry<Float> Saturation = new ConfigEntry<>(this, "saturation", 0.65f, "Colour saturation multiplier for textures and palettes");
        public final ConfigEntry<Float> Lightness = new ConfigEntry<>(this, "lightness", 1.1f, "Colour lightness multiplier for textures and palettes");

        public final ConfigEntry<Boolean> AlwaysCustomCursor = new ConfigEntry<>(this, "always_custom_cursor", false,
            "Always draw a custom cursor using the graphics API and hide the system cursor, even if it's the default mouse arrow cursor.");

        public final ConfigEntry<Boolean> GenerateTiles = new ConfigEntry<>(this, "generate_tiles", true,
            "Auto-generate missing tiles on startup and use them where appropriate. MM7 missed some tile transitions, this option fixes this issue.");

        public final ConfigEntry<Color> DefaultLightColor = new ConfigEntry<>(this, "default_light_color", new Color(185, 185, 185), "Some light sources have black color. Use this color for such lights instead.");
        public final ConfigEntry<Boolean> AddMoreLights = new ConfigEntry<>(this, "add_more_lights", true, "add light sources to pedestals/cauldrons/etc (as in MM8)");
        public final ConfigEntry<Integer> DefaultLightRadius = new ConfigEntry<>(this, "default_light_radius", 172, "Light radius of the additional lights.");

        private static int validateGamma(int level) {
            return Math.clamp(level, 0, 9);
        }

        private static int validateMaxSectors(int sectors) {
            return Math.clamp(sectors, 1, 150);
        }

        private static int validateTorchlight(int distance) {
            if (distance < 0)
                return 0;

            return distance;
        }

        private static int validateRenderWidth(int dimension) {
            if (dimension < 640)
                return 640;

            return dimension;
        }

        private static int validateRenderHeight(int dimension) {
            if (dimension < 480)
                return 480;

            return dimension;
        }

        private static int validateRenderFilter(int filter) {
            return Math.clamp(filter, 0, 2);
        }

        private static float validateFsr3Sharpness(float sharpness) {
            return Math.clamp(sharpness, 0.0f, 1.0f);
        }

        private static int validatePathTracingBounces(int bounces) {
            return Math.clamp(bounces, 1, 6);
        }
    }

    public final Graphics graphics = new Graphics(this);

    public static final class Keybindings extends ConfigSection {
        public Keybindings(GameConfig config) {
            super(config, "keybindings");
        }

        public final KeyConfigEntry AlwaysRun = new KeyConfigEntry(this, INPUT_ACTION_TOGGLE_ALWAYS_RUN, "always_run", PlatformKey.KEY_U, "Always run toggle key.");
        public final KeyConfigEntry Attack = new KeyConfigEntry(this, INPUT_ACTION_ATTACK, "attack", PlatformKey.KEY_A, "Attack key.");
        public final KeyConfigEntry AutoNotes = new KeyConfigEntry(this, INPUT_ACTION_OPEN_AUTONOTES, "auto_notes", PlatformKey.KEY_N, "Open autonotes key.");
        public final KeyConfigEntry Backward = new KeyConfigEntry(this, INPUT_ACTION_MOVE_BACKWARDS, "backward", PlatformKey.KEY_DOWN, "Walk backwards key.");
        public final KeyConfigEntry Cast = new KeyConfigEntry(this, INPUT_ACTION_OPEN_SPELLBOOK, "cast", PlatformKey.KEY_C, "Cast a spell from spellbook key.");
        public final KeyConfigEntry CastReady = new KeyConfigEntry(this, INPUT_ACTION_QUICK_CAST, "cast_ready", PlatformKey.KEY_S, "Cast a quick spell key.");
        public final KeyConfigEntry CenterView = new KeyConfigEntry(this, INPUT_ACTION_CENTER_VIEW, "center_view", PlatformKey.KEY_END, "Center view key.");
        public final KeyConfigEntry CharCycle = new KeyConfigEntry(this, INPUT_ACTION_NEXT_CHAR, "char_cycle", PlatformKey.KEY_TAB, "Switch between characters key.");
        public final KeyConfigEntry Combat = new KeyConfigEntry(this, INPUT_ACTION_TOGGLE_TURN_BASED, "combat", PlatformKey.KEY_RETURN, "Switch between realtime and turn-based modes key.");
        public final KeyConfigEntry EventTrigger = new KeyConfigEntry(this, INPUT_ACTION_INTERACT, "event_trigger", PlatformKey.KEY_SPACE, "Interaction key.");
        public final KeyConfigEntry FlyDown = new KeyConfigEntry(this, INPUT_ACTION_FLY_DOWN, "fly_down", PlatformKey.KEY_INSERT, "Fly down key.");
        public final KeyConfigEntry FlyUp = new KeyConfigEntry(this, INPUT_ACTION_FLY_UP, "fly_up", PlatformKey.KEY_PAGEUP, "Fly up key.");
        public final KeyConfigEntry Forward = new KeyConfigEntry(this, INPUT_ACTION_MOVE_FORWARD, "forward", PlatformKey.KEY_UP, "Move forward key.");
        public final KeyConfigEntry Jump = new KeyConfigEntry(this, INPUT_ACTION_JUMP, "jump", PlatformKey.KEY_X, "Jump key.");
        public final KeyConfigEntry Land = new KeyConfigEntry(this, INPUT_ACTION_FLY_LAND, "land", PlatformKey.KEY_HOME, "Land key.");
        public final KeyConfigEntry Left = new KeyConfigEntry(this, INPUT_ACTION_TURN_LEFT, "left", PlatformKey.KEY_LEFT, "Turn left key.");
        public final KeyConfigEntry LookDown = new KeyConfigEntry(this, INPUT_ACTION_LOOK_DOWN, "look_down", PlatformKey.KEY_DELETE, "Look down key.");
        public final KeyConfigEntry LookUp = new KeyConfigEntry(this, INPUT_ACTION_LOOK_UP, "look_up", PlatformKey.KEY_PAGEDOWN, "Look up key.");
        public final KeyConfigEntry MapBook = new KeyConfigEntry(this, INPUT_ACTION_OPEN_MAP, "map_book", PlatformKey.KEY_M, "Open map key.");
        public final KeyConfigEntry Pass = new KeyConfigEntry(this, INPUT_ACTION_PASS, "pass", PlatformKey.KEY_B, "Pass turn key.");
        public final KeyConfigEntry Quest = new KeyConfigEntry(this, INPUT_ACTION_OPEN_QUESTS, "quest", PlatformKey.KEY_Q, "Open quest book key.");
        public final KeyConfigEntry QuickReference = new KeyConfigEntry(this, INPUT_ACTION_OPEN_QUICK_REFERENCE, "quick_reference", PlatformKey.KEY_Z, "Open quick reference menu key.");
        public final KeyConfigEntry Rest = new KeyConfigEntry(this, INPUT_ACTION_REST, "rest", PlatformKey.KEY_R, "Rest key.");
        public final KeyConfigEntry Right = new KeyConfigEntry(this, INPUT_ACTION_TURN_RIGHT, "right", PlatformKey.KEY_RIGHT, "Turn right key.");
        public final KeyConfigEntry StepLeft = new KeyConfigEntry(this, INPUT_ACTION_STRAFE_LEFT, "step_left", PlatformKey.KEY_LEFTBRACKET, "Strafe left key.");
        public final KeyConfigEntry StepRight = new KeyConfigEntry(this, INPUT_ACTION_STRAFE_RIGHT, "step_right", PlatformKey.KEY_RIGHTBRACKET, "Strafe right key.");
        public final KeyConfigEntry TimeCalendar = new KeyConfigEntry(this, INPUT_ACTION_OPEN_CALENDAR, "time_calendar", PlatformKey.KEY_T, "Open calendar key.");
        public final KeyConfigEntry Yell = new KeyConfigEntry(this, INPUT_ACTION_YELL, "yell", PlatformKey.KEY_Y, "Yell key.");
        public final KeyConfigEntry ZoomIn = new KeyConfigEntry(this, INPUT_ACTION_ZOOM_IN, "zoom_in", PlatformKey.KEY_ADD, "Zoom in automap key.");
        public final KeyConfigEntry ZoomOut = new KeyConfigEntry(this, INPUT_ACTION_ZOOM_OUT, "zoom_out", PlatformKey.KEY_SUBTRACT, "Zoom out automap key.");
        public final KeyConfigEntry QuickSave = new KeyConfigEntry(this, INPUT_ACTION_QUICK_SAVE, "quick_save", PlatformKey.KEY_F5, "Quick save key.");
        public final KeyConfigEntry QuickLoad = new KeyConfigEntry(this, INPUT_ACTION_QUICK_LOAD, "quick_load", PlatformKey.KEY_F9, "Quick load key.");
        public final KeyConfigEntry History = new KeyConfigEntry(this, INPUT_ACTION_OPEN_HISTORY, "history", PlatformKey.KEY_H, "History book key.");
        public final KeyConfigEntry Stats = new KeyConfigEntry(this, INPUT_ACTION_OPEN_STATS, "stats", PlatformKey.KEY_C, "Stats tab key.");
        public final KeyConfigEntry Skills = new KeyConfigEntry(this, INPUT_ACTION_OPEN_SKILLS, "skills", PlatformKey.KEY_S, "Skills tab key.");
        public final KeyConfigEntry Inventory = new KeyConfigEntry(this, INPUT_ACTION_OPEN_INVENTORY, "inventory", PlatformKey.KEY_I, "Inventory tab key.");
        public final KeyConfigEntry Awards = new KeyConfigEntry(this, INPUT_ACTION_OPEN_AWARDS, "awards", PlatformKey.KEY_A, "Stats tab key.");
        public final KeyConfigEntry NewGame = new KeyConfigEntry(this, INPUT_ACTION_NEW_GAME, "new_game", PlatformKey.KEY_N, "New Game menu key.");
        public final KeyConfigEntry SaveGame = new KeyConfigEntry(this, INPUT_ACTION_SAVE_GAME, "save_game", PlatformKey.KEY_S, "Save Game menu key.");
        public final KeyConfigEntry LoadGame = new KeyConfigEntry(this, INPUT_ACTION_LOAD_GAME, "load_game", PlatformKey.KEY_L, "Load Game menu key.");
        public final KeyConfigEntry ExitGame = new KeyConfigEntry(this, INPUT_ACTION_EXIT_GAME, "exit_game", PlatformKey.KEY_Q, "Exit Game key.");
        public final KeyConfigEntry ReturnToGame = new KeyConfigEntry(this, INPUT_ACTION_BACK_TO_GAME, "return_to_game", PlatformKey.KEY_R, "Return to Game mode key.");
        public final KeyConfigEntry Controls = new KeyConfigEntry(this, INPUT_ACTION_OPEN_CONTROLS, "controls", PlatformKey.KEY_C, "Controls change menu key.");
        public final KeyConfigEntry Options = new KeyConfigEntry(this, INPUT_ACTION_OPEN_OPTIONS, "options", PlatformKey.KEY_O, "Options menu key.");
        public final KeyConfigEntry Credits = new KeyConfigEntry(this, INPUT_ACTION_SHOW_CREDITS, "credits", PlatformKey.KEY_C, "Credits menu key.");
        public final KeyConfigEntry Clear = new KeyConfigEntry(this, INPUT_ACTION_PARTY_CREATION_CLEAR, "clear", PlatformKey.KEY_C, "Clear button in New Party Creation menu.");
        public final KeyConfigEntry Return = new KeyConfigEntry(this, INPUT_ACTION_PARTY_CREATION_DONE, "return", PlatformKey.KEY_RETURN, "Ok button in New Party Creation menu.");
        public final KeyConfigEntry Minus = new KeyConfigEntry(this, INPUT_ACTION_PARTY_CREATION_DEC, "minus", PlatformKey.KEY_SUBTRACT, "Minus button in New Party Creation menu.");
        public final KeyConfigEntry Plus = new KeyConfigEntry(this, INPUT_ACTION_PARTY_CREATION_INC, "plus", PlatformKey.KEY_ADD, "Plus button in New Party Creation menu.");
        public final KeyConfigEntry Yes = new KeyConfigEntry(this, INPUT_ACTION_TRANSITION_YES, "yes", PlatformKey.KEY_Y, "Yes answer key.");
        public final KeyConfigEntry No = new KeyConfigEntry(this, INPUT_ACTION_TRANSITION_NO, "no", PlatformKey.KEY_N, "No answer key.");
        public final KeyConfigEntry Rest8Hours = new KeyConfigEntry(this, INPUT_ACTION_REST_HEAL, "rest_8_hours", PlatformKey.KEY_R, "Rest for 8 hours key in Rest menu.");
        public final KeyConfigEntry WaitTillDawn = new KeyConfigEntry(this, INPUT_ACTION_REST_WAIT_TILL_DAWN, "wait_till_dawn", PlatformKey.KEY_D, "Wait till dawn key in Rest menu.");
        public final KeyConfigEntry WaitHour = new KeyConfigEntry(this, INPUT_ACTION_REST_WAIT_1_HOUR, "wait_hour", PlatformKey.KEY_H, "Wait one hour key in Rest menu.");
        public final KeyConfigEntry Wait5Minutes = new KeyConfigEntry(this, INPUT_ACTION_REST_WAIT_5_MINUTES, "wait_5_minutes", PlatformKey.KEY_M, "Wait 5 minutes key in Rest menu.");
        public final KeyConfigEntry Screenshot = new KeyConfigEntry(this, INPUT_ACTION_TAKE_SCREENSHOT, "screenshot", PlatformKey.KEY_F2, "Make screenshot key.");
        public final KeyConfigEntry Console = new KeyConfigEntry(this, INPUT_ACTION_OPEN_CONSOLE, "console", PlatformKey.KEY_TILDE, "Show/Hide overlays key.");
        public final KeyConfigEntry SelectChar1 = new KeyConfigEntry(this, INPUT_ACTION_SELECT_CHAR_1, "select_char_1", PlatformKey.KEY_DIGIT_1, "Select 1 character key.");
        public final KeyConfigEntry SelectChar2 = new KeyConfigEntry(this, INPUT_ACTION_SELECT_CHAR_2, "select_char_2", PlatformKey.KEY_DIGIT_2, "Select 2 character key.");
        public final KeyConfigEntry SelectChar3 = new KeyConfigEntry(this, INPUT_ACTION_SELECT_CHAR_3, "select_char_3", PlatformKey.KEY_DIGIT_3, "Select 3 character key.");
        public final KeyConfigEntry SelectChar4 = new KeyConfigEntry(this, INPUT_ACTION_SELECT_CHAR_4, "select_char_4", PlatformKey.KEY_DIGIT_4, "Select 4 character key.");
        public final KeyConfigEntry SelectNPC1 = new KeyConfigEntry(this, INPUT_ACTION_SELECT_NPC_1, "select_npc_1", PlatformKey.KEY_DIGIT_5, "Select 1 hireling key.");
        public final KeyConfigEntry SelectNPC2 = new KeyConfigEntry(this, INPUT_ACTION_SELECT_NPC_2, "select_npc_2", PlatformKey.KEY_DIGIT_6, "Select 2 hireling key.");
        public final KeyConfigEntry DialogUp = new KeyConfigEntry(this, INPUT_ACTION_DIALOG_UP, "dialog_up", PlatformKey.KEY_UP, "Dialog up key.");
        public final KeyConfigEntry DialogDown = new KeyConfigEntry(this, INPUT_ACTION_DIALOG_DOWN, "dialog_down", PlatformKey.KEY_DOWN, "Dialog down key.");
        public final KeyConfigEntry DialogLeft = new KeyConfigEntry(this, INPUT_ACTION_DIALOG_LEFT, "dialog_left", PlatformKey.KEY_LEFT, "Dialog left key.");
        public final KeyConfigEntry DialogRight = new KeyConfigEntry(this, INPUT_ACTION_DIALOG_RIGHT, "dialog_right", PlatformKey.KEY_RIGHT, "Dialog right key.");
        public final KeyConfigEntry DialogSelect = new KeyConfigEntry(this, INPUT_ACTION_DIALOG_PRESS, "dialog_select", PlatformKey.KEY_RETURN, "Dialog select key.");
        public final KeyConfigEntry Escape = new KeyConfigEntry(this, INPUT_ACTION_ESCAPE, "escape", PlatformKey.KEY_ESCAPE, "Escape key.");
        public final KeyConfigEntry ToggleMouseLook = new KeyConfigEntry(this, INPUT_ACTION_TOGGLE_MOUSE_LOOK, "toggle_mouse_look", PlatformKey.KEY_F10, "Toggle mouse look key.");
        public final KeyConfigEntry ToggleWindowMode = new KeyConfigEntry(this, INPUT_ACTION_TOGGLE_WINDOW_MODE, "toggle_window_mode", PlatformKey.KEY_F11, "Toggle window mode key.");

        public final KeyConfigEntry ArcomagePlayCard = new KeyConfigEntry(this, INPUT_ACTION_ARCOMAGE_PLAY_CARD, "arcomage_play", PlatformKey.KEY_SPACE, "Play currently selected card.");
        public final KeyConfigEntry ArcomageDiscard = new KeyConfigEntry(this, INPUT_ACTION_ARCOMAGE_DISCARD, "arcomage_discard", PlatformKey.KEY_CONTROL, "Discard currently selected card.");
        public final KeyConfigEntry ArcomageLeft = new KeyConfigEntry(this, INPUT_ACTION_ARCOMAGE_LEFT, "arcomage_left", PlatformKey.KEY_LEFT, "Select next card to left.");
        public final KeyConfigEntry ArcomageRight = new KeyConfigEntry(this, INPUT_ACTION_ARCOMAGE_RIGHT, "arcomage_right", PlatformKey.KEY_RIGHT, "Select next card to right.");
    }

    public final Keybindings keybindings = new Keybindings(this);

    public static final class Settings extends ConfigSection {
        public Settings(GameConfig config) {
            super(config, "settings");
        }

        public final ConfigEntry<Boolean> AlwaysRun = new ConfigEntry<>(this, "always_run", true, "Enable always run.");

        public final ConfigEntry<Boolean> FlipOnExit = new ConfigEntry<>(this, "flip_on_exit", false, "Flip 180 degrees when leaving a building.");

        public final ConfigEntry<Boolean> ShowHits = new ConfigEntry<>(this, "show_hits", true, "Show HP status in status bar.");

        // TODO(captainurist): move to [audio]?
        public final ConfigEntry<Integer> MusicLevel = new ConfigEntry<>(this, "music_level", 3, Settings::validateLevel, "Music volume level.");

        public final ConfigEntry<Integer> SoundLevel = new ConfigEntry<>(this, "sound_level", 4, Settings::validateLevel, "Sound volume level.");

        public final ConfigEntry<Integer> VoiceLevel = new ConfigEntry<>(this, "voice_level", 5, Settings::validateLevel, "Voice volume level.");

        public final ConfigEntry<Integer> ScreenshotNumber = new ConfigEntry<>(this, "screenshot_number", 0, "Last saved screenshot number.");

        public final ConfigEntry<Integer> TurnSpeed = new ConfigEntry<>(this, "turn_speed", 0, Settings::validateTurnSpeed,
            "Discrete turn speed, use 0 for smooth, 16 for 64 degrees turn, 32 for 128 degrees turn, etc. "
            + "Only smooth is usable on modern machines.");

        public final ConfigEntry<Integer> VerticalTurnSpeed = new ConfigEntry<>(this, "vertical_turn_speed", 25, Settings::validateVerticalTurnSpeed,
            "Discrete vertical turn speed.");

        // TODO(captainurist): move to [audio]?
        public final ConfigEntry<Boolean> WalkSound = new ConfigEntry<>(this, "walk_sound", true, "Enable footsteps sound when walking.");

        public final ConfigEntry<Boolean> ExtendedMonsterInfo = new ConfigEntry<>(this, "extended_monster_info", true,
            "Display second and special attack in the Monster Info popup.");

        public final ConfigEntry<Float> MouseLookSensitivity = new ConfigEntry<>(this, "mouse_look_sens", 2.5f,
            "Mouse sensitivity in mouse look mode.");

        public final ConfigEntry<Boolean> MouseLookEnabled = new ConfigEntry<>(this, "mouse_look_enabled", false,
            "Whether mouse look is enabled. Persisted between sessions.");

        public final ConfigEntry<Integer> MinimapZoomIndoor = new ConfigEntry<>(this, "minimap_zoom_indoor", 1024, Settings::validateMinimapZoomIndoor,
            "Minimap zoom in indoor maps, from 256 to 4096. Persisted between sessions.");

        public final ConfigEntry<Integer> MinimapZoomOutdoor = new ConfigEntry<>(this, "minimap_zoom_outdoor", 512, Settings::validateMinimapZoomOutdoor,
            "Minimap zoom in outdoor maps, from 512 to 2048. Persisted between sessions.");

        private static int validateLevel(int level) {
            return Math.clamp(level, 0, 9);
        }

        private static int validateVerticalTurnSpeed(int speed) {
            return Math.clamp(speed, 1, 128);
        }

        private static int validateTurnSpeed(int speed) {
            return Math.clamp(speed, 0, 1024);
        }

        private static int validateMinimapZoomIndoor(int zoom) {
            return Math.clamp(zoom, 256, 4096);
        }

        private static int validateMinimapZoomOutdoor(int zoom) {
            return Math.clamp(zoom, 512, 2048);
        }
    }

    public final Settings settings = new Settings(this);

    public static final class Window extends ConfigSection {
        public Window(GameConfig config) {
            super(config, "window");
        }

        public final ConfigEntry<String> Title = new ConfigEntry<>(this, "title", "Jenroth", Window::validateTitle,
            "Game window title.");

        public final ConfigEntry<Integer> Display = new ConfigEntry<>(this, "display", 0,
            "Display number as exposed by SDL. "
            + "Order is platform-specific, e.g. on windows 0 is main display.");

        public final ConfigEntry<PlatformWindowMode> Mode = new ConfigEntry<>(this, "mode", PlatformWindowMode.WINDOW_MODE_WINDOWED,
            "Window mode, one of 'windowed', 'borderless', 'fullscreen' or 'fullscreen_borderless'.");

        public final ConfigEntry<Integer> PositionX = new ConfigEntry<>(this, "position_x", -1, Window::validatePosition,
            "Game window x position in display coordinates. Use -1 for centered.");

        public final ConfigEntry<Integer> PositionY = new ConfigEntry<>(this, "position_y", -1, Window::validatePosition,
            "Game window y position in display coordinates. Use -1 for centered.");

        public final ConfigEntry<Integer> Width = new ConfigEntry<>(this, "width", 1280, Window::validateWidth,
            "Window width.");

        public final ConfigEntry<Integer> Height = new ConfigEntry<>(this, "height", 960, Window::validateHeight,
            "Window height.");

        public final ConfigEntry<Boolean> MouseGrab = new ConfigEntry<>(this, "mouse_grab", false,
            "Restrict mouse movement to game window when it's in focus.");

        public final ConfigEntry<Boolean> Resizable = new ConfigEntry<>(this, "resizable", true,
            "Make window resizable by user or not.");

        public final ConfigEntry<Boolean> ReloadTex = new ConfigEntry<>(this, "reload_tex", true,
            "Reload texture assets if window is reinitialised.");

        private static String validateTitle(String title) {
            if (title.isEmpty())
                title = "Jenroth";

            return title;
        }

        private static int validatePosition(int position) {
            if (position < -1)
                return -1;

            return position;
        }

        private static int validateWidth(int dimension) {
            if (dimension <= 0)
                return 1280;

            return dimension;
        }

        private static int validateHeight(int dimension) {
            if (dimension <= 0)
                return 960;

            return dimension;
        }
    }

    public final Window window = new Window(this);

    public static final class CheatCommands extends ConfigSection {
        private final List<ConfigEntry<String>> commandList = new ArrayList<>();

        public CheatCommands(GameConfig config) {
            super(config, "cheat_commands");

            // All 40 slots are empty by default. Built-in commands are defined in
            // resources/scripts/dev/cheat_commands_list.lua so they can be reordered
            // without touching config or renumbering entries.
            final int maxNumberOfCommands = 40;
            for (int i = 0; i < maxNumberOfCommands; ++i)
                addCommand(i, "");
        }

        private void addCommand(int commandIndex, String defaultValue) {
            String name = Format.format("command{:02}", commandIndex + 1);
            ConfigEntry<String> item = new ConfigEntry<>(this, name, defaultValue, Format.format("Cheat command #{}.", commandIndex + 1));
            commandList.add(item);
        }
    }

    public final CheatCommands commands = new CheatCommands(this);
}
