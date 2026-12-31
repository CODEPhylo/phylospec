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
    public void guidePrintsTheAgentGuideAndTheLanguageReference() {
        ToolRun run = ToolRun.run("guide");

        assertEquals(0, run.exitCode(), run.err());
        assertTrue(run.out().startsWith("# Writing PhyloSpec Models as an Agent"));
        assertTrue(run.out().contains("\n# Modeling Language"));
    }

    @Test
    public void examplesInTheAgentGuideAreValid() throws IOException {
        // the language reference also shows invalid scripts, to explain what does not work
        String agentGuide = ToolRun.run("guide").out().split("The full language reference follows")[0];
        String[] examples = agentGuide.split("```phylospec\n");
        assertEquals(2, examples.length);

        for (int i = 1; i < examples.length; i++) {
            Path file = this.tempDir.resolve("example" + i + ".phylospec");
            Files.writeString(file, examples[i].split("```")[0]);

            ToolRun run = ToolRun.run("validate", file.toString());

            assertEquals(0, run.exitCode(), run.out());
            assertTrue(run.out().startsWith("valid: 0 errors"), run.out());
        }
    }

    @Test
    public void scriptsCanBeFormatted() throws IOException {
        Path file = this.tempDir.resolve("model.phylospec");
        Files.writeString(file, "Real   x=1\n");

        ToolRun run = ToolRun.run("format", file.toString());

        assertEquals(0, run.exitCode(), run.err());
        assertEquals("Real x = 1\n", run.out());
        assertEquals("Real   x=1\n", Files.readString(file));
    }

    @Test
    public void scriptsWithSyntaxErrorsCannotBeFormatted() throws IOException {
        Path file = this.tempDir.resolve("broken.phylospec");
        Files.writeString(file, "Real x = (1 +\n");

        ToolRun run = ToolRun.run("format", file.toString());

        assertEquals(1, run.exitCode());
        assertTrue(run.out().isEmpty());
        assertTrue(run.err().contains("cannot be formatted"), run.err());
    }

    @Test
    public void scriptsCanBeConvertedToJson() throws IOException {
        Path file = this.tempDir.resolve("model.phylospec");
        Files.writeString(file, "Real x ~ Normal(mean=0, sd=1)\n");

        ToolRun run = ToolRun.run("to-json", file.toString());

        assertEquals(0, run.exitCode(), run.err());
        assertEquals(1, run.json().get("statements").size());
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
