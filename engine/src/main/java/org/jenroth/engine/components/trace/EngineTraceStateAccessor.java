package org.jenroth.engine.components.trace;

import static org.jenroth.engine.Party.pParty;
import static org.jenroth.engine.tables.MapTable.pMapTable;
import static org.jenroth.media.audio.AudioPlayer.pAudioPlayer;

import java.nio.charset.StandardCharsets;
import org.jenroth.application.GameConfig;
import org.jenroth.core.trace.EventTraceCharacterState;
import org.jenroth.core.trace.EventTraceGameState;
import org.jenroth.engine.Engine;
import org.jenroth.engine.objects.InventoryEntry;
import org.jenroth.engine.objects.Item;
import org.jenroth.engine.objects.ItemId;
import org.jenroth.engine.objects.OeCharacter;
import org.jenroth.library.config.AnyConfigEntry;
import org.jenroth.library.config.ConfigPatch;
import org.jenroth.library.config.ConfigSection;
import org.jenroth.library.geometry.Sizei;
import org.jenroth.library.geometry.Vec2i;
import org.jenroth.utility.string.Ascii;
import org.jenroth.utility.string.Encoding;
import org.jenroth.utility.string.TextEncoding;

/**
 * Access to the parts of the engine state that traces care about.
 */
public final class EngineTraceStateAccessor {
    private EngineTraceStateAccessor() {}

    /**
     * Switches the config into trace recording mode.
     *
     * @param config                        Config to change.
     * @return                              Patch with the settings that the trace depends on, to be stored in the
     *                                      trace header.
     */
    public static ConfigPatch prepareForRecording(GameConfig config) {
        ConfigPatch patch = ConfigPatch.fromConfig(config,
                (section, entry) -> !shouldSkip(config, section, entry) && shouldTake(config, entry));

        config.graphics.FPSLimit.setValue(1000 / config.debug.TraceFrameTimeMs.value());
        config.debug.NoVideo.setValue(config.debug.TraceNoVideo.value());
        config.debug.NoPartyActorCollisions.setValue(config.debug.TraceNoPartyActorCollisions.value());
        return patch;
    }

    /**
     * Switches the config into trace playback mode.
     *
     * @param config                        Config to change.
     * @param patch                         Patch from the trace header.
     */
    public static void prepareForPlayback(GameConfig config, ConfigPatch patch) {
        for (ConfigSection section : config.sections())
            for (AnyConfigEntry entry : section.entries())
                if (!shouldSkip(config, section, entry))
                    entry.reset();

        // TODO(captainurist): Right now setting keybindings here doesn't work
        patch.apply(config);

        // We don't set voice & music levels to 0.0 b/c in this case our code doesn't even call into OpenAL, and this is
        // NOT what we want when playing traces, especially when running tests - we want the test code path to be the
        // same as in-game one.
        config.settings.MusicLevel.setValue(1);
        config.settings.VoiceLevel.setValue(1);
        config.settings.SoundLevel.setValue(1);
        config.window.MouseGrab.setValue(false);
        config.graphics.FPSLimit.setValue(0); // Unlimited.
        config.graphics.AlwaysCustomCursor.setValue(true); // We want to see the mouse pointer.
        config.debug.NoVideo.setValue(config.debug.TraceNoVideo.value());
        config.debug.NoPartyActorCollisions.setValue(config.debug.TraceNoPartyActorCollisions.value());
        pAudioPlayer.UpdateVolumeFromConfig();
    }

    public static EventTraceGameState makeGameState() {
        EventTraceGameState result = new EventTraceGameState();
        result.locationName = Ascii.toLower(pMapTable.pInfos.get(Engine.engine._currentLoadedMapId).fileName);
        result.partyPosition = pParty.pos.toInt();
        for (OeCharacter character : pParty.pCharacters) {
            EventTraceCharacterState traceCharacter = new EventTraceCharacterState();
            result.characters.add(traceCharacter);
            traceCharacter.hp = character.health;
            traceCharacter.mp = character.mana;
            traceCharacter.might = character.GetActualMight();
            traceCharacter.intelligence = character.GetActualIntelligence();
            traceCharacter.personality = character.GetActualPersonality();
            traceCharacter.endurance = character.GetActualEndurance();
            traceCharacter.accuracy = character.GetActualAccuracy();
            traceCharacter.speed = character.GetActualSpeed();
            traceCharacter.luck = character.GetActualLuck();

            for (InventoryEntry entry : character.inventory.equipment())
                traceCharacter.equipment.add(toDebugString(entry.get()));
            Sizei gridSize = character.inventory.gridSize();
            for (int y = 0; y < gridSize.h(); y++) {
                for (int x = 0; x < gridSize.w(); x++) {
                    InventoryEntry entry = character.inventory.entry(new Vec2i(x, y));
                    if (entry.isValid() && entry.geometry().topLeft().equals(new Vec2i(x, y)))
                        traceCharacter.backpack.add(toDebugString(entry.get()));
                }
            }
        }
        return result;
    }

    static String toDebugString(Item item) {
        String result;
        if (item.isWand()) {
            result = String.format("%s [%d/%d]", item.GetIdentifiedName(), item.numCharges, item.maxCharges);
        } else if (item.isPotion() && item.itemId != ItemId.ITEM_POTION_BOTTLE) {
            String name = item.GetIdentifiedName();
            if (name.endsWith("Potion")) {
                result = String.format("%s [%d]", name, item.potionPower);
            } else {
                result = String.format("%s Potion [%d]", name, item.potionPower);
            }
        } else if (item.isSpellScroll()) {
            result = "Scroll of " + item.GetIdentifiedName();
        } else if (item.standardEnchantment != null) {
            result = String.format("%s [+%d]", item.GetIdentifiedName(), item.standardEnchantmentStrength);
        } else if (item.itemId == ItemId.ITEM_QUEST_LICH_JAR_FULL) {
            result = String.format("%s [%d]", item.GetIdentifiedName(), item.lichJarCharacterIndex);
        } else {
            result = item.GetIdentifiedName();
        }

        if (!item.IsIdentified())
            result += " [UNID]";
        if (item.IsBroken())
            result += " [BROKEN]";

        // TODO(captainurist): drop this call once we have everything in UTF-8.
        return new String(Encoding.utf8ToEncoded(result, TextEncoding.ENCODING_ASCII), StandardCharsets.US_ASCII);
    }

    private static boolean shouldSkip(GameConfig config, ConfigSection section, AnyConfigEntry entry) {
        return (section == config.window && entry != config.window.Width && entry != config.window.Height)
                || section == config.graphics
                || entry == config.settings.MusicLevel
                || entry == config.settings.VoiceLevel
                || entry == config.settings.SoundLevel
                || entry == config.debug.LogLevel
                || entry == config.debug.NoVideo
                || entry == config.debug.NoPartyActorCollisions
                || entry == config.gameplay.QuickSavesCount;
    }

    private static boolean shouldTake(GameConfig config, AnyConfigEntry entry) {
        return !entry.string().equals(entry.defaultString())
                || entry == config.debug.TraceFrameTimeMs
                || entry == config.debug.TraceRandomEngine
                || entry == config.debug.TraceNoVideo
                || entry == config.debug.TraceNoPartyActorCollisions;
    }
}
