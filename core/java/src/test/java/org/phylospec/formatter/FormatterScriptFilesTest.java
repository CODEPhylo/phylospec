package org.phylospec.formatter;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;
import org.phylospec.ast.AstPrinter;
import org.phylospec.ast.Stmt;
import org.phylospec.errors.Error;
import org.phylospec.lexer.Lexer;
import org.phylospec.parser.Parser;

/**
 * Formats every valid PhyloSpec script of the test suite and the examples, and checks that
 * the formatter is idempotent and keeps the meaning of the script.
 */
public class FormatterScriptFilesTest {

    private static final List<Path> ROOTS =
            List.of(Paths.get("src/test/java/org/phylospec"), Paths.get("../../examples"));

    @TestFactory
    public Iterable<DynamicTest> testFormatterOnAllScripts() throws IOException {
        List<DynamicTest> tests = new ArrayList<>();

        for (Path script : this.findScripts()) {
            String source = Files.readString(script, StandardCharsets.UTF_8);

            // scripts with syntax errors cannot be formatted
            if (this.parse(source) == null) continue;

            tests.add(DynamicTest.dynamicTest(script.toString(), () -> this.assertFormattingIsSound(source)));
        }

        return tests;
    }

    private void assertFormattingIsSound(String source) throws FormatterException {
        Formatter formatter = new Formatter();

        String firstPass = formatter.format(source);
        String secondPass = formatter.format(firstPass);
        assertEquals(firstPass, secondPass, "The formatter is not idempotent.");

        assertEquals(this.parse(source), this.parse(firstPass), "The formatter changed the AST.");

        for (String line : firstPass.split("\n")) {
            assertEquals(line.stripTrailing(), line, "The formatter left trailing whitespace.");
        }
    }

    /**
     * Returns the printed AST including the blocks of each statement, or null if there are
     * errors. Arguments like {@code tree=tree} are printed without their name, as the formatter
     * shortens them to {@code tree}.
     */
    private List<String> parse(String source) {
        List<Error> errors = new ArrayList<>();

        Lexer lexer = new Lexer(source);
        lexer.registerEventListener(errors::add);
        Parser parser = new Parser(lexer.scanTokens());
        parser.registerEventListener(errors::add);
        List<Stmt> statements = parser.parse();

        if (!errors.isEmpty()) return null;

        AstPrinter printer = new AstPrinter();
        return statements.stream()
                .map(statement -> statement.block + " " + statement.accept(printer))
                .map(printed -> printed.replaceAll("\\(AA (\\w+) \\1\\)", "(AA null $1)"))
                .toList();
    }

    private List<Path> findScripts() throws IOException {
        List<Path> scripts = new ArrayList<>();

        for (Path root : ROOTS) {
            try (Stream<Path> paths = Files.walk(root)) {
                paths.filter(Files::isRegularFile)
                        .filter(path -> path.getFileName().toString().endsWith(".phylospec"))
                        .forEach(scripts::add);
            }
        }

        scripts.sort(Comparator.comparing(Path::toString));
        return scripts;
    }
}
