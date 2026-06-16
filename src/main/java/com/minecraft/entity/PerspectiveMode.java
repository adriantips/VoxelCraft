package com.minecraft.entity;

/**
 * Camera viewpoint cycled with F5: first person, third person looking at the
 * player's back, then third person looking the player in the face. Persisted in
 * {@code options.txt} by {@link #ordinal()}.
 */
public enum PerspectiveMode {
    FIRST_PERSON,
    THIRD_PERSON_BACK,
    THIRD_PERSON_FRONT;

    private static final PerspectiveMode[] VALUES = values();

    /** Next mode in the F5 cycle (wraps back to first person). */
    public PerspectiveMode next() {
        return VALUES[(ordinal() + 1) % VALUES.length];
    }

    public boolean isFirstPerson() {
        return this == FIRST_PERSON;
    }

    /** Maps a persisted ordinal back to a mode, defaulting to first person. */
    public static PerspectiveMode byId(int id) {
        return id >= 0 && id < VALUES.length ? VALUES[id] : FIRST_PERSON;
    }
}
