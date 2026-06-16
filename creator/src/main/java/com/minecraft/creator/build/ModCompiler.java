package com.minecraft.creator.build;

import com.minecraft.creator.project.ModProject;
import com.minecraft.creator.settings.Settings;

import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.StandardJavaFileManager;
import javax.tools.ToolProvider;
import java.io.File;
import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * In-memory mod compilation via {@link javax.tools.JavaCompiler}. The classpath
 * includes the configured game jar (or, as a fallback, the creator's own
 * runtime classpath, which contains the game classes), so the mod API resolves.
 * Diagnostics are collected to drive the Problems panel.
 */
public final class ModCompiler {

    /** Outcome of a compile: success flag plus collected diagnostics. */
    public record Result(boolean success, List<Diagnostic<? extends JavaFileObject>> diagnostics,
                         int fileCount) {
    }

    private ModCompiler() {
    }

    public static Result compile(ModProject project, Settings settings, Writer messages) {
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
        if (compiler == null) {
            return new Result(false, diagnostics.getDiagnostics(), 0);
        }

        List<Path> sources = project.sourceFiles();
        if (sources.isEmpty()) {
            return new Result(true, diagnostics.getDiagnostics(), 0);
        }

        try {
            Files.createDirectories(project.buildClasses());
        } catch (IOException e) {
            return new Result(false, diagnostics.getDiagnostics(), 0);
        }

        StandardJavaFileManager fm = compiler.getStandardFileManager(
                diagnostics, null, StandardCharsets.UTF_8);
        Iterable<? extends JavaFileObject> units = fm.getJavaFileObjectsFromFiles(
                sources.stream().map(Path::toFile).toList());

        List<String> options = new ArrayList<>();
        options.add("-classpath");
        options.add(classpath(settings));
        options.add("-d");
        options.add(project.buildClasses().toString());
        options.add("-encoding");
        options.add("UTF-8");

        boolean ok = compiler.getTask(messages, fm, diagnostics, options, null, units).call();
        try {
            fm.close();
        } catch (IOException ignored) {
            // best effort
        }
        return new Result(ok, diagnostics.getDiagnostics(), sources.size());
    }

    /** Game jar (if configured) plus the creator's own runtime classpath. */
    private static String classpath(Settings settings) {
        StringBuilder cp = new StringBuilder();
        if (settings != null && settings.gameJarPath != null && !settings.gameJarPath.isBlank()) {
            cp.append(settings.gameJarPath).append(File.pathSeparator);
        }
        cp.append(System.getProperty("java.class.path"));
        return cp.toString();
    }
}
