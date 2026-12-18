package org.phylospec.lexer;

import static org.junit.jupiter.api.Assertions.*;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;
import org.phylospec.FuzzingUtils;
import org.phylospec.errors.Error;
import org.phylospec.errors.ErrorEventListener;

public class LexerTest {

    @Test
    public void testSingleCharacterTokens() {
        String source = "(),.-+/*=!~@==!=<>>=<=[]use for";

        Lexer lexer = new Lexer(source);
        List<Token> tokens = lexer.scanTokens();

        assertEquals(new Token(TokenType.LEFT_PAREN, "(", null, 1, 0, 1), tokens.get(0));
        assertEquals(new Token(TokenType.RIGHT_PAREN, ")", null, 1, 1, 2), tokens.get(1));
        assertEquals(new Token(TokenType.COMMA, ",", null, 1, 2, 3), tokens.get(2));
        assertEquals(new Token(TokenType.DOT, ".", null, 1, 3, 4), tokens.get(3));
        assertEquals(new Token(TokenType.MINUS, "-", null, 1, 4, 5), tokens.get(4));
        assertEquals(new Token(TokenType.PLUS, "+", null, 1, 5, 6), tokens.get(5));
        assertEquals(new Token(TokenType.SLASH, "/", null, 1, 6, 7), tokens.get(6));
        assertEquals(new Token(TokenType.STAR, "*", null, 1, 7, 8), tokens.get(7));
        assertEquals(new Token(TokenType.EQUAL, "=", null, 1, 8, 9), tokens.get(8));
        assertEquals(new Token(TokenType.BANG, "!", null, 1, 9, 10), tokens.get(9));
        assertEquals(new Token(TokenType.TILDE, "~", null, 1, 10, 11), tokens.get(10));
        assertEquals(new Token(TokenType.AT, "@", null, 1, 11, 12), tokens.get(11));
        assertEquals(new Token(TokenType.EQUAL_EQUAL, "==", null, 1, 12, 14), tokens.get(12));
        assertEquals(new Token(TokenType.BANG_EQUAL, "!=", null, 1, 14, 16), tokens.get(13));
        assertEquals(new Token(TokenType.LESS, "<", null, 1, 16, 17), tokens.get(14));
        assertEquals(new Token(TokenType.GREATER, ">", null, 1, 17, 18), tokens.get(15));
        assertEquals(new Token(TokenType.GREATER_EQUAL, ">=", null, 1, 18, 20), tokens.get(16));
        assertEquals(new Token(TokenType.LESS_EQUAL, "<=", null, 1, 20, 22), tokens.get(17));
        assertEquals(new Token(TokenType.LEFT_SQUARE_BRACKET, "[", null, 1, 22, 23), tokens.get(18));
        assertEquals(new Token(TokenType.RIGHT_SQUARE_BRACKET, "]", null, 1, 23, 24), tokens.get(19));
        assertEquals(new Token(TokenType.IMPORT, "use", null, 1, 24, 27), tokens.get(20));
        assertEquals(new Token(TokenType.FOR, "for", null, 1, 28, 31), tokens.get(21));
        assertEquals(new Token(TokenType.EOF, "", null, 1, 31, 31), tokens.get(22));

        assertEquals(tokens.size(), 23);
    }

    @Test
    public void unicodeIdentifiersHaveUtf16Ranges() {
        List<String> names = List.of("π", "κ", "μ", "θ", "κ2", "mean_μ", "_θ", "α٢", "人口", "e\u0301", "𝛼");
        String source = String.join(" ", names);
        List<Error> errors = new ArrayList<>();
        Lexer lexer = new Lexer(source);
        lexer.registerEventListener(errors::add);
        List<Token> tokens = lexer.scanTokens();

        assertTrue(errors.isEmpty(), errors.toString());
        int offset = 0;
        for (int i = 0; i < names.size(); i++) {
            String name = names.get(i);
            String lexeme = Normalizer.normalize(name, Normalizer.Form.NFC);
            assertEquals(
                    new Token(TokenType.IDENTIFIER, lexeme, null, 1, offset, offset + name.length()), tokens.get(i));
            offset += name.length() + 1;
        }
        assertEquals(new Token(TokenType.EOF, "", null, 1, source.length(), source.length()), tokens.getLast());
        assertEquals(names.size() + 1, tokens.size());
    }

