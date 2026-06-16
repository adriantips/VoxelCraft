package com.minecraft.mod;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.jar.JarFile;
import java.util.zip.ZipEntry;

/**
 * Scans the {@code mods/} directory, loads every {@code .jar} mod, and drives
 * the {@link ModEntry} lifecycle. Each jar is opened with its own
 * {@link URLClassLoader} (parent = the game loader, so the shared mod API
 * resolves to one class), its {@code META-INF/mod.json} parsed for the entry
 * class and optional dependencies, instantiated, dependency-sorted, then
 * {@code onLoad}-ed. Failures are isolated per mod: one bad jar is logged and
 * skipped, never crashing the game.
 */
public final class ModLoader {

    private static final List<LoadedMod> LOADED = new ArrayList<>();
    // The emulator points the game at a temp mods dir via -Dmc.mods.dir=...
    private static Path modsDir = Paths.get(System.getProperty("mc.mods.dir", "mods"));
    /** Set true by the emulator after recompiling; polled by the game loop. */
    public static final java.util.concurrent.atomic.AtomicBoolean HOT_RELOAD =
            new java.util.concurrent.atomic.AtomicBoolean(false);
    // A freshly built jar staged by the emulator, copied into the mods dir on the
    // game thread *after* unloading so Windows file locks on the old jar are gone.
    private static volatile Path pendingJarSource;
    private static volatile Path pendingJarDest;

    private ModLoader() {
    }

    /** Requests a hot reload on the next {@link #pollHotReload} (emulator only). */
    public static void requestHotReload() {
        HOT_RELOAD.set(true);
    }

    /**
     * Stages a rebuilt jar for the next hot reload. The copy from {@code source}
     * to {@code dest} happens on the game thread after the old mods are unloaded,
     * which releases the URLClassLoader's lock on {@code dest} (a real problem on
     * Windows). Pair with {@link #requestHotReload()}.
     */
    public static void stageReload(Path source, Path dest) {
        pendingJarSource = source;
        pendingJarDest = dest;
    }

