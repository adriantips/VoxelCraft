package com.minecraft.creator.project;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * An open mod project rooted at a folder with the standard layout:
 * <pre>
 *   &lt;root&gt;/src/main/java/...      (sources)
 *   &lt;root&gt;/resources/META-INF/mod.json
 *   &lt;root&gt;/build/                  (compiler output + packaged jar)
 * </pre>
 */
public final class ModProject {

    public final Path root;
    public String modId;
    public String name;
    public String version;
    public String author;
    public String description;
    public String entryClass;

    public ModProject(Path root) {
        this.root = root;
    }

    public Path srcMainJava() {
        return root.resolve("src/main/java");
    }

    public Path resources() {
        return root.resolve("resources");
    }

    public Path modJson() {
        return resources().resolve("META-INF/mod.json");
    }

    public Path buildDir() {
        return root.resolve("build");
    }

    public Path buildClasses() {
        return buildDir().resolve("classes");
    }

    public Path jarOutput() {
        return buildDir().resolve(modId + "-" + version + ".jar");
    }

    /** All {@code .java} files under the source root, sorted. */
    public List<Path> sourceFiles() {
        List<Path> out = new ArrayList<>();
        Path src = srcMainJava();
        if (!Files.exists(src)) {
            return out;
        }
        try (var stream = Files.walk(src)) {
            stream.filter(p -> p.toString().endsWith(".java")).sorted().forEach(out::add);
        } catch (IOException e) {
            System.err.println("Could not list sources: " + e.getMessage());
        }
        return out;
    }

    /** Opens an existing project, reading identity from its mod.json. */
    public static ModProject open(Path root) {
        ModProject p = new ModProject(root);
        try {
            Path mj = p.modJson();
            if (Files.exists(mj)) {
                String json = Files.readString(mj);
                p.entryClass = field(json, "entryClass");
                p.modId = field(json, "id");
                p.name = field(json, "name");
                p.version = field(json, "version");
                p.author = field(json, "author");
                p.description = field(json, "description");
            }
        } catch (IOException e) {
            System.err.println("Could not read mod.json: " + e.getMessage());
        }
        if (p.modId == null) {
            p.modId = root.getFileName().toString();
        }
        if (p.version == null) {
            p.version = "1.0.0";
        }
        if (p.name == null) {
            p.name = p.modId;
        }
        return p;
    }

    private static String field(String json, String key) {
        Matcher m = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*\"([^\"]*)\"").matcher(json);
        return m.find() ? m.group(1) : null;
    }
}