    @Test
    public void supplementaryLettersWorkInsideNamesAndInterpolationAcrossLines() {
        String source = "a𝛼2+(θ)\nString s = \"${a𝛼2}\"\nκ";
        List<Error> errors = new ArrayList<>();
        Lexer lexer = new Lexer(source);
        lexer.registerEventListener(errors::add);
        List<Token> names = lexer.scanTokens().stream()
                .filter(token -> token.type == TokenType.IDENTIFIER)
                .toList();
        assertTrue(errors.isEmpty(), errors.toString());
        assertEquals(
                List.of(
                        new Token(TokenType.IDENTIFIER, "a𝛼2", null, 1, 0, 4),
                        new Token(TokenType.IDENTIFIER, "θ", null, 1, 6, 7),
                        new Token(TokenType.IDENTIFIER, "String", null, 2, 0, 6),
                        new Token(TokenType.IDENTIFIER, "s", null, 2, 7, 8),
                        new Token(TokenType.IDENTIFIER, "a𝛼2", null, 2, 14, 18),
                        new Token(TokenType.IDENTIFIER, "κ", null, 3, 0, 1)),
                names);
    }

    @Test
    public void unicodeNamesDoNotSplitAtKeywordPrefixes() {
        Lexer lexer = new Lexer("forθ trueπ observedα observed as");
        List<Error> errors = new ArrayList<>();
        lexer.registerEventListener(errors::add);
        List<Token> tokens = lexer.scanTokens();

        assertTrue(errors.isEmpty());
        assertEquals(
                List.of("forθ", "trueπ", "observedα"),
                tokens.subList(0, 3).stream().map(token -> token.lexeme).toList());
        assertTrue(tokens.subList(0, 3).stream().allMatch(token -> token.type == TokenType.IDENTIFIER));
        assertEquals(TokenType.OBSERVED_AS, tokens.get(3).type);
    }

    @Test
    public void identifiersAreNormalizedToNfc() {
        // a decomposed "é" and the angstrom sign both have a different canonical (NFC) spelling
        String source = "e\u0301 \u212B \u00E9";
        List<Error> errors = new ArrayList<>();
        Lexer lexer = new Lexer(source);
        lexer.registerEventListener(errors::add);
        List<Token> tokens = lexer.scanTokens();

        assertTrue(errors.isEmpty(), errors.toString());
        assertEquals(new Token(TokenType.IDENTIFIER, "\u00E9", null, 1, 0, 2), tokens.get(0));
        assertEquals(new Token(TokenType.IDENTIFIER, "\u00C5", null, 1, 3, 4), tokens.get(1));
        assertEquals(new Token(TokenType.IDENTIFIER, "\u00E9", null, 1, 5, 6), tokens.get(2));
    }

    @Test
    public void compatibilityCharactersAreNotNormalized() {
        // NFC keeps the micro sign and the mathematical alpha apart from the greek letters
        List<Token> tokens = new Lexer("\u00B5 \u03BC \uD835\uDEFC").scanTokens();
        assertEquals(
                List.of("\u00B5", "\u03BC", "\uD835\uDEFC"),
                tokens.subList(0, 3).stream().map(token -> token.lexeme).toList());
    }

    @Test
    public void interpolatedNamesAreNormalizedButStringsAreNot() {
        List<Token> tokens = new Lexer("\"e\u0301 ${e\u0301}\"").scanTokens();

        assertEquals(TokenType.STRING_PART, tokens.get(0).type);
        assertEquals("e\u0301 ", tokens.get(0).literal);
        assertEquals(new Token(TokenType.IDENTIFIER, "\u00E9", null, 1, 6, 8), tokens.get(1));
    }

