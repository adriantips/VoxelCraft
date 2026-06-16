package com.minecraft.mod;

/**
 * Per-mod logger. Implementations prefix every line with {@code [MOD_ID]} and
 * route to System.out, plus the mod creator console panel when running in the
 * emulator.
 */
public interface Logger {

    void info(String msg);

    void warn(String msg);

    void error(String msg, Throwable t);

    /** Convenience overload for errors without a throwable. */
    default void error(String msg) {
        error(msg, null);
    }
}
