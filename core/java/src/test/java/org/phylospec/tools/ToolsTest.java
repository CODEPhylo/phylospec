package org.phylospec.tools;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

public class ToolsTest {
    @TempDir
    Path tempDir;

    @Test
    public void convertersPrintTheConvertedScript() throws IOException {
        Path file = this.tempDir.resolve("model.phylospec");
        Files.writeString(file, "Real x ~ Normal(mean=0, sd=1)\n");

        for (String tool : new String[] {"to-json", "to-rev", "to-lphy"}) {
            ToolRun run = ToolRun.run(tool, file.toString());
            assertEquals(0, run.exitCode(), run.err());
            assertTrue(run.out().contains("x"));
        }
    }

    @Test
    public void scriptsCanBeReadFromStdin() {
        InputStream originalIn = System.in;
        System.setIn(new ByteArrayInputStream("Real x ~ Foo(a=1)\n".getBytes()));
        try {
            ToolRun run = ToolRun.run("validate", "-");
            assertEquals(1, run.exitCode());
            assertTrue(run.out().contains("Foo"));
        } finally {
            System.setIn(originalIn);
        }
    }

    @Test
    public void missingFilesAreReportedWithoutAStackTrace() {
        ToolRun run =
                ToolRun.run("to-json", this.tempDir.resolve("missing.phylospec").toString());

        assertEquals(2, run.exitCode());
        assertTrue(run.err().contains("Could not read"));
        assertFalse(run.err().contains("\tat "));
    }

    @Test
    public void incorrectUsageIsReported() {
        assertEquals(2, ToolRun.run().exitCode());
        assertEquals(2, ToolRun.run("unknown-tool").exitCode());
        assertEquals(2, ToolRun.run("to-json").exitCode());
    }

    @Test
    public void everyToolHasAHelpPage() {
        for (String tool : Tools.createCommandLine().getSubcommands().keySet()) {
            ToolRun run = ToolRun.run(tool, "--help");
            assertEquals(0, run.exitCode(), run.err());
            assertTrue(run.out().contains("Usage: phylospec-tools " + tool));
        }
    }
}
