package org.phylospec.components;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;

/**
 * Reads component libraries and engine specifications only if they declare the schema version
 * their model classes were generated from. Documents of any other version are rejected with a
 * clear message, instead of being bound to a model whose structure they do not match.
 *
 * <p>The constants have to match the schemas in the {@code schema} folder that the model classes are
 * generated from, so a new schema version requires updating both together.
 */
public final class SchemaVersions {

    /** The schema version of {@link ComponentLibrarySchema}. */
    public static final int COMPONENT_LIBRARY = 5;

    /** The schema version of {@link EngineSpecificationSchema}. */
    public static final int ENGINE_SPECIFICATION = 1;

    private SchemaVersions() {}

    /**
     * Parses a JSON document as the given model. Throws an {@link IOException} if the document does
     * not declare exactly the supported schema version.
     *
     * @param description what the document is, used in error messages (e.g. "component library")
     */
    public static <T> T readDocument(InputStream input, Class<T> model, int supportedVersion, String description)
            throws IOException {
        ObjectMapper mapper = new ObjectMapper();
        JsonNode document = mapper.readTree(input);

        checkSchemaVersion(document, supportedVersion, description);
        return mapper.treeToValue(document, model);
    }

    /**
     * Throws an {@link IOException} unless the document declares the supported schema version.
     */
    private static void checkSchemaVersion(JsonNode document, int supportedVersion, String description)
            throws IOException {
        JsonNode declaredVersion = document.get("schemaVersion");

        if (declaredVersion == null) {
            throw new IOException("The " + description + " does not declare a schemaVersion, " + "but schemaVersion "
                    + supportedVersion + " is required.");
        }

        if (!declaredVersion.isInt() || declaredVersion.asInt() != supportedVersion) {
            throw new IOException("The " + description + " declares schemaVersion " + declaredVersion
                    + ", but only schemaVersion " + supportedVersion + " is supported.");
        }
    }
}
