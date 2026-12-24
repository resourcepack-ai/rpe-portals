package ai.resourcepack.addons.portals.window;

import ai.resourcepack.common.shader.GlslScan;
import ai.resourcepack.common.shader.MergedShaders;
import ai.resourcepack.common.shader.PackSource;
import ai.resourcepack.common.shader.ShaderMerge;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * The window's text shader beside the other packs that replace the same file:
 * a client keeps one copy of it, so on 26.2 a portal and a HUD only both draw
 * when the two can be put into one. The other packs are the ones the merge's
 * own tests use, from plugin-common. Every merge is also written to
 * {@code build/shader-merge/}, to be compiled on a real driver.
 */
class WindowShaderTest {

    private static final Path PACKS = Path.of("../../plugin-common/src/test/resources/shader-merge/siblings");
    private static final int FORMAT = 88;

    /** A colour table that is no real one, of the right shape. */
    private static Map<String, String> table() {
        Map<String, String> t = new TreeMap<>();
        t.put("@HASH@", "0u" + ",0u".repeat(1023));
        t.put("@HASH_MUL@", "2654435761");
        t.put("@HASH_PROBES@", "3");
        t.put("@SYMS@", "0" + ",0".repeat(255));
        t.put("@RGBS@", "0" + ",0".repeat(255));
        t.put("@MARK0@", "17");
        t.put("@MARK1@", "42");
        return t;
    }

    private static PackSource portals() throws Exception {
        Map<String, String> files = new TreeMap<>();
        files.put("pack.mcmeta", Files.readString(
                Path.of("src/main/resources/content/portals/resourcepack/pack.mcmeta")));
        for (String name : List.of("text.vsh", "text.fsh")) {
            files.put("portals_v88/assets/minecraft/shaders/core/" + name, WindowShader.shader(name, table()));
        }
        return PackSource.of("Portals", files);
    }

    private static PackSource other(String name) {
        assumeTrue(Files.isDirectory(PACKS), "the merge's test packs are not here");
        return PackSource.read(name, PACKS.resolve(name)).orElseThrow();
    }

    @Test
    void nothingIsLeftUnfilled() throws Exception {
        for (String name : List.of("text.vsh", "text.fsh")) {
            String text = WindowShader.shader(name, table());
            assertTrue(!text.contains("@") && !text.contains("\r"), name);
            assertTrue(ShaderMerge.marked(text), name + " says what it adds");
            assertEquals(1, GlslScan.of(text).mainCount(), name);
        }
    }

    @Test
    void sharesOneFileWithEveryOtherPluginOfOurs() throws Exception {
        for (String name : List.of("rp-engine", "mcgui", "dialog-engine")) {
            check("portals-under-" + name, portals(), other(name));
            check("portals-over-" + name, other(name), portals());
        }
    }

    private static void check(String where, PackSource below, PackSource top) throws Exception {
        MergedShaders.Plan plan = MergedShaders.stack(null, List.of(below), top, 69);
        assertTrue(plan.refused().isEmpty(), where + " refused: " + plan.refused());
        Map<String, byte[]> files = new TreeMap<>();
        top.files().forEach((path, text) -> files.put(path, text.getBytes(StandardCharsets.UTF_8)));
        PackSource built = PackSource.ofBytes(top.name(), MergedShaders.into(files, plan));
        List<String> texts = new ArrayList<>();
        for (String stage : List.of("vsh", "fsh")) {
            String text = built.resolve(ShaderMerge.corePath("text", stage), FORMAT).orElseThrow();
            assertTrue(text.contains("spwOn"), where + ": the window's " + stage);
            assertEquals(1, GlslScan.of(text).mainCount(), where + ": one main in " + stage);
            texts.add(text);
            Path out = Path.of("build/shader-merge/" + where).resolve(ShaderMerge.corePath("text", stage));
            Files.createDirectories(out.getParent());
            Files.writeString(out, text);
        }
        assertTrue(ShaderMerge.unlinked(texts.get(0), texts.get(1)).isEmpty(),
                where + ": " + ShaderMerge.unlinked(texts.get(0), texts.get(1)));
        // The window writes its own depth, so every path through the merged shader has to write one.
        String main = texts.get(1).substring(texts.get(1).lastIndexOf("void main()"));
        assertTrue(main.contains("gl_FragDepth = gl_FragCoord.z;"), where + ": the depth");
    }
}