    @Test
    public void observedKeywordsRequireAUnicodeWordBoundary() {
        Lexer lexer = new Lexer("observed asκ observed asymptotic observed betweenness");
        List<Error> errors = new ArrayList<>();
        lexer.registerEventListener(errors::add);
        List<Token> tokens = lexer.scanTokens();

        assertTrue(errors.isEmpty(), errors.toString());
        assertEquals(
                List.of("observed", "asκ", "observed", "asymptotic", "observed", "betweenness"),
                tokens.subList(0, 6).stream().map(token -> token.lexeme).toList());
        assertTrue(tokens.subList(0, 6).stream().allMatch(token -> token.type == TokenType.IDENTIFIER));
    }

    @Test
    public void observedKeywordsAreSeparatedBySpaceOrTabOnly() {
        List<Token> tokens = new Lexer("observed\tas observed\tbetween").scanTokens();
        assertEquals(new Token(TokenType.OBSERVED_AS, "observed\tas", null, 1, 0, 11), tokens.get(0));
        assertEquals(new Token(TokenType.OBSERVED_BETWEEN, "observed\tbetween", null, 1, 12, 28), tokens.get(1));

        List<Error> errors = new ArrayList<>();
        Lexer lexer = new Lexer("observed\u00A0as");
        lexer.registerEventListener(errors::add);
        tokens = lexer.scanTokens();

        assertEquals(new Token(TokenType.IDENTIFIER, "observed", null, 1, 0, 8), tokens.get(0));
        assertEquals(1, errors.size());
        assertEquals(new Range(1, 8, 9), errors.getFirst().range());
    }

    @Test
    public void leadingByteOrderMarkIsIgnored() {
        List<Error> errors = new ArrayList<>();
        Lexer lexer = new Lexer("\uFEFFReal κ\n\uFEFF");
        lexer.registerEventListener(errors::add);
        List<Token> tokens = lexer.scanTokens();

        // the byte order mark still counts as a column, so the ranges index into the given source
        assertEquals(new Token(TokenType.IDENTIFIER, "Real", null, 1, 1, 5), tokens.get(0));
        assertEquals(new Token(TokenType.IDENTIFIER, "κ", null, 1, 6, 7), tokens.get(1));

        // only the leading byte order mark is skipped
        assertEquals(1, errors.size());
        assertEquals(new Range(2, 0, 1), errors.getFirst().range());
    }

    @Test
    public void errorsAfterAByteOrderMarkHaveSourceColumns() {
        List<Error> errors = new ArrayList<>();
        Lexer lexer = new Lexer("\uFEFFReal x = ?");
        lexer.registerEventListener(errors::add);
        lexer.scanTokens();

        assertEquals(1, errors.size());
        assertEquals(new Range(1, 10, 11), errors.getFirst().range());
    }

    @Test
    public void invisibleCharactersAreNotSilentlyAcceptedInsideIdentifiers() {
        for (String character : List.of("\u0000", "\u200B", "\u200D", "\uFEFF")) {
            List<Error> errors = new ArrayList<>();
            Lexer lexer = new Lexer("α" + character + "β");
            lexer.registerEventListener(errors::add);
            List<Token> tokens = lexer.scanTokens();
            assertEquals(1, errors.size());
            assertEquals(new Range(1, 1, 2), errors.getFirst().range());
            assertEquals(
                    List.of("α", "β"),
                    tokens.stream()
                            .filter(token -> token.type == TokenType.IDENTIFIER)
                            .map(token -> token.lexeme)
                            .toList());
        }
    }

    @Test
    public void unsupportedSupplementarySymbolProducesOneErrorAndKeepsFollowingOffsets() {
        List<Error> errors = new ArrayList<>();
        Lexer lexer = new Lexer("🙂 π");
        lexer.registerEventListener(errors::add);
        List<Token> tokens = lexer.scanTokens();

        assertEquals(1, errors.size());
        assertEquals("'🙂' is not an allowed character.", errors.getFirst().description());
        assertEquals(new Range(1, 0, 2), errors.getFirst().range());
        assertEquals(new Token(TokenType.IDENTIFIER, "π", null, 1, 3, 4), tokens.getFirst());
    }

