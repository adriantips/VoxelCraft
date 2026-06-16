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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * End-to-end {@link ModLoader} test: compiles a real mod with the system Java
 * compiler, packages it into a jar with a mod.json, drops it in a temp mods
 * dir, and verifies scan/load/unload round-trips against the game registries.
 */
class ModLoaderJarTest {

    private static final String SOURCE = """
            package e2e;
            import com.minecraft.mod.*;
            import com.minecraft.item.ToolType;
            public class E2EMod implements ModEntry {
                public String getId() { return "e2e_mod"; }
                public String getName() { return "End To End"; }
                public String getVersion() { return "0.1.0"; }
                public void onLoad(ModContext ctx) {
                    ctx.blocks().register(BlockDefinition.builder()
                        .id("e2e_mod:thing").hardness(2.0f)
                        .tool(ToolType.PICKAXE, 1).build());
                }
                public void onUnload() { }
            }
            """;

    @AfterEach
    void tearDown() {
        ModEvents.clear();
        ModLoader.unloadAll();
    }

    @Test
    void compilesPackagesScansAndUnloadsAJarMod(@TempDir Path tmp) throws Exception {
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        assumeTrue(compiler != null, "system Java compiler unavailable");

        Path srcDir = Files.createDirectories(tmp.resolve("src/e2e"));
        Path src = srcDir.resolve("E2EMod.java");
        Files.writeString(src, SOURCE);

        Path classes = Files.createDirectories(tmp.resolve("classes"));
        String classpath = System.getProperty("java.class.path");
        StandardJavaFileManager fm = compiler.getStandardFileManager(null, null, StandardCharsets.UTF_8);
        var units = fm.getJavaFileObjects(src);
        boolean ok = compiler.getTask(null, fm, null,
                List.of("-classpath", classpath, "-d", classes.toString()), null, units).call();
        fm.close();
        assertTrue(ok, "mod should compile");

        Path modsDir = Files.createDirectories(tmp.resolve("mods"));
        buildJar(classes, modsDir.resolve("e2e.jar"), "e2e.E2EMod");

        ModLoader.scan(modsDir);

        List<LoadedMod> loaded = ModLoader.loaded();
        assertEquals(1, loaded.size());
        assertEquals("e2e_mod", loaded.get(0).id);

        com.minecraft.block.Block block = ModRegistries.block("e2e_mod:thing");
        assertNotNull(block, "block should be registered");
        assertEquals("Thing", block.name);
        assertEquals(2.0f, block.hardness, 1e-4);
        assertTrue(block.id > 0);

        ModLoader.unloadAll();
        assertTrue(ModLoader.loaded().isEmpty());
        assertNull(ModRegistries.block("e2e_mod:thing"));
    }

    /** Packs the compiled classes plus a mod.json into a jar. */
    private static void buildJar(Path classesRoot, Path jarPath, String entryClass) throws IOException {
        try (JarOutputStream jar = new JarOutputStream(Files.newOutputStream(jarPath))) {
            // mod.json
            jar.putNextEntry(new JarEntry("META-INF/mod.json"));
            jar.write(("{ \"entryClass\": \"" + entryClass + "\" }").getBytes(StandardCharsets.UTF_8));
            jar.closeEntry();
            // class files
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
