package com.minecraft.audio;

import org.lwjgl.openal.AL;
import org.lwjgl.openal.ALC;
import org.lwjgl.openal.ALCCapabilities;

import java.nio.IntBuffer;
import java.util.HashMap;
import java.util.Map;

import static org.lwjgl.openal.AL10.AL_BUFFER;
import static org.lwjgl.openal.AL10.AL_FALSE;
import static org.lwjgl.openal.AL10.AL_FORMAT_MONO16;
import static org.lwjgl.openal.AL10.AL_GAIN;
import static org.lwjgl.openal.AL10.AL_LOOPING;
import static org.lwjgl.openal.AL10.AL_ORIENTATION;
import static org.lwjgl.openal.AL10.AL_PITCH;
import static org.lwjgl.openal.AL10.AL_POSITION;
import static org.lwjgl.openal.AL10.AL_SOURCE_RELATIVE;
import static org.lwjgl.openal.AL10.AL_TRUE;
import static org.lwjgl.openal.AL10.alBufferData;
import static org.lwjgl.openal.AL10.alDeleteBuffers;
import static org.lwjgl.openal.AL10.alDeleteSources;
import static org.lwjgl.openal.AL10.alGenBuffers;
import static org.lwjgl.openal.AL10.alGenSources;
import static org.lwjgl.openal.AL10.alListener3f;
import static org.lwjgl.openal.AL10.alListenerfv;
import static org.lwjgl.openal.AL10.alSource3f;
import static org.lwjgl.openal.AL10.alSourcePlay;
import static org.lwjgl.openal.AL10.alSourceStop;
import static org.lwjgl.openal.AL10.alSourcef;
import static org.lwjgl.openal.AL10.alSourcei;
import static org.lwjgl.openal.ALC10.ALC_DEFAULT_DEVICE_SPECIFIER;
import static org.lwjgl.openal.ALC10.alcCloseDevice;
import static org.lwjgl.openal.ALC10.alcCreateContext;
import static org.lwjgl.openal.ALC10.alcDestroyContext;
import static org.lwjgl.openal.ALC10.alcGetString;
import static org.lwjgl.openal.ALC10.alcMakeContextCurrent;
import static org.lwjgl.openal.ALC10.alcOpenDevice;

/**
 * OpenAL playback: a fixed pool of round-robin sources, named PCM buffers, and
 * a listener tied to the camera for 3D positional audio. Designed to fail soft
 * — if no audio device is available (headless CI, no driver) the engine flips
 * to a no-op so the game and its tests run unaffected.
 */
public class SoundEngine {

    private static final int SOURCE_COUNT = 24;

    private boolean enabled;
    private long device;
    private long context;
    private int[] sources;
    private int nextSource;
    private float masterVolume = 1f;

    /** Dedicated non-positional looping source for the ambient bed (rain). */
    private int ambientSource;
    private String ambientName;

    private final Map<String, Integer> buffers = new HashMap<>();

    /** Opens the default device; quietly disables itself on any failure. */
    public void init() {
        try {
            device = alcOpenDevice((java.nio.ByteBuffer) null);
            if (device == 0L) {
                System.out.println("Audio: no device available, sound disabled.");
                return;
            }
            ALCCapabilities alcCaps = ALC.createCapabilities(device);
            context = alcCreateContext(device, (IntBuffer) null);
            if (context == 0L || !alcMakeContextCurrent(context)) {
                System.out.println("Audio: failed to create context, sound disabled.");
                cleanupHandles();
                return;
            }
            AL.createCapabilities(alcCaps);

            sources = new int[SOURCE_COUNT];
            for (int i = 0; i < SOURCE_COUNT; i++) {
                sources[i] = alGenSources();
            }
            String name = alcGetString(0L, ALC_DEFAULT_DEVICE_SPECIFIER);
            enabled = true;
            System.out.println("Audio: OpenAL ready on " + name + ".");
        } catch (Throwable t) {
            System.out.println("Audio: init failed (" + t.getMessage() + "), sound disabled.");
            enabled = false;
        }
    }

    public boolean isEnabled() {
        return enabled;
    }

    /** Registers a PCM clip under a name. No-op when disabled. */
    public void register(String name, short[] pcm) {
        if (!enabled) {
            return;
        }
        int buffer = alGenBuffers();
        alBufferData(buffer, AL_FORMAT_MONO16, pcm, Synth.SAMPLE_RATE);
        buffers.put(name, buffer);
    }