    @Test
    public void unicodeIdentifierSupportDoesNotChangeNumberLiterals() {
        List<Error> errors = new ArrayList<>();
        Lexer lexer = new Lexer("12.5 ٢ \u0301");
        lexer.registerEventListener(errors::add);
        List<Token> tokens = lexer.scanTokens();

        assertEquals(new Token(TokenType.FLOAT, "12.5", 12.5, 1, 0, 4), tokens.getFirst());
        assertEquals(2, errors.size());
        assertEquals("'٢' is not an allowed character.", errors.get(0).description());
        assertEquals("'\u0301' is not an allowed character.", errors.get(1).description());
    }

    @Test
    public void testNumberLiterals() {
        String source = "10.5\n10234453\n+50\n-5";

        Lexer lexer = new Lexer(source);
        List<Token> tokens = lexer.scanTokens();

        assertEquals(new Token(TokenType.FLOAT, "10.5", 10.5, 1, 0, 4), tokens.get(0));
        assertEquals(new Token(TokenType.EOL, "\n", null, 1, 4, 5), tokens.get(1));
        assertEquals(new Token(TokenType.INT, "10234453", 10234453, 2, 0, 8), tokens.get(2));
        assertEquals(new Token(TokenType.EOL, "\n", null, 2, 8, 9), tokens.get(3));
        assertEquals(new Token(TokenType.PLUS, "+", null, 3, 0, 1), tokens.get(4));
        assertEquals(new Token(TokenType.INT, "50", 50, 3, 1, 3), tokens.get(5));
        assertEquals(new Token(TokenType.EOL, "\n", null, 3, 3, 4), tokens.get(6));
        assertEquals(new Token(TokenType.MINUS, "-", null, 4, 0, 1), tokens.get(7));
        assertEquals(new Token(TokenType.INT, "5", 5, 4, 1, 2), tokens.get(8));
        assertEquals(new Token(TokenType.EOF, "", null, 4, 2, 2), tokens.get(9));

        assertEquals(tokens.size(), 10);
    }

    @Test
    public void testScientificNumberLiterals() {
        String source = "1e-10 3.0e-4 2E+3 1e5 1.5e3Ma";

        List<Error> errors = new ArrayList<>();
        Lexer lexer = new Lexer(source);
        lexer.registerEventListener(errors::add);
        List<Token> tokens = lexer.scanTokens();

        assertEquals(0, errors.size());
        assertEquals(new Token(TokenType.FLOAT, "1e-10", 1e-10, 1, 0, 5), tokens.get(0));
        assertEquals(new Token(TokenType.FLOAT, "3.0e-4", 3.0e-4, 1, 6, 12), tokens.get(1));
        assertEquals(new Token(TokenType.FLOAT, "2E+3", 2000.0, 1, 13, 17), tokens.get(2));
        assertEquals(new Token(TokenType.FLOAT, "1e5", 100000.0, 1, 18, 21), tokens.get(3));
        assertEquals(new Token(TokenType.FLOAT, "1.5e3", 1500.0, 1, 22, 27), tokens.get(4));
        assertEquals(new Token(TokenType.IDENTIFIER, "Ma", null, 1, 27, 29), tokens.get(5));
        assertEquals(TokenType.EOF, tokens.get(6).type);
    }

    @Test
    public void testIncompleteExponentIsNotPartOfNumber() {
        String source = "2e 2e-";

        Lexer lexer = new Lexer(source);
        List<Token> tokens = lexer.scanTokens();

        assertEquals(new Token(TokenType.INT, "2", 2, 1, 0, 1), tokens.get(0));
        assertEquals(new Token(TokenType.IDENTIFIER, "e", null, 1, 1, 2), tokens.get(1));
        assertEquals(new Token(TokenType.INT, "2", 2, 1, 3, 4), tokens.get(2));
        assertEquals(new Token(TokenType.IDENTIFIER, "e", null, 1, 4, 5), tokens.get(3));
        assertEquals(new Token(TokenType.MINUS, "-", null, 1, 5, 6), tokens.get(4));
        assertEquals(TokenType.EOF, tokens.get(5).type);
    }

