package org.phylospec.tools;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.phylospec.ast.Stmt;
import org.phylospec.components.ComponentResolver;
import org.phylospec.converters.JSONConverter;
import org.phylospec.converters.LPhyConverter;
import org.phylospec.converters.RevConverter;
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
        description = "Tools to work with PhyloSpec scripts.",
        subcommands = ValidateTool.class)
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
        return new CommandLine(new Tools()).setExecutionExceptionHandler(Tools::handleException);
    }

    /** Reports unreadable files without a stack trace. All other exceptions are unexpected. */
    private static int handleException(
            Exception exception, CommandLine commandLine, CommandLine.ParseResult parseResult) throws Exception {
        if (!(exception instanceof IOException)) throw exception;

        commandLine.getErr().println(exception.getMessage());
        return CommandLine.ExitCode.USAGE;
    }

    /* tools converting scripts */

    @Command(name = "to-json", description = "Converts a script into JSON.")
    void convertToJson(@Parameters(paramLabel = "file.phylospec", description = SCRIPT_DESCRIPTION) Path file)
            throws IOException, JSONConverter.JsonConversionError {
        String source = readPhyloSpecSource(file);
        this.print(JSONConverter.convertToJSON(this.parseStatements(source), source));
    }

    @Command(name = "to-rev", description = "Converts a script into a Rev script.")
    void convertToRev(@Parameters(paramLabel = "file.phylospec", description = SCRIPT_DESCRIPTION) Path file)
            throws IOException {
        List<Stmt> statements = this.parseStatements(readPhyloSpecSource(file));
        this.print(RevConverter.convertToRev(
                file.getFileName().toString(), statements, ComponentResolver.loadCoreComponentLibraries()));
    }

    @Command(name = "to-lphy", description = "Converts a script into an LPhy script.")
    void convertToLPhy(@Parameters(paramLabel = "file.phylospec", description = SCRIPT_DESCRIPTION) Path file)
            throws IOException {
        List<Stmt> statements = this.parseStatements(readPhyloSpecSource(file));
        this.print(LPhyConverter.convertToLPhy(statements, ComponentResolver.loadCoreComponentLibraries()));
    }

    private List<Stmt> parseStatements(String source) {
        return new Parser(new Lexer(source).scanTokens()).parse();
    }

    private void print(String text) {
        this.spec.commandLine().getOut().println(text);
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