    /**
     * If a hot reload was requested, unloads, applies any staged jar, then
     * re-scans the mods dir, printing the timing. Call once per tick from the
     * game loop when running embedded.
     */
    public static synchronized void pollHotReload() {
        if (!HOT_RELOAD.compareAndSet(true, false)) {
            return;
        }
        long start = System.nanoTime();
        List<LoadedMod> before = loaded();
        String label = before.isEmpty() ? "mods" : before.get(0).id;
        unloadAll(); // close loaders first so staged jars can overwrite the old ones
        Path source = pendingJarSource;
        Path dest = pendingJarDest;
        if (source != null && dest != null) {
            try {
                Files.createDirectories(dest.getParent());
                Files.copy(source, dest, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException e) {
                System.err.println("[ERROR] hot reload could not stage jar: " + e.getMessage());
            }
            pendingJarSource = null;
            pendingJarDest = null;
        }
        scan(modsDir);
        long ms = (System.nanoTime() - start) / 1_000_000;
        System.out.println("[Hot reload] " + label + " reloaded in " + ms + "ms");
    }

    public static List<LoadedMod> loaded() {
        return List.copyOf(LOADED);
    }

    public static Path modsDir() {
        return modsDir;
    }

    /**
     * Points the loader at a specific mods directory. The emulator calls this
     * before booting the game so {@link #scan()} and {@link #pollHotReload()}
     * read the creator's temp mods dir instead of the default {@code mods/}.
     */
    public static synchronized void setModsDir(Path dir) {
        modsDir = dir;
    }

    /** Scans the default {@code mods/} directory beside the working dir. */
    public static synchronized void scan() {
        scan(modsDir);
    }

    /**
     * Scans {@code dir} for jar mods and loads them. Existing mods are unloaded
     * first so this can also serve as a full reload.
     */
    public static synchronized void scan(Path dir) {
        modsDir = dir;
        unloadAll();
        try {
            if (!Files.exists(dir)) {
                Files.createDirectories(dir);
            }
        } catch (IOException e) {
            System.err.println("[MOD] could not create mods dir " + dir + ": " + e);
            return;
        }

        List<Path> jars = new ArrayList<>();
        try (var stream = Files.list(dir)) {
            stream.filter(p -> p.toString().toLowerCase().endsWith(".jar")).forEach(jars::add);
        } catch (IOException e) {
            System.err.println("[MOD] could not list mods dir: " + e);
            return;
        }

        // Pass 1: open each jar and instantiate its entry (no side effects yet).
        Map<String, Candidate> candidates = new LinkedHashMap<>();
        for (Path jar : jars) {
            Candidate c = instantiate(jar);
            if (c == null) {
                continue;
            }
            if (candidates.containsKey(c.entry.getId())) {
                System.err.println("[MOD] duplicate mod id '" + c.entry.getId()
                        + "' from " + jar.getFileName() + " — skipping");
                c.closeLoader();
                continue;
            }
            candidates.put(c.entry.getId(), c);
        }

        // Pass 2: dependency order, then onLoad each.
        ModRegistries.captureBaseline();
        for (Candidate c : dependencySort(candidates)) {
            loadCandidate(c);
        }
        System.out.println("[MOD] loaded " + LOADED.size() + " mod(s)");
    }

    /**
     * Loads a single mod straight from a compiled classes directory (used by the
     * mod creator emulator, which writes {@code .class} files to a temp dir).
     */
    public static synchronized LoadedMod loadFromDirectory(Path classesDir, String entryClass) {
        try {
            URL[] urls = {classesDir.toUri().toURL()};
            URLClassLoader loader = new URLClassLoader(urls,
                    Thread.currentThread().getContextClassLoader());
            List<String> deps = readDependencies(classesDir.resolve("META-INF/mod.json"));
            Candidate c = build(loader, entryClass, deps, classesDir.toString());
            ModRegistries.captureBaseline();
            loadCandidate(c);
            return c.toLoaded();
        } catch (Throwable t) {
            System.err.println("[MOD] failed to load from " + classesDir + ": " + t);
            return null;
        }
    }

    /** Unloads every mod, tearing down handlers and reverting registrations. */
    public static synchronized void unloadAll() {
        for (int i = LOADED.size() - 1; i >= 0; i--) {
            LoadedMod m = LOADED.get(i);
            try {
                m.entry.onUnload();
            } catch (Throwable t) {
                System.err.println("[MOD] " + m.id + " onUnload failed: " + t);
            }
            ModEvents.unsubscribeAll(m.entry);
            m.closeLoader();
        }
        LOADED.clear();
        ModRegistries.reset();
    }

    // ---- internals -----------------------------------------------------------

    private static final class Candidate {
        final ModEntry entry;
        final URLClassLoader loader;
        final List<String> dependencies;
        final String source;
        ModContext context;

        Candidate(ModEntry entry, URLClassLoader loader, List<String> deps, String source) {
            this.entry = entry;
            this.loader = loader;
            this.dependencies = deps;
            this.source = source;
        }

        void closeLoader() {
            try {
                loader.close();
            } catch (Exception ignored) {
                // best effort
            }
        }

        LoadedMod toLoaded() {
            return new LoadedMod(entry, loader, context, dependencies, source);
        }
    }

    private static Candidate instantiate(Path jar) {
        try {
            URL[] urls = {jar.toUri().toURL()};
            URLClassLoader loader = new URLClassLoader(urls,
                    Thread.currentThread().getContextClassLoader());
            String json = readEntry(jar, "META-INF/mod.json");
            if (json == null) {
                System.err.println("[MOD] " + jar.getFileName() + " has no META-INF/mod.json — skipping");
                loader.close();
                return null;
            }
            String entryClass = stringField(json, "entryClass");
            if (entryClass == null) {
                System.err.println("[MOD] " + jar.getFileName() + " mod.json missing entryClass — skipping");
                loader.close();
                return null;
            }
            List<String> deps = stringArray(json, "dependencies");
            return build(loader, entryClass, deps, jar.getFileName().toString());
        } catch (Throwable t) {
            System.err.println("[MOD] failed to open " + jar.getFileName() + ": " + t);
            return null;
        }
    }

    private static Candidate build(URLClassLoader loader, String entryClass,
                                   List<String> deps, String source) throws Exception {
        Class<?> cls = loader.loadClass(entryClass);
        ModEntry entry = (ModEntry) cls.getDeclaredConstructor().newInstance();
        return new Candidate(entry, loader, deps, source);
    }

    private static void loadCandidate(Candidate c) {
        try {
            c.context = new ModContextImpl(c.entry.getId(), c.entry);
            c.entry.onLoad(c.context);
            LOADED.add(c.toLoaded());
            System.out.println("[" + c.entry.getId() + "] loaded " + c.entry.getName()
                    + " v" + c.entry.getVersion() + " (" + c.source + ")");
        } catch (Throwable t) {
            System.err.println("[ERROR] [" + safeId(c) + "] onLoad failed: " + t);
            t.printStackTrace();
            ModEvents.unsubscribeAll(c.entry);
            c.closeLoader();
        }
    }

    private static String safeId(Candidate c) {
        try {
            return c.entry.getId();
        } catch (Throwable t) {
            return "?";
        }
    }

    /** Orders mods so declared dependencies load first (stable, cycle-tolerant). */
    private static List<Candidate> dependencySort(Map<String, Candidate> candidates) {
        List<Candidate> ordered = new ArrayList<>();
        java.util.Set<String> done = new java.util.HashSet<>();
        java.util.Set<String> visiting = new java.util.HashSet<>();
        for (String id : candidates.keySet()) {
            visit(id, candidates, done, visiting, ordered);
        }
        return ordered;
    }

    private static void visit(String id, Map<String, Candidate> candidates,
                              java.util.Set<String> done, java.util.Set<String> visiting,
                              List<Candidate> ordered) {
        if (done.contains(id) || !candidates.containsKey(id)) {
            return;
        }
        if (!visiting.add(id)) {
            System.err.println("[MOD] dependency cycle involving '" + id + "' — loading anyway");
            return;
        }
        for (String dep : candidates.get(id).dependencies) {
            if (!candidates.containsKey(dep)) {
                System.err.println("[MOD] '" + id + "' depends on missing mod '" + dep + "'");
            } else {
                visit(dep, candidates, done, visiting, ordered);
            }
        }
        visiting.remove(id);
        if (done.add(id)) {
            ordered.add(candidates.get(id));
        }
    }

    private static List<String> readDependencies(Path modJson) {
        try {
            if (Files.exists(modJson)) {
                return stringArray(Files.readString(modJson), "dependencies");
            }
        } catch (IOException ignored) {
            // none
        }
        return new ArrayList<>();
    }

    private static String readEntry(Path jar, String name) throws IOException {
        try (JarFile jf = new JarFile(jar.toFile())) {
            ZipEntry e = jf.getEntry(name);
            if (e == null) {
                return null;
            }
            try (InputStream in = jf.getInputStream(e)) {
                return new String(in.readAllBytes(), StandardCharsets.UTF_8);
            }
        }
    }

    // ---- minimal JSON field extraction (controlled mod.json format) ----------

    /** Reads a top-level string field {@code "key": "value"}; null if absent. */
    static String stringField(String json, String key) {
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("\"" + java.util.regex.Pattern.quote(key) + "\"\\s*:\\s*\"([^\"]*)\"")
                .matcher(json);
        return m.find() ? m.group(1) : null;
    }

    /** Reads a top-level string array {@code "key": ["a","b"]}; empty if absent. */
    static List<String> stringArray(String json, String key) {
        List<String> out = new ArrayList<>();
        java.util.regex.Matcher arr = java.util.regex.Pattern
                .compile("\"" + java.util.regex.Pattern.quote(key) + "\"\\s*:\\s*\\[([^\\]]*)\\]")
                .matcher(json);
        if (arr.find()) {
            java.util.regex.Matcher s = java.util.regex.Pattern.compile("\"([^\"]*)\"").matcher(arr.group(1));
            while (s.find()) {
                out.add(s.group(1));
            }
        }
        return out;
    }
}