    @Test
    public void testNumberLiteralsWithUnderscores() {
        String source = "100_000 100_000.2345 1_0e1_0 1_000.000_1";

        List<Error> errors = new ArrayList<>();
        Lexer lexer = new Lexer(source);
        lexer.registerEventListener(errors::add);
        List<Token> tokens = lexer.scanTokens();

        assertEquals(0, errors.size());
        assertEquals(new Token(TokenType.INT, "100_000", 100000, 1, 0, 7), tokens.get(0));
        assertEquals(new Token(TokenType.FLOAT, "100_000.2345", 100000.2345, 1, 8, 20), tokens.get(1));
        assertEquals(new Token(TokenType.FLOAT, "1_0e1_0", 10e10, 1, 21, 28), tokens.get(2));
        assertEquals(new Token(TokenType.FLOAT, "1_000.000_1", 1000.0001, 1, 29, 40), tokens.get(3));
        assertEquals(TokenType.EOF, tokens.get(4).type);
    }

    @Test
    public void testMisplacedUnderscoresInNumberLiterals() {
        for (String source : List.of("100_", "1__0", "1e_5", "1_.5", "1.5_e3")) {
            List<Error> errors = new ArrayList<>();
            Lexer lexer = new Lexer(source);
            lexer.registerEventListener(errors::add);
            List<Token> tokens = lexer.scanTokens();

            assertEquals(1, errors.size(), source);
            assertEquals(
                    "'" + source + "' is not a valid number.", errors.getFirst().description());
            assertEquals(
                    "Underscores can only be placed between digits.",
                    errors.getFirst().hint());
            assertEquals(new Range(1, 0, source.length()), errors.getFirst().range());
            assertEquals(
                    List.of(TokenType.EOF), tokens.stream().map(t -> t.type).toList(), source);
        }
    }

    @Test
    public void testTooLargeScientificNumberLiteral() {
        List<Error> errors = new ArrayList<>();
        Lexer lexer = new Lexer("1e999");
        lexer.registerEventListener(errors::add);
        lexer.scanTokens();

        assertEquals(1, errors.size());
        assertEquals("'1e999' is not a valid number.", errors.getFirst().description());
        assertEquals("Try a smaller number.", errors.getFirst().hint());
    }

    @Test
    public void testTooSmallScientificNumberLiteral() {
        for (String source : List.of("1e-999", "0.000_1e-400")) {
            List<Error> errors = new ArrayList<>();
            Lexer lexer = new Lexer(source);
            lexer.registerEventListener(errors::add);
            List<Token> tokens = lexer.scanTokens();

            assertEquals(1, errors.size(), source);
            assertEquals(
                    "'" + source + "' is too close to zero to be represented.",
                    errors.getFirst().description());
            assertEquals("Try a larger number.", errors.getFirst().hint());
            assertEquals(
                    List.of(TokenType.EOF), tokens.stream().map(t -> t.type).toList(), source);
        }
    }

    @Test
    public void testZeroNumberLiterals() {
        String source = "0.0 0e5 0.0e-999";

        List<Error> errors = new ArrayList<>();
        Lexer lexer = new Lexer(source);
        lexer.registerEventListener(errors::add);
        List<Token> tokens = lexer.scanTokens();

        assertEquals(0, errors.size());
        assertEquals(new Token(TokenType.FLOAT, "0.0", 0.0, 1, 0, 3), tokens.get(0));
        assertEquals(new Token(TokenType.FLOAT, "0e5", 0.0, 1, 4, 7), tokens.get(1));
        assertEquals(new Token(TokenType.FLOAT, "0.0e-999", 0.0, 1, 8, 16), tokens.get(2));
        assertEquals(TokenType.EOF, tokens.get(3).type);
    }

    @Test
    public void testCommentsAreReportedSeparately() {
        String source = "// first\r\nReal x = 10 // second  \n  //third";

        Lexer lexer = new Lexer(source);
        List<Token> tokens = lexer.scanTokens();

        assertTrue(tokens.stream().noneMatch(token -> token.type == TokenType.COMMENT));
        assertEquals(
                List.of(
                        new Token(TokenType.COMMENT, "// first", " first", 1, 0, 8),
                        new Token(TokenType.COMMENT, "// second", " second", 2, 12, 21),
                        new Token(TokenType.COMMENT, "//third", "third", 3, 2, 9)),
                lexer.getComments());
    }

