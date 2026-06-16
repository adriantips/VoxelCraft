package com.minecraft.creator.build;

import com.minecraft.creator.project.ModProject;
import com.minecraft.creator.settings.Settings;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.jar.Attributes;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import java.util.jar.Manifest;

/**
 * Packages a compiled mod into a runnable jar (classes + resources + a manifest
 * carrying the mod metadata) and copies it to the game's {@code mods/} directory.
 */
public final class JarPackager {

    /** Where the jar landed and how big it is. */
    public record Result(Path jar, Path copiedTo, long sizeBytes) {
    }

    private JarPackager() {
    }

    public static Result packageJar(ModProject project, Settings settings) throws IOException {
        Files.createDirectories(project.buildDir());
        Path jarPath = project.jarOutput();

        Manifest manifest = new Manifest();
        Attributes main = manifest.getMainAttributes();
        main.put(Attributes.Name.MANIFEST_VERSION, "1.0");
        main.putValue("Mod-Id", nullToEmpty(project.modId));
        main.putValue("Mod-Name", nullToEmpty(project.name));
        main.putValue("Mod-Version", nullToEmpty(project.version));
        main.putValue("Entry-Class", nullToEmpty(project.entryClass));

        try (OutputStream out = Files.newOutputStream(jarPath);
             JarOutputStream jar = new JarOutputStream(out, manifest)) {
            // Compiled classes.
            addTree(jar, project.buildClasses(), "");
            // Resources (mod.json and any data files), keeping their relative path.
            if (Files.exists(project.resources())) {
                addTree(jar, project.resources(), "");
            }
        }

        Path copiedTo = null;
        if (settings != null && settings.modsOutputPath != null && !settings.modsOutputPath.isBlank()) {
            Path dest = Path.of(settings.modsOutputPath);
            Files.createDirectories(dest);
            copiedTo = dest.resolve(jarPath.getFileName());
            Files.copy(jarPath, copiedTo, StandardCopyOption.REPLACE_EXISTING);
        }
        return new Result(jarPath, copiedTo, Files.size(jarPath));
    }

    /** Adds every regular file under {@code root} to the jar at {@code prefix}. */
    private static void addTree(JarOutputStream jar, Path root, String prefix) throws IOException {
        if (!Files.exists(root)) {
            return;
        }
        try (var stream = Files.walk(root)) {
            for (Path p : (Iterable<Path>) stream.filter(Files::isRegularFile)::iterator) {
                String name = prefix + root.relativize(p).toString().replace('\\', '/');
                jar.putNextEntry(new JarEntry(name));
                jar.write(Files.readAllBytes(p));
                jar.closeEntry();
            }
        }
    }

    private static String nullToEmpty(String s) {
        return s == null ? "" : s;
    }
}
