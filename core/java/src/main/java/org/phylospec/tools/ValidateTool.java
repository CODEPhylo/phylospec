package org.phylospec.tools;

import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.stream.Collectors;
import org.phylospec.Validator;
import org.phylospec.components.ComponentResolver;
import org.phylospec.components.EngineSpecificationSchema;
import org.phylospec.components.SchemaVersions;
import org.phylospec.errors.Diagnostic;
import org.phylospec.repository.PhyloSpecRepository;
import org.phylospec.workspace.Workspace;
import picocli.CommandLine.Command;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;
import picocli.CommandLine.Spec;

/**
 * Parses a script and runs the type checker, printing every diagnostic found.
 *
 * <p>The JSON report has the form:
 *
 * <pre>{@code
 * {
 *   "file": "model.phylospec",
 *   "engines": ["beast3@1.0.0"],
 *   "valid": false,
 *   "errorCount": 1,
 *   "warningCount": 0,
 *   "diagnostics": [
 *     {
 *       "severity": "error",
 *       "line": 3, "column": 5, "endLine": 3, "endColumn": 9,
 *       "message": "...",
 *       "hint": "...",
 *       "examples": ["..."]
 *     }
 *   ]
 * }
 * }</pre>
 *
 * <p>Without {@code --json}, the diagnostics are printed for a human to read, followed by a line
 * summarizing them.
 *
 * Lines and columns are 1-based and {@code endColumn} is inclusive. The location
 * fields are null when an error has no known position. Unsupported generators are
 * reported as warnings for the engines passed with {@code --engine}.
 */
@Command(
        name = "validate",
        description = "Parses a script and runs the type checker, reporting every error and warning.",
        exitCodeListHeading = "Exit codes:%n",
        exitCodeList = {
            "0:The script has no errors (warnings are allowed).",
            "1:The script has errors.",
            "2:The command is used incorrectly or a file cannot be read."
        })
class ValidateTool implements Callable<Integer> {

    @Spec
    private CommandSpec spec;

    @Parameters(paramLabel = "file.phylospec", description = Tools.SCRIPT_DESCRIPTION)
    private Path file;

    @Option(names = "--json", description = "Print a machine-readable report.")
    private boolean isJson;

    @Option(
            names = "--engine",
            paramLabel = "name[@version]",
            description = "Also warn about parts of the model this engine cannot run. The engine is looked up in the"
                    + " central repository, or read from a local engine specification if it is a path to a .json file."
                    + " Can be repeated.")
    private List<String> engineArguments = List.of();

    @Override
    public Integer call() throws IOException {
        PrintWriter out = this.spec.commandLine().getOut();
        String source = Tools.readPhyloSpecSource(this.file);

        List<EngineSpecificationSchema> engines = new ArrayList<>();
        for (String engineArgument : this.engineArguments) {
            engines.add(this.loadEngine(engineArgument));
        }

        List<Diagnostic> diagnostics = this.checkScript(source, engines);

        if (this.isJson) {
            out.println(Tools.formatPrettyJson(this.createJsonReport(engines, diagnostics)));
        } else {
            for (Diagnostic diagnostic : diagnostics) {
                out.print(diagnostic.error().toStdOutString(source, !diagnostic.isError()));
            }
            out.println(this.summarize(diagnostics));
            out.flush();
        }

        return diagnostics.stream().anyMatch(Diagnostic::isError) ? 1 : 0;
    }

    /** Returns a single line stating whether the script is valid, as the diagnostics alone can be empty. */
    private String summarize(List<Diagnostic> diagnostics) {
        long errorCount = diagnostics.stream().filter(Diagnostic::isError).count();
        long warningCount = diagnostics.size() - errorCount;

        return (errorCount == 0 ? "valid: " : "invalid: ")
                + count(errorCount, "error")
                + ", "
                + count(warningCount, "warning");
    }

    private static String count(long count, String noun) {
        return count + " " + noun + (count == 1 ? "" : "s");
    }

    /**
     * Returns the engine specification given by an {@code --engine} argument. An argument ending
     * in {@code .json} is read as a local specification file; anything else is looked up in the
     * central repository.
     */
    private EngineSpecificationSchema loadEngine(String argument) throws IOException {
        try {
            if (argument.endsWith(".json")) {
                try (InputStream input = Files.newInputStream(Path.of(argument))) {
                    return SchemaVersions.readDocument(
                            input,
                            EngineSpecificationSchema.class,
                            SchemaVersions.ENGINE_SPECIFICATION,
                            "engine specification '" + argument + "'");
                }
            }

            PhyloSpecRepository repository = PhyloSpecRepository.loadCentral();
            return repository
                    .findEngine(argument)
                    .orElseThrow(() -> new IOException("Available engines: "
                            + repository.getLatestEngines().stream()
                                    .map(this::getReference)
                                    .collect(Collectors.joining(", "))));
        } catch (IOException e) {
            throw new IOException("Could not load the engine " + argument + ". " + e.getMessage(), e);
        }
    }

    /** Runs the parser and type checker on the script, using the folder of the file as workspace. */
    private List<Diagnostic> checkScript(String source, List<EngineSpecificationSchema> engines) throws IOException {
        Workspace workspace = new Workspace();
        Path folder = this.file.toAbsolutePath().getParent();
        if (folder != null) workspace.FOLDERS.add(folder);

        ComponentResolver resolver = new ComponentResolver(PhyloSpecRepository.loadLatestComponentLibraries());
        return new Validator(resolver, workspace, engines).validate(source).diagnostics();
    }

    private ObjectNode createJsonReport(List<EngineSpecificationSchema> engines, List<Diagnostic> diagnostics) {
        long errorCount = diagnostics.stream().filter(Diagnostic::isError).count();

        ObjectNode report = Tools.JSON_MAPPER.createObjectNode();
        report.put("file", this.file.toString());
        ArrayNode engineNodes = report.putArray("engines");
        engines.forEach(engine -> engineNodes.add(this.getReference(engine)));
        report.put("valid", errorCount == 0);
        report.put("errorCount", errorCount);
        report.put("warningCount", diagnostics.size() - errorCount);
        report.set("diagnostics", Tools.JSON_MAPPER.valueToTree(diagnostics));
        return report;
    }

    private String getReference(EngineSpecificationSchema engine) {
        return engine.getName() + "@" + engine.getEngineVersion();
    }
}