    @Test
    public void testStringLiterals() {
        String source = "\"Hallo this is a string\"\n\"This is a\nmultiline\r\nstring\"";

        Lexer lexer = new Lexer(source);
        List<Token> tokens = lexer.scanTokens();

        assertEquals(
                new Token(TokenType.STRING_END, "\"Hallo this is a string\"", "Hallo this is a string", 1, 0, 24),
                tokens.get(0));
        assertEquals(new Token(TokenType.EOL, "\n", null, 1, 24, 25), tokens.get(1));
        assertEquals(
                new Token(
                        TokenType.STRING_END,
                        "\"This is a\nmultiline\r\nstring\"",
                        "This is a\nmultiline\r\nstring",
                        new Range(2, 4, 0, 7)),
                tokens.get(2));
        assertEquals(new Token(TokenType.EOF, "", null, 4, 7, 7), tokens.get(3));

        assertEquals(tokens.size(), 4);
    }

    @Test
    public void testStringInterpolation() {
        String source =
                "\"Hallo this is a ${interpolated} very ${cool} ${string}\"\n\"Hallo this is not a \\${interpolated} string\"";

        Lexer lexer = new Lexer(source);
        List<Token> tokens = lexer.scanTokens();

        assertEquals(
                new Token(TokenType.STRING_PART, "\"Hallo this is a ", "Hallo this is a ", 1, 0, 17), tokens.get(0));
        assertEquals(new Token(TokenType.IDENTIFIER, "interpolated", null, 1, 19, 31), tokens.get(1));
        assertEquals(new Token(TokenType.STRING_PART, " very ", " very ", 1, 32, 38), tokens.get(2));
        assertEquals(new Token(TokenType.IDENTIFIER, "cool", null, 1, 40, 44), tokens.get(3));
        assertEquals(new Token(TokenType.STRING_PART, " ", " ", 1, 45, 46), tokens.get(4));
        assertEquals(new Token(TokenType.IDENTIFIER, "string", null, 1, 48, 54), tokens.get(5));
        assertEquals(new Token(TokenType.STRING_END, "\"", "", 1, 55, 56), tokens.get(6));
        assertEquals(new Token(TokenType.EOL, "\n", null, 1, 56, 57), tokens.get(7));
        assertEquals(
                new Token(
                        TokenType.STRING_END,
                        "\"Hallo this is not a \\${interpolated} string\"",
                        "Hallo this is not a \\${interpolated} string",
                        new Range(2, 0, 45)),
                tokens.get(8));
        assertEquals(new Token(TokenType.EOF, "", null, 2, 45, 45), tokens.get(9));

        assertEquals(tokens.size(), 10);
    }

    @Test
    public void testKeywords() {
        String source = "true false for";

        Lexer lexer = new Lexer(source);
        List<Token> tokens = lexer.scanTokens();

        assertEquals(new Token(TokenType.TRUE, "true", null, 1, 0, 4), tokens.get(0));
        assertEquals(new Token(TokenType.FALSE, "false", null, 1, 5, 10), tokens.get(1));
        assertEquals(new Token(TokenType.FOR, "for", null, 1, 11, 14), tokens.get(2));
        assertEquals(new Token(TokenType.EOF, "", null, 1, 14, 14), tokens.get(3));

        assertEquals(tokens.size(), 4);
    }

