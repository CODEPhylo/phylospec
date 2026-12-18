package org.phylospec.tools;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.phylospec.ast.Stmt;
import org.phylospec.converters.JSONConverter;
import org.phylospec.lexer.Lexer;
import org.phylospec.parser.Parser;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;
import picocli.CommandLine.ScopeType;
import picocli.CommandLine.Spec;

/**
 * The entry point of the command line tools revolving around .phylospec files. Run it with
 * {@code --help} to list the available tools.
 *
 * <p>The tools exit with 2 if they are used incorrectly or if a file cannot be read.
 */
@Command(
        name = "phylospec-tools",
        description = "Tools to work with PhyloSpec scripts and component libraries.",
        footer = "%nNew to PhyloSpec? Run `guide`.",
        subcommands = {ValidateTool.class, FormatTool.class, ComponentTools.Find.class, ComponentTools.Describe.class})
public class Tools {
    static final ObjectMapper JSON_MAPPER = new ObjectMapper();
    static final String SCRIPT_DESCRIPTION = "The script to read, or - to read it from stdin.";

    @Spec
    private CommandSpec spec;

    @Option(
            names = {"-h", "--help"},
            usageHelp = true,
            scope = ScopeType.INHERIT,
            description = "Show this help message and exit.")
    private boolean isHelpRequested;

    public static void main(String[] args) {
        System.exit(createCommandLine().execute(args));
    }

    static CommandLine createCommandLine() {
        return new CommandLine(new Tools())
                .setCaseInsensitiveEnumValuesAllowed(true)
                .setExecutionExceptionHandler(Tools::handleException);
    }

    /** Reports unreadable files without a stack trace. All other exceptions are unexpected. */
    private static int handleException(
            Exception exception, CommandLine commandLine, CommandLine.ParseResult parseResult) throws Exception {
        if (!(exception instanceof IOException)) throw exception;

        commandLine.getErr().println(exception.getMessage());
        return CommandLine.ExitCode.USAGE;
    }

    @Command(
            name = "guide",
            description = "Prints instructions for agents and the reference of the modeling language as Markdown.")
    void printGuide() throws IOException {
        for (String resource : List.of("/agent-guide.md", "/language.md")) {
            try (InputStream guide = Tools.class.getResourceAsStream(resource)) {
                this.spec.commandLine().getOut().println(new String(guide.readAllBytes(), StandardCharsets.UTF_8));
            }
        }
    }

    @Command(name = "to-json", description = "Converts a script into JSON.")
    void convertToJson(@Parameters(paramLabel = "file.phylospec", description = SCRIPT_DESCRIPTION) Path file)
            throws IOException, JSONConverter.JsonConversionError {
        String source = readPhyloSpecSource(file);
        List<Stmt> statements = new Parser(new Lexer(source).scanTokens()).parse();
        this.spec.commandLine().getOut().println(JSONConverter.convertToJSON(statements, source));
    }

    /* helpers shared by the tools */

    /** Reads the script from the given file, or from stdin if the file is {@code -}. */
    static String readPhyloSpecSource(Path file) throws IOException {
        try {
            byte[] source = file.toString().equals("-") ? System.in.readAllBytes() : Files.readAllBytes(file);
            return new String(source, Charset.defaultCharset());
        } catch (IOException e) {
            throw new IOException("Could not read " + file + ": " + e.getMessage(), e);
        }
    }

    static String formatPrettyJson(JsonNode node) {
        try {
            return JSON_MAPPER.writerWithDefaultPrettyPrinter().writeValueAsString(node);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Could not serialise the report.", e);
        }
    }
}
