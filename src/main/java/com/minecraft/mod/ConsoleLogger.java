package com.minecraft.mod;

/**
 * Default {@link Logger}: prefixes lines with the severity tag (so the mod
 * creator console can colour them) and the mod id, routing to System.out for
 * info/warn and System.err for errors.
 */
final class ConsoleLogger implements Logger {

    private final String modId;

    ConsoleLogger(String modId) {
        this.modId = modId;
    }

    @Override
    public void info(String msg) {
        System.out.println("[" + modId + "] " + msg);
    }

    @Override
    public void warn(String msg) {
        System.out.println("[WARN] [" + modId + "] " + msg);
    }

    @Override
    public void error(String msg, Throwable t) {
        System.err.println("[ERROR] [" + modId + "] " + msg);
        if (t != null) {
            t.printStackTrace();
        }
    }
}
