package toni.lib.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Runs without Minecraft: `./gradlew :<target>:test`. */
class ConfigBaseTest {
    enum Mode { OFF, SIMPLE, FANCY }

    static class Inner extends ConfigBase {
        final ConfigInt depthValue = i(1, 0, 5, "inner value", "Inside the nested config");

        @Override
        public String getName() {
            return "inner";
        }
    }

    static class Sample extends ConfigBase {
        final ConfigBool top = b(true, "top", "A value outside any group");
        final ConfigGroup general = group(0, "general", "General settings");
        final ConfigInt number = i(3, 0, 10, "number", "A number");
        final ConfigFloat ratio = f(0.1f, 0f, 1f, "ratio");
        final ConfigEnum<Mode> mode = e(Mode.SIMPLE, "mode", "A mode");
        final ConfigGroup sub = group(1, "sub group");
        final ConfigString text = s("a \"quoted\" # text", "Allowed Sleep Time", "A key with spaces");
        final ConfigGroup lists = group(0, "lists");
        final ConfigStringList names = list(List.of("a", "b"), "names", o -> !"bad".equals(o), "A list");
        final Inner inner = nested(0, Inner::new, "A nested config");

        @Override
        public String getName() {
            return "sample";
        }
    }

    @Test
    void writesDefaultsAndReadsThemBack(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("sub/sample-common.toml");
        Sample config = ConfigBase.load(file, Sample::new);
        String text = Files.readString(file);
        assertTrue(text.contains("[general]"), text);
        assertTrue(text.contains("[general.\"sub group\"]"), text);
        assertTrue(text.contains("\"Allowed Sleep Time\" = \"a \\\"quoted\\\" # text\""), text);
        assertTrue(text.contains("#Range: 0 ~ 10"), text);
        assertTrue(text.contains("#Allowed Values: OFF, SIMPLE, FANCY"), text);
        assertTrue(text.contains("ratio = 0.1\n"), text);
        assertTrue(text.contains("[inner]"), text);
        assertTrue(text.indexOf("top = true") < text.indexOf("[general]"), text);

        config.number.set(7);
        config.mode.set(Mode.FANCY);
        config.names.set(List.of("x", "y, z"));
        config.inner.depthValue.set(4);
        config.save();

        Sample again = ConfigBase.load(file, Sample::new);
        assertEquals(7, again.number.get());
        assertEquals(Mode.FANCY, again.mode.get());
        assertEquals(List.of("x", "y, z"), again.names.get());
        assertEquals(4, again.inner.depthValue.get());
        assertEquals("a \"quoted\" # text", again.text.get());
        assertEquals(0.1f, again.ratio.getF());
    }

    @Test
    void readsAForgeWrittenFileAndCorrectsIt(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("sample-common.toml");
        Files.writeString(file, """
            #.
            #A value outside any group
            top = false

            #.
            #General settings
            [general]
            \t#.
            \t#A number
            \t#Range: 0 ~ 10
            \tnumber = 99
            \tratio = 1
            \tmode = "fancy" # a comment
            \tunknown = 5

            \t[general."sub group"]
            \t\t"Allowed Sleep Time" = 'literal'

            [lists]
            \tnames = ["one",
            \t\t"bad", "two"]
            """);
        Sample config = ConfigBase.load(file, Sample::new);
        assertFalse(config.top.get());
        assertEquals(3, config.number.get(), "out of range: the default");
        assertEquals(1.0, config.ratio.get());
        assertEquals(Mode.FANCY, config.mode.get());
        assertEquals("literal", config.text.get());
        assertEquals(List.of("one", "two"), config.names.get());
        assertEquals(1, config.inner.depthValue.get());
        String text = Files.readString(file);
        assertTrue(text.contains("number = 3"), text);
        assertFalse(text.contains("unknown"), text);
    }

    @Test
    void noFileMeansDefaults() {
        Sample config = ConfigBase.load(null, Sample::new);
        assertEquals(3, config.number.get());
        config.save();
    }
}