    /** Master gain 0..1, applied to the listener (cuts everything). */
    public void setMasterVolume(float volume) {
        masterVolume = Math.max(0f, Math.min(1f, volume));
        if (enabled) {
            alListenerf_safe(masterVolume);
        }
    }

    private void alListenerf_safe(float v) {
        org.lwjgl.openal.AL10.alListenerf(AL_GAIN, v);
    }

    /**
     * Positions the listener from the camera each frame. Yaw/pitch follow the
     * project's camera convention (yaw 0 = -Z, +pitch looks down).
     */
    public void setListener(double x, double y, double z, float yaw, float pitch) {
        if (!enabled) {
            return;
        }
        alListener3f(AL_POSITION, (float) x, (float) y, (float) z);
        double cosPitch = Math.cos(pitch);
        float fx = (float) (Math.sin(yaw) * cosPitch);
        float fy = (float) -Math.sin(pitch);
        float fz = (float) (-Math.cos(yaw) * cosPitch);
        alListenerfv(AL_ORIENTATION, new float[]{fx, fy, fz, 0, 1, 0});
    }

    /** Plays a clip at a world position with attenuation. */
    public void play(String name, double x, double y, double z, float volume, float pitch) {
        Integer buffer = buffers.get(name);
        if (!enabled || buffer == null) {
            return;
        }
        int src = nextRoundRobin();
        alSourcei(src, AL_SOURCE_RELATIVE, AL_FALSE);
        alSource3f(src, AL_POSITION, (float) x, (float) y, (float) z);
        startSource(src, buffer, volume, pitch);
    }

    /** Plays a clip centered on the listener (UI clicks, no panning). */
    public void play2D(String name, float volume, float pitch) {
        Integer buffer = buffers.get(name);
        if (!enabled || buffer == null) {
            return;
        }
        int src = nextRoundRobin();
        alSourcei(src, AL_SOURCE_RELATIVE, AL_TRUE);
        alSource3f(src, AL_POSITION, 0, 0, 0);
        startSource(src, buffer, volume, pitch);
    }

    private void startSource(int src, int buffer, float volume, float pitch) {
        alSourcei(src, AL_BUFFER, buffer);
        alSourcef(src, AL_GAIN, Math.max(0f, volume));
        alSourcef(src, AL_PITCH, Math.max(0.1f, pitch));
        alSourcePlay(src);
    }

    private int nextRoundRobin() {
        int src = sources[nextSource];
        nextSource = (nextSource + 1) % sources.length;
        return src;
    }

    /**
     * Drives the ambient loop (e.g. rain): plays {@code name} on the dedicated
     * looping source at {@code gain}, switching clips as needed, and stops the
     * source when the gain falls below an audible threshold. No-op when audio is
     * disabled or the named clip is unregistered.
     */
    public void setAmbientLoop(String name, float gain) {
        if (!enabled) {
            return;
        }
        if (ambientSource == 0) {
            ambientSource = alGenSources();
            alSourcei(ambientSource, AL_SOURCE_RELATIVE, AL_TRUE);
            alSource3f(ambientSource, AL_POSITION, 0, 0, 0);
            alSourcei(ambientSource, AL_LOOPING, AL_TRUE);
        }
        Integer buffer = name == null ? null : buffers.get(name);
        if (gain < 0.01f || buffer == null) {
            if (ambientName != null) {
                alSourceStop(ambientSource);
                ambientName = null;
            }
            return;
        }
        if (!name.equals(ambientName)) {
            alSourceStop(ambientSource);
            alSourcei(ambientSource, AL_BUFFER, buffer);
            alSourcePlay(ambientSource);
            ambientName = name;
        }
        alSourcef(ambientSource, AL_GAIN, gain);
    }

    public void dispose() {
        if (enabled) {
            if (ambientSource != 0) {
                alSourceStop(ambientSource);
                alDeleteSources(ambientSource);
                ambientSource = 0;
                ambientName = null;
            }
            if (sources != null) {
                alDeleteSources(sources);
            }
            for (int buffer : buffers.values()) {
                alDeleteBuffers(buffer);
            }
            buffers.clear();
        }
        cleanupHandles();
        enabled = false;
    }

    private void cleanupHandles() {
        alcMakeContextCurrent(0L);
        if (context != 0L) {
            alcDestroyContext(context);
            context = 0L;
        }
        if (device != 0L) {
            alcCloseDevice(device);
            device = 0L;
        }
    }
}