    @Test
    public void testMisc() {
        String source = "(),.-+/*=!~\ntrue\rfalse\r\n\"Hallo\"10\n\r\n10.5  // this is some comment\nsomeFun()";

        Lexer lexer = new Lexer(source);
        List<Token> tokens = lexer.scanTokens();

        // 1st line: (),.-+/*!=~
        assertEquals(new Token(TokenType.LEFT_PAREN, "(", null, 1, 0, 1), tokens.get(0));
        assertEquals(new Token(TokenType.RIGHT_PAREN, ")", null, 1, 1, 2), tokens.get(1));
        assertEquals(new Token(TokenType.COMMA, ",", null, 1, 2, 3), tokens.get(2));
        assertEquals(new Token(TokenType.DOT, ".", null, 1, 3, 4), tokens.get(3));
        assertEquals(new Token(TokenType.MINUS, "-", null, 1, 4, 5), tokens.get(4));
        assertEquals(new Token(TokenType.PLUS, "+", null, 1, 5, 6), tokens.get(5));
        assertEquals(new Token(TokenType.SLASH, "/", null, 1, 6, 7), tokens.get(6));
        assertEquals(new Token(TokenType.STAR, "*", null, 1, 7, 8), tokens.get(7));
        assertEquals(new Token(TokenType.EQUAL, "=", null, 1, 8, 9), tokens.get(8));
        assertEquals(new Token(TokenType.BANG, "!", null, 1, 9, 10), tokens.get(9));
        assertEquals(new Token(TokenType.TILDE, "~", null, 1, 10, 11), tokens.get(10));
        assertEquals(new Token(TokenType.EOL, "\n", null, 1, 11, 12), tokens.get(11));

        // 2nd line: true
        assertEquals(new Token(TokenType.TRUE, "true", null, 2, 0, 4), tokens.get(12));
        assertEquals(new Token(TokenType.EOL, "\r", null, 2, 4, 5), tokens.get(13));

        // 3rd line: false
        assertEquals(new Token(TokenType.FALSE, "false", null, 3, 0, 5), tokens.get(14));
        assertEquals(new Token(TokenType.EOL, "\r\n", null, 3, 5, 7), tokens.get(15));

        // 4th line: "Hallo" 10
        assertEquals(new Token(TokenType.STRING_END, "\"Hallo\"", "Hallo", 4, 0, 7), tokens.get(16));
        assertEquals(new Token(TokenType.INT, "10", 10, 4, 7, 9), tokens.get(17));
        assertEquals(new Token(TokenType.EOL, "\n", null, 4, 9, 10), tokens.get(18));

        // 5th line: <empty>
        assertEquals(new Token(TokenType.EOL, "\r\n", null, 5, 0, 2), tokens.get(19));

        // 6th line: 10.5  // this is some comment
        assertEquals(new Token(TokenType.FLOAT, "10.5", 10.5, 6, 0, 4), tokens.get(20));
        assertEquals(new Token(TokenType.EOL, "\n", null, 6, 29, 30), tokens.get(21));

        // 7th line: someFun()
        assertEquals(new Token(TokenType.IDENTIFIER, "someFun", null, 7, 0, 7), tokens.get(22));
        assertEquals(new Token(TokenType.LEFT_PAREN, "(", null, 7, 7, 8), tokens.get(23));
        assertEquals(new Token(TokenType.RIGHT_PAREN, ")", null, 7, 8, 9), tokens.get(24));

        // EOF
        assertEquals(new Token(TokenType.EOF, "", null, 7, 9, 9), tokens.get(25));

        assertEquals(tokens.size(), 26);
    }

    @Test
    public void testErrors() {
        String source =
                "()£Hallo 1324523564356345892013245235643563458920 -5643563458920.4523564356345892045235643563458920 \"khkh";

        List<Error> errors = new ArrayList<>();
        ErrorEventListener listener = errors::add;

        Lexer lexer = new Lexer(source);
        lexer.registerEventListener(listener);
        lexer.scanTokens();

        assertEquals(3, errors.size());

        assertEquals("(line 1 2:3)", errors.get(0).range().toString());
        assertEquals("'£' is not an allowed character.", errors.get(0).description());
        assertEquals(
                "Use Unicode identifier characters or supported punctuation.",
                errors.get(0).hint());

        assertEquals("(line 1 9:49)", errors.get(1).range().toString());
        assertEquals(
                "'1324523564356345892013245235643563458920' is not a valid number.",
                errors.get(1).description());
        assertEquals("Try a smaller number.", errors.get(1).hint());

        assertEquals("(line 1 100:105)", errors.get(2).range().toString());
        assertEquals("A string must be terminated with an '\"'.", errors.get(2).description());
        assertEquals("Use quotation marks to end the string.", errors.get(2).hint());
    }

