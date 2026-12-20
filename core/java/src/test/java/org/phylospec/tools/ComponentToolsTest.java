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
        assertTrue(first.get("qualifiedName").asText().endsWith(".Normal"));
        assertEquals("distribution", first.get("kind").asText());
        assertEquals(
                "Normal(mean: phylospec.types.Real, sd: phylospec.types.PositiveReal) -> phylospec.types.Real",
                first.get("signature").asText());
    }

    @Test
    public void findMatchesWordsInDescriptions() throws IOException {
        JsonNode matches = ToolRun.run("find", "pure-birth").json().get("matches");

        assertTrue(matches.size() > 0);
        matches.forEach(match -> assertTrue(match.get("qualifiedName").asText().endsWith(".Yule")));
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
        JsonNode report = ToolRun.run("find", "--kind", "distribution", "--returns", "phylospec.types.Tree")
                .json();

        assertTrue(report.get("count").asInt() > 0);
        for (JsonNode match : report.get("matches")) {
            assertEquals("distribution", match.get("kind").asText());
            assertTrue(match.get("signature").asText().contains(") -> phylospec.types.Tree"));
        }
    }

    @Test
    public void findReturnsIncludesSubtypes() throws IOException {
        // Exponential draws PositiveReal values, which are Real values as well
        JsonNode matches = ToolRun.run("find", "--returns", "phylospec.types.Real", "--limit", "1000")
                .json()
                .get("matches");

        boolean hasExponential = false;
        for (JsonNode match : matches) {
            hasExponential |= match.get("qualifiedName").asText().endsWith(".Exponential");
        }
        assertTrue(hasExponential);
    }

    @Test
    public void findReportsOmittedMatches() throws IOException {
        JsonNode report = ToolRun.run("find", "--limit", "3").json();

        assertEquals(3, report.get("matches").size());
        assertEquals(report.get("count").asInt() - 3, report.get("omitted").asInt());
        assertEquals(0, ToolRun.run("find", "Yule").json().get("omitted").asInt());
        assertEquals(2, ToolRun.run("find", "--limit", "-1").exitCode());
    }

    @Test
    public void findRejectsTypesOutsideTheirNamespace() {
        // a type named like a known one in another namespace must not be matched by its atomic name
        assertEquals(2, ToolRun.run("find", "--returns", "other.namespace.Real").exitCode());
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

        assertEquals("phylospec.types.NonNegativeReal", type.get("extends").asText());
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
