package org.phylospec.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.phylospec.components.EngineSpecificationSchema;

public class FindEngineTest {

    private final PhyloSpecRepository repository = new PhyloSpecRepository(
            List.of(), List.of(createEngine("beast3", "1.0.0"), createEngine("beast3", "1.1.0")));

    private static EngineSpecificationSchema createEngine(String name, String version) {
        EngineSpecificationSchema engine = new EngineSpecificationSchema();
        engine.setName(name);
        engine.setEngineVersion(version);
        return engine;
    }

    @Test
    public void latestVersionIsUsedByDefault() {
        assertEquals("1.1.0", this.repository.findEngine("beast3").orElseThrow().getEngineVersion());
    }

    @Test
    public void versionCanBeGiven() {
        assertEquals(
                "1.0.0",
                this.repository.findEngine("beast3@1.0.0").orElseThrow().getEngineVersion());
    }

    @Test
    public void unknownEnginesAndVersionsAreNotFound() {
        assertTrue(this.repository.findEngine("unknown").isEmpty());
        assertTrue(this.repository.findEngine("beast3@9.9.9").isEmpty());
    }
}
