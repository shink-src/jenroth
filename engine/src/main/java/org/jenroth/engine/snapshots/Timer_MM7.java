package org.jenroth.engine.snapshots;

import org.jenroth.library.binary.BinaryReader;
import org.jenroth.library.binary.BinaryWritable;
import org.jenroth.library.binary.BinaryWriter;

public final class Timer_MM7 implements BinaryWritable {
    public static final int SIZE = 0x28;

    /** Not used by the engine, was set to true for event timer & to false for misc timer.
     * Misc timer is never serialized, so we set it to true unconditionally. */
    public int ready;
    /** Actually a bool. Whether the timer is paused. */
    public int paused;
    /** Actually a bool. Means the timer is in turn-based mode. */
    public int turnBased;
    /** OS tick count, converted to game ticks, at the time of the last frame. */
    public long lastFrameTime;
    /** OS tick count, converted to game ticks, when the timer was paused. Not used anywhere by the engine,
     * so we just set it to 0. */
    public long pauseTime;
    /** OS tick count, converted to ticks, when the turn-based mode was enabled for this timer. Not used anywhere
     * by the engine, so we just set it to 0. */
    public int turnBasedTime;
    public int field_18;
    /** Game ticks since the last frame. */
    public long timeElapsed;
    /** Time delta since the last frame in fixpoint realtime seconds. Not used in OE. */
    public int dtFixpoint;
    /** Total game ticks elapsed. */
    public long totalGameTimeElapsed;

    public static Timer_MM7 read(BinaryReader reader) {
        Timer_MM7 result = new Timer_MM7();
        result.ready = reader.i32();
        result.paused = reader.i32();
        result.turnBased = reader.i32();
        result.lastFrameTime = reader.u32();
        result.pauseTime = reader.u32();
        result.turnBasedTime = reader.i32();
        result.field_18 = reader.i32();
        result.timeElapsed = reader.u32();
        result.dtFixpoint = reader.i32();
        result.totalGameTimeElapsed = reader.u32();
        return result;
    }

    @Override
    public void write(BinaryWriter writer) {
        writer.i32(ready);
        writer.i32(paused);
        writer.i32(turnBased);
        writer.u32(lastFrameTime);
        writer.u32(pauseTime);
        writer.i32(turnBasedTime);
        writer.i32(field_18);
        writer.u32(timeElapsed);
        writer.i32(dtFixpoint);
        writer.u32(totalGameTimeElapsed);
    }
}
