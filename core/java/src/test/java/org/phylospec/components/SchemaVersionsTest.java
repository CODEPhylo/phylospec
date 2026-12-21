package org.phylospec.components;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

public class SchemaVersionsTest {

    @Test
    public void testReadsDocumentWithSupportedVersion() throws IOException {
        ComponentLibrarySchema schema = SchemaVersions.readDocument(
                stream(libraryJson("\"schemaVersion\": 5,")),
                ComponentLibrarySchema.class,
                SchemaVersions.COMPONENT_LIBRARY,
                "component library");

        assertEquals("Test Library", schema.getComponentLibrary().getName());
    }

    @Test
    public void testRejectsDocumentWithoutVersion() {
        IOException exception = assertThrows(
                IOException.class, () -> ComponentResolver.loadLibraryFromInputStream(stream(libraryJson(""))));

        assertEquals(
                "The component library does not declare a schemaVersion, but schemaVersion 5 is required.",
                exception.getMessage());
    }

    @Test
    public void testRejectsDocumentWithOtherVersion() {
        IOException exception = assertThrows(
                IOException.class,
                () -> ComponentResolver.loadLibraryFromInputStream(stream(libraryJson("\"schemaVersion\": 6,"))));

        assertEquals(
                "The component library declares schemaVersion 6, but only schemaVersion 5 is supported.",
                exception.getMessage());
    }

    @Test
    public void testRejectsNonIntegerVersion() {
        IOException exception = assertThrows(
                IOException.class,
                () -> ComponentResolver.loadLibraryFromInputStream(stream(libraryJson("\"schemaVersion\": \"5\","))));

        assertEquals(
                "The component library declares schemaVersion \"5\", but only schemaVersion 5 is supported.",
                exception.getMessage());
    }

    @Test
    public void testRejectsEngineSpecificationWithOtherVersion() {
        String engineJson = """
                {
                  "schemaVersion": 2,
                  "name": "test",
                  "engineVersion": "1.0.0",
                  "dependsOn": [],
                  "generators": [],
                  "installationInstructions": "none",
                  "installationWebsite": "https://example.org"
                }
                """;

        assertThrows(
                IOException.class,
                () -> SchemaVersions.readDocument(
                        stream(engineJson),
                        EngineSpecificationSchema.class,
                        SchemaVersions.ENGINE_SPECIFICATION,
                        "engine specification"));
    }

    @Test
    public void testRejectsEmptyDocument() {
        assertThrows(IOException.class, () -> ComponentResolver.loadLibraryFromInputStream(stream("")));
    }

    /** Returns a minimal component library, with the given member placed before the library itself. */
    private static String libraryJson(String versionMember) {
        return """
                {
                  %s
                  "componentLibrary": {
                    "name": "Test Library",
                    "version": "1.0.0",
                    "description": "Library used to test schema versions.",
                    "types": [],
                    "generators": []
                  }
                }
                """.formatted(versionMember);
    }

    private static InputStream stream(String json) {
        return new ByteArrayInputStream(json.getBytes(StandardCharsets.UTF_8));
    }
}
