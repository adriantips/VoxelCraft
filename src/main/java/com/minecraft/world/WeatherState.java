package com.minecraft.world;

/**
 * The three weather modes a world cycles through. CLEAR is dry; RAIN draws the
 * streak overlay and dims the sky; THUNDER additionally spawns lightning. The
 * ordinal is the on-the-wire and on-disk encoding, so order is stable.
 */
public enum WeatherState {
    CLEAR,
    RAIN,
    THUNDER;

    private static final WeatherState[] VALUES = values();

    public static WeatherState byId(int id) {
        return id >= 0 && id < VALUES.length ? VALUES[id] : CLEAR;
    }

    /** True when this state should be raining (rain or thunder). */
    public boolean raining() {
        return this != CLEAR;
    }

    /** True when this state spawns lightning. */
    public boolean thundering() {
        return this == THUNDER;
    }
}
