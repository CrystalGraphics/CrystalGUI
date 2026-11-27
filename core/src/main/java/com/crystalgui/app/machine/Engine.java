package com.crystalgui.app.machine;

/** A machine's engine: it heats while it drives, stalls when too hot, and cools either way. Its machine owns it. */
public final class Engine {

    private static final float HEAT_PER_TICK = 0.02f;
    private static final float COOL_PER_TICK = 0.01f;
    private static final float RESTART_TEMPERATURE = 0.6f;

    /** 0..1, what the player set. */
    public float load = 0.4f;
    /** 0..1; at 1 it stalls. */
    public float temperature;
    public boolean stalled;

    /** How much work it gives, 0 when stalled. */
    public float output() {
        return stalled ? 0f : 0.5f + 0.5f * load;
    }

    /** Starts a stalled engine again, somewhat cooled; false when it was not stalled. */
    public boolean restart() {
        if (!stalled) return false;
        stalled = false;
        temperature = Math.min(temperature, RESTART_TEMPERATURE);
        return true;
    }

    void tick(boolean driving) {
        if (driving && !stalled) {
            temperature = Math.min(1f, temperature + HEAT_PER_TICK * (0.2f + load));
            if (temperature >= 1f) stalled = true;
        } else if (temperature > 0f) {
            temperature = Math.max(0f, temperature - COOL_PER_TICK);
        }
    }
}
