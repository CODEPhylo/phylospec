package org.phylospec;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

public class ComponentToolsTest {
    private static final ObjectMapper MAPPER = new ObjectMapper();

    /** The exit code, stdout and stderr of a tool run. */
    private record Run(int exitCode, String out, String err) {
        JsonNode json() throws IOException {
            return MAPPER.readTree(this.out);
        }
    }

    private Run run(Tool tool, String... args) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ByteArrayOutputStream err = new ByteArrayOutputStream();
        int exitCode = tool.run(
                args,
                new PrintStream(out, true, StandardCharsets.UTF_8),
                new PrintStream(err, true, StandardCharsets.UTF_8));
        return new Run(exitCode, out.toString(StandardCharsets.UTF_8), err.toString(StandardCharsets.UTF_8));
    }

    private interface Tool {
        int run(String[] args, PrintStream out, PrintStream err);
    }

    @Test
    public void findRanksExactNameMatchesFirst() throws IOException {
        Run run = this.run(Tools::find, "find", "Normal");

        assertEquals(0, run.exitCode());
        JsonNode first = run.json().get("matches").get(0);
        assertEquals("Normal", first.get("name").asText());
        assertEquals("distribution", first.get("kind").asText());
        assertEquals(
                "Normal(mean=<Real>, sd=<PositiveReal>)", first.get("template").asText());
    }

    @Test
    public void findMatchesWordsInDescriptions() throws IOException {
        JsonNode matches = this.run(Tools::find, "find", "pure-birth").json().get("matches");

        assertTrue(matches.size() > 0);
        matches.forEach(match -> assertEquals("Yule", match.get("name").asText()));
    }

    @Test
    public void findFiltersByKindAndReturnedType() throws IOException {
        JsonNode report = this.run(Tools::find, "find", "--kind", "distribution", "--returns", "Tree")
                .json();

        assertTrue(report.get("count").asInt() > 0);
        for (JsonNode match : report.get("matches")) {
            assertEquals("distribution", match.get("kind").asText());
            assertTrue(match.get("produces").asText().startsWith("Tree"));
        }
    }

    @Test
    public void findReturnsIncludesSubtypes() throws IOException {
        // Exponential draws PositiveReal values, which are Real values as well
        JsonNode matches =
                this.run(Tools::find, "find", "--returns", "Real").json().get("matches");

        boolean hasExponential = false;
        for (JsonNode match : matches) {
            hasExponential |= match.get("name").asText().equals("Exponential");
        }
        assertTrue(hasExponential);
    }

    @Test
    public void findFiltersByArgumentType() throws IOException {
        JsonNode matches =
                this.run(Tools::find, "find", "--takes", "QMatrix").json().get("matches");

        assertTrue(matches.size() > 0);
        matches.forEach(match -> assertTrue(match.get("signature").asText().contains("QMatrix")));
    }

    @Test
    public void findRejectsUnknownKinds() {
        Run run = this.run(Tools::find, "find", "--kind", "planet");

        assertEquals(2, run.exitCode());
        assertTrue(run.err().contains("Unknown kind"));
    }

    @Test
    public void describeReportsArgumentsOfEveryOverload() throws IOException {
        Run run = this.run(Tools::describe, "describe", "Yule");

        assertEquals(0, run.exitCode());
        JsonNode generators = run.json().get("generators");
        assertEquals(2, generators.size());
        assertEquals(
                "birthRate",
                generators.get(0).get("arguments").get(0).get("name").asText());
    }

    @Test
    public void describeReportsTypesWithTheirProducers() throws IOException {
        JsonNode type = this.run(Tools::describe, "describe", "PositiveReal")
                .json()
                .get("types")
                .get(0);

        assertEquals("NonNegativeReal", type.get("extends").asText());
        assertTrue(type.get("producedBy").toString().contains("Exponential"));
    }

    @Test
    public void describeSuggestsNamesForUnknownComponents() throws IOException {
        Run run = this.run(Tools::describe, "describe", "Yul");

        assertEquals(1, run.exitCode());
        assertFalse(run.json().get("found").asBoolean());
        assertEquals("Yule", run.json().get("suggestions").get(0).asText());
    }

    @Test
    public void describeRequiresAName() {
        assertEquals(2, this.run(Tools::describe, "describe").exitCode());
    }
}