    @Test
    public void testMultiWordIdentifiers() {
        String source = "observed as true observed between";

        Lexer lexer = new Lexer(source);
        List<Token> tokens = lexer.scanTokens();

        assertEquals(new Token(TokenType.OBSERVED_AS, "observed as", null, 1, 0, 11), tokens.get(0));
        assertEquals(new Token(TokenType.TRUE, "true", null, 1, 12, 16), tokens.get(1));
        assertEquals(new Token(TokenType.OBSERVED_BETWEEN, "observed between", null, 1, 17, 33), tokens.get(2));
        assertEquals(new Token(TokenType.EOF, "", null, 1, 33, 33), tokens.get(3));

        assertEquals(4, tokens.size());
    }

    @Test
    public void testFuzz() {
        Random random = new Random(0);

        for (int i = 0; i < 10000; i++) {
            String input = generateFuzzInput(random, i);
            List<Token> tokens;

            try {
                tokens = new Lexer(input).scanTokens();
            } catch (Exception e) {
                fail("Lexer threw an exception on iteration " + i + " (input=" + repr(input) + "): " + e);
                return;
            }

            // invariant: result is never null or empty
            assertNotNull(tokens, "tokens must not be null (iter=" + i + ")");

            // invariant: last token is always EOF
            assertEquals(TokenType.EOF, tokens.get(tokens.size() - 1).type, "last token must be EOF (iter=" + i + ")");

            // invariant: all token ranges are internally consistent
            for (Token token : tokens) {
                assertTrue(token.range.startLine >= 1, "startLine must be >= 1 (iter=" + i + ", token=" + token + ")");
                assertTrue(token.range.start >= 0, "start must be >= 0 (iter=" + i + ", token=" + token + ")");
                assertTrue(
                        token.range.endLine >= token.range.startLine,
                        "end must be >= start (iter=" + i + ", token=" + token + ")");

                if (token.range.startLine == token.range.endLine) {
                    assertTrue(
                            token.range.end >= token.range.start,
                            "end must be >= start (iter=" + i + ", token=" + token + ")");
                }
            }
        }
    }

    // generates one fuzz input chosen from several strategies
    private String generateFuzzInput(Random r, int iteration) {
        // first few iterations cover deterministic edge cases
        switch (iteration) {
            case 0:
                return "";
            case 1:
                return " ";
            case 2:
                return "\n";
            case 3:
                return "\r\n";
            case 4:
                return "\"";
            case 5:
                return "\"unterminated";
            case 6:
                return "//";
            case 7:
                return "// comment only";
            case 8:
                return String.valueOf((char) 0);
            case 9:
                return "\t\t\t";
        }

        int strategy = r.nextInt(5);
        switch (strategy) {
            case 0:
                // random printable ASCII (32–126)
                return FuzzingUtils.randomString(r, r.nextInt(80) + 1, 32, 126);
            case 1:
                // full byte range including control characters
                return FuzzingUtils.randomString(r, r.nextInt(50) + 1, 0, 127);
            case 2:
                // digit-heavy input to exercise number parsing and overflow paths
                return FuzzingUtils.randomDigitHeavyString(r, r.nextInt(60) + 1);
            case 3:
                // mutated snippet of valid-looking PhyloSpec source
                return FuzzingUtils.mutate(r, FuzzingUtils.pickValidSnippet(r), r.nextInt(5) + 1);
            default:
                // very long random printable string
                return FuzzingUtils.randomString(r, r.nextInt(500) + 100, 32, 126);
        }
    }

    // returns a compact representation of a string for failure messages
    private String repr(String s) {
        if (s.length() > 60) return "\"" + s.substring(0, 60).replace("\n", "\\n") + "...\"";
        return "\"" + s.replace("\n", "\\n").replace("\r", "\\r") + "\"";
    }
}
