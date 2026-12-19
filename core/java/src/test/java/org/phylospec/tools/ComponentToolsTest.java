package org.phylospec.tools;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import java.io.IOException;
import org.junit.jupiter.api.Test;

public class ComponentToolsTest {
    @Test
    public void findRanksExactNameMatchesFirst() throws IOException {
        ToolRun run = ToolRun.run("find", "Normal");

        assertEquals(0, run.exitCode());
        JsonNode first = run.json().get("matches").get(0);
        assertEquals("Normal", first.get("name").asText());
        assertEquals("distribution", first.get("kind").asText());
        assertEquals(
                "Normal(mean: Real, sd: PositiveReal) -> Real",
                first.get("signature").asText());
    }

    @Test
    public void findMatchesWordsInDescriptions() throws IOException {
        JsonNode matches = ToolRun.run("find", "pure-birth").json().get("matches");

        assertTrue(matches.size() > 0);
        matches.forEach(match -> assertEquals("Yule", match.get("name").asText()));
    }

    @Test
    public void findMatchesNamespaces() throws IOException {
        JsonNode matches = ToolRun.run("find", "distributions.tree").json().get("matches");

        assertTrue(matches.size() > 0);
        matches.forEach(
                match -> assertTrue(match.get("qualifiedName").asText().startsWith("phylospec.distributions.tree.")));
    }

    @Test
    public void findFiltersByKindAndReturnedType() throws IOException {
        JsonNode report = ToolRun.run("find", "--kind", "distribution", "--returns", "Tree")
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
        JsonNode matches = ToolRun.run("find", "--returns", "Real").json().get("matches");

        boolean hasExponential = false;
        for (JsonNode match : matches) {
            hasExponential |= match.get("name").asText().equals("Exponential");
        }
        assertTrue(hasExponential);
    }

    @Test
    public void findRejectsUnknownKinds() {
        ToolRun run = ToolRun.run("find", "--kind", "planet");

        assertEquals(2, run.exitCode());
        assertTrue(run.err().contains("planet"));
    }

    @Test
    public void describeReportsArgumentsOfEveryOverload() throws IOException {
        ToolRun run = ToolRun.run("describe", "Yule");

        assertEquals(0, run.exitCode());
        JsonNode generators = run.json().get("matches");
        assertEquals(2, generators.size());
        assertEquals(
                "birthRate",
                generators.get(0).get("arguments").get(0).get("name").asText());
    }

    @Test
    public void describeReportsTypes() throws IOException {
        JsonNode type =
                ToolRun.run("describe", "PositiveReal").json().get("matches").get(0);

        assertEquals("NonNegativeReal", type.get("extends").asText());
        assertEquals("type", type.get("kind").asText());
    }

    @Test
    public void describeSuggestsNamesForUnknownComponents() throws IOException {
        ToolRun run = ToolRun.run("describe", "Yul");

        assertEquals(1, run.exitCode());
        assertEquals(0, run.json().get("count").asInt());
        assertEquals("Yule", run.json().get("suggestions").get(0).asText());
    }

    @Test
    public void describeRequiresAName() {
        assertEquals(2, ToolRun.run("describe").exitCode());
    }
}
