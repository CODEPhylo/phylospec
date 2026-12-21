package org.phylospec.formatter;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.phylospec.ast.Stmt;
import org.phylospec.errors.Error;
import org.phylospec.lexer.Lexer;
import org.phylospec.lexer.Range;
import org.phylospec.lexer.Token;
import org.phylospec.lexer.TokenType;
import org.phylospec.parser.Parser;

/**
 * Formats PhyloSpec scripts. Statements are put on a single line if they fit into the
 * maximum line width, otherwise they are broken up at their brackets. Statements in blocks
 * are indented, comments are kept next to the code they belong to, and single empty lines
 * between statements are preserved.
 *
 * <p>The formatter only changes whitespace, removes trailing commas, and shortens arguments
 * like {@code tree=tree} to {@code tree}. This is checked after every formatting.
 */
public class Formatter {

    public static final int DEFAULT_MAX_WIDTH = 60;
    public static final int INDENT_WIDTH = 4;

    private final int maxWidth;

    public Formatter() {
        this(DEFAULT_MAX_WIDTH);
    }

    public Formatter(int maxWidth) {
        this.maxWidth = maxWidth;
    }

    /**
     * Returns the formatted version of the given script.
     *
     * @throws FormatterException if the script contains syntax errors.
     */
    public String format(String source) throws FormatterException {
        List<Error> errors = new ArrayList<>();

        Lexer lexer = new Lexer(source);
        lexer.registerEventListener(errors::add);
        List<Token> tokens = lexer.scanTokens();

        Parser parser = new Parser(tokens);
        parser.registerEventListener(errors::add);
        List<Stmt> statements = parser.parse();

        if (!errors.isEmpty()) throw new FormatterException(errors);

        String formatted = this.formatScript(source, tokens, lexer.getComments(), statements);
        this.verifyOnlyWhitespaceChanged(tokens, lexer.getComments(), formatted);

        return formatted;
    }

    /* layout of the script */

    private enum ItemType {
        BLOCK_OPENING,
        BLOCK_CLOSING,
        STATEMENT,
        COMMENT
    }

    /** A part of the script which starts on its own line. */
    private record Item(ItemType type, Range range, String text, Stmt statement, List<Token> trailingComments) {
        Item(ItemType type, Range range, String text, Stmt statement) {
            this(type, range, text, statement, new ArrayList<>());
        }
    }

    private String formatScript(String source, List<Token> tokens, List<Token> comments, List<Stmt> statements) {
        SourceText sourceText = new SourceText(source);
        CommentAttacher commentAttacher = new CommentAttacher();

        List<Item> items = this.collectItems(tokens, comments, statements, commentAttacher);

        FormatVisitor formatVisitor = new FormatVisitor(commentAttacher, sourceText);
        DocPrinter docPrinter = new DocPrinter(this.maxWidth, INDENT_WIDTH);

        StringBuilder output = new StringBuilder();
        if (source.startsWith("\uFEFF")) output.append("\uFEFF");

        int indent = 0;
        Item previous = null;

        for (Item item : items) {
            if (item.type() == ItemType.BLOCK_CLOSING) indent -= INDENT_WIDTH;

            if (previous != null) {
                output.append("\n");
                if (this.isSeparatedByBlankLine(previous, item, sourceText)) output.append("\n");
            }

            output.append(" ".repeat(indent));

            if (item.type() == ItemType.STATEMENT) {
                Doc doc = formatVisitor.print(item.statement());
                output.append(docPrinter.print(doc, indent));
            } else {
                output.append(item.text());
            }

            for (Token comment : item.trailingComments()) {
                output.append(" ").append(comment.lexeme);
            }

            if (item.type() == ItemType.BLOCK_OPENING) indent += INDENT_WIDTH;
            previous = item;
        }

        if (previous != null) output.append("\n");

        return output.toString();
    }

    /**
     * Collects the block headers, block ends, statements, and comments in the order in which
     * they appear in the source. Comments within statements are attached to their AST nodes,
     * comments after other items become trailing comments of these items.
     */
    private List<Item> collectItems(
            List<Token> tokens, List<Token> comments, List<Stmt> statements, CommentAttacher commentAttacher) {
        List<Item> items = new ArrayList<>();

        for (int i = 0; i < tokens.size(); i++) {
            Token token = tokens.get(i);

            // all braces are part of block headers and block ends, as braces are not used anywhere else

            if (token.type == TokenType.LEFT_BRACE) {
                Token name = tokens.get(i - 1);
                items.add(new Item(
                        ItemType.BLOCK_OPENING, Range.combine(name.range, token.range), name.lexeme + " {", null));
            } else if (token.type == TokenType.RIGHT_BRACE) {
                items.add(new Item(ItemType.BLOCK_CLOSING, token.range, "}", null));
            }
        }

        for (Stmt statement : statements) {
            items.add(new Item(ItemType.STATEMENT, commentAttacher.getRange(statement), null, statement));
        }

        items.sort(Comparator.comparing(Item::range, Formatter::compareStarts));

        for (Token comment : comments) {
            this.placeComment(comment, items, commentAttacher);
        }

        return items;
    }

