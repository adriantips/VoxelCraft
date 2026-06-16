package com.minecraft.mod;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.tools.JavaCompiler;
import javax.tools.StandardJavaFileManager;
import javax.tools.ToolProvider;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Verifies the emulator hot-reload path: a freshly built jar staged via
 * {@link ModLoader#stageReload} replaces the running mod jar on the next
 * {@link ModLoader#pollHotReload}, with the swap (and the registry update it
 * implies) surviving the unload/copy/rescan cycle. This is the cycle the mod
 * creator drives on Ctrl+Shift+H.
 */
class HotReloadStagingTest {

    private static String source(float hardness) {
        return """
                package hr;
                import com.minecraft.mod.*;
                import com.minecraft.item.ToolType;
                public class HrMod implements ModEntry {
                    public String getId() { return "hr_mod"; }
                    public String getName() { return "Hot Reloadable"; }
                    public String getVersion() { return "1.0.0"; }
                    public void onLoad(ModContext ctx) {
                        ctx.blocks().register(BlockDefinition.builder()
                            .id("hr_mod:thing").hardness(%H%f)
                            .tool(ToolType.PICKAXE, 1).build());
                    }
                    public void onUnload() { }
                }
                """.replace("%H%", Float.toString(hardness));
    }

    @AfterEach
    void tearDown() {
        ModEvents.clear();
        ModLoader.unloadAll();
    }

    @Test
    void stagedJarReplacesRunningModOnHotReload(@TempDir Path tmp) throws Exception {
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        assumeTrue(compiler != null, "system Java compiler unavailable");

        Path modsDir = Files.createDirectories(tmp.resolve("mods"));
        Path jarInDir = modsDir.resolve("hr.jar");

        // v1: hardness 2.0 -> loaded as the live mod.
        buildJar(compile(compiler, tmp.resolve("v1"), source(2.0f)), jarInDir, "hr.HrMod");
        ModLoader.scan(modsDir);
        assertEquals(1, ModLoader.loaded().size());
        assertEquals(2.0f, ModRegistries.block("hr_mod:thing").hardness, 1e-4);

        // v2: hardness 5.0 -> built to a staging path, NOT yet in the mods dir.
        Path staged = tmp.resolve("staged/hr.jar");
        Files.createDirectories(staged.getParent());
        buildJar(compile(compiler, tmp.resolve("v2"), source(5.0f)), staged, "hr.HrMod");

        ModLoader.stageReload(staged, jarInDir);
        ModLoader.requestHotReload();
        ModLoader.pollHotReload();

        assertEquals(1, ModLoader.loaded().size(), "exactly one mod after reload");
        var block = ModRegistries.block("hr_mod:thing");
        assertNotNull(block, "block re-registered after reload");
        assertEquals(5.0f, block.hardness, 1e-4, "staged v2 replaced v1");
    }

    private static Path compile(JavaCompiler compiler, Path work, String src) throws IOException {
        Path srcDir = Files.createDirectories(work.resolve("src/hr"));
        Path file = srcDir.resolve("HrMod.java");
        Files.writeString(file, src);
        Path classes = Files.createDirectories(work.resolve("classes"));
        StandardJavaFileManager fm = compiler.getStandardFileManager(null, null, StandardCharsets.UTF_8);
        var units = fm.getJavaFileObjects(file);
        boolean ok = compiler.getTask(null, fm, null,
                List.of("-classpath", System.getProperty("java.class.path"),
                        "-d", classes.toString()), null, units).call();
        fm.close();
        if (!ok) {
            throw new IllegalStateException("mod source did not compile");
        }
        return classes;
    }

    private static void buildJar(Path classesRoot, Path jarPath, String entryClass) throws IOException {
        try (JarOutputStream jar = new JarOutputStream(Files.newOutputStream(jarPath))) {
            jar.putNextEntry(new JarEntry("META-INF/mod.json"));
            jar.write(("{ \"entryClass\": \"" + entryClass + "\" }").getBytes(StandardCharsets.UTF_8));
            jar.closeEntry();
            try (var stream = Files.walk(classesRoot)) {
                for (Path p : (Iterable<Path>) stream.filter(Files::isRegularFile)::iterator) {
                    String name = classesRoot.relativize(p).toString().replace('\\', '/');
                    jar.putNextEntry(new JarEntry(name));
                    jar.write(Files.readAllBytes(p));
                    jar.closeEntry();
                }
            }
        }
    }
}