    private void placeComment(Token comment, List<Item> items, CommentAttacher commentAttacher) {
        Range commentRange = comment.range;

        for (int i = 0; i < items.size(); i++) {
            Item item = items.get(i);

            if (compareStarts(commentRange, item.range()) < 0) {
                // the comment lies before this item
                items.add(i, new Item(ItemType.COMMENT, commentRange, comment.lexeme, null));
                return;
            }

            boolean isWithinItem = commentRange.startLine < item.range().endLine
                    || commentRange.startLine == item.range().endLine && commentRange.start < item.range().end;

            if (item.type() == ItemType.STATEMENT && isWithinItem) {
                commentAttacher.attach(comment, item.statement());
                return;
            }

            boolean isNextItemAfterComment = i + 1 == items.size()
                    || compareStarts(commentRange, items.get(i + 1).range()) < 0;

            if (commentRange.startLine == item.range().endLine && isNextItemAfterComment) {
                item.trailingComments().add(comment);
                return;
            }
        }

        items.add(new Item(ItemType.COMMENT, commentRange, comment.lexeme, null));
    }

    /**
     * Checks if two consecutive items are separated by an empty line. Empty lines in the
     * source are kept (but at most one), except at the start and the end of blocks. Blocks are
     * always surrounded by empty lines, except if the block is preceded by a comment.
     */
    private boolean isSeparatedByBlankLine(Item previous, Item item, SourceText sourceText) {
        if (previous.type() == ItemType.BLOCK_OPENING) return false;
        if (item.type() == ItemType.BLOCK_CLOSING) return false;
        if (previous.type() == ItemType.BLOCK_CLOSING) return true;
        if (item.type() == ItemType.BLOCK_OPENING && previous.type() != ItemType.COMMENT) return true;

        return sourceText.hasBlankLineBetween(previous.range().endLine, item.range().startLine);
    }

    private static int compareStarts(Range first, Range second) {
        if (first.startLine != second.startLine) return Integer.compare(first.startLine, second.startLine);
        return Integer.compare(first.start, second.start);
    }

    /* verification */

    /**
     * Makes sure that the formatted script consists of the same tokens and comments as the
     * original one. Only line breaks, trailing commas, and repeated argument names may differ.
     */
    private void verifyOnlyWhitespaceChanged(
            List<Token> originalTokens, List<Token> originalComments, String formatted) {
        List<Error> errors = new ArrayList<>();

        Lexer lexer = new Lexer(formatted);
        lexer.registerEventListener(errors::add);
        List<Token> formattedTokens = lexer.scanTokens();

        Parser parser = new Parser(formattedTokens);
        parser.registerEventListener(errors::add);
        parser.parse();

        List<String> expectedTokens = this.getSignificantTokens(originalTokens);
        List<String> actualTokens = this.getSignificantTokens(formattedTokens);
        List<String> expectedComments =
                originalComments.stream().map(comment -> comment.lexeme).toList();
        List<String> actualComments =
                lexer.getComments().stream().map(comment -> comment.lexeme).toList();

        if (!errors.isEmpty() || !expectedTokens.equals(actualTokens) || !expectedComments.equals(actualComments)) {
            throw new IllegalStateException("The formatter would have changed the meaning of the script. "
                    + "Please report this as a bug in the PhyloSpec formatter.");
        }
    }

    /**
     * Returns the tokens which are not line breaks, trailing commas, or repeated argument
     * names.
     */
    private List<String> getSignificantTokens(List<Token> tokens) {
        List<Token> significantTokens = new ArrayList<>();

        for (int i = 0; i < tokens.size(); i++) {
            Token token = tokens.get(i);
            if (token.type == TokenType.EOL) continue;
            if (token.type == TokenType.COMMA && this.isFollowedByClosingBracket(tokens, i)) continue;
            significantTokens.add(token);
        }

        return this.removeRepeatedArgumentNames(significantTokens).stream()
                .map(token -> {
                    // these keywords consist of two words, which might be separated by a tab
                    boolean hasFixedLexeme =
                            token.type == TokenType.OBSERVED_AS || token.type == TokenType.OBSERVED_BETWEEN;
                    return hasFixedLexeme ? token.type.name() : token.type + " " + token.lexeme;
                })
                .toList();
    }

    private boolean isFollowedByClosingBracket(List<Token> tokens, int position) {
        for (int i = position + 1; i < tokens.size(); i++) {
            TokenType type = tokens.get(i).type;
            if (type == TokenType.EOL) continue;
            return type == TokenType.RIGHT_PAREN || type == TokenType.RIGHT_SQUARE_BRACKET;
        }
        return false;
    }

    /**
     * Removes the argument names of arguments like {@code tree=tree}, where a variable is
     * passed to an argument with the same name. These are equivalent to {@code tree}.
     */
    private List<Token> removeRepeatedArgumentNames(List<Token> tokens) {
        List<Token> result = new ArrayList<>();

        for (int i = 0; i < tokens.size(); i++) {
            Token token = tokens.get(i);

            boolean isArgumentStart = 0 < i
                    && (tokens.get(i - 1).type == TokenType.LEFT_PAREN || tokens.get(i - 1).type == TokenType.COMMA);
            boolean isRepeatedName = i + 3 < tokens.size()
                    && token.type == TokenType.IDENTIFIER
                    && tokens.get(i + 1).type == TokenType.EQUAL
                    && tokens.get(i + 2).type == TokenType.IDENTIFIER
                    && tokens.get(i + 2).lexeme.equals(token.lexeme)
                    && (tokens.get(i + 3).type == TokenType.COMMA || tokens.get(i + 3).type == TokenType.RIGHT_PAREN);

            if (isArgumentStart && isRepeatedName) {
                // skip the argument name and the equal sign
                i++;
                continue;
            }

            result.add(token);
        }

        return result;
    }
}
