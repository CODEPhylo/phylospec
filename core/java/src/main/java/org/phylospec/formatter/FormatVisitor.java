package org.phylospec.formatter;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import org.phylospec.ast.AstNode;
import org.phylospec.ast.AstType;
import org.phylospec.ast.AstVisitor;
import org.phylospec.ast.Expr;
import org.phylospec.ast.Stmt;
import org.phylospec.ast.Unit;
import org.phylospec.lexer.Range;
import org.phylospec.lexer.Token;
import org.phylospec.lexer.TokenType;

/**
 * Converts a statement into a {@link Doc} describing how it can be printed. Line breaks are
 * only allowed within brackets and after decorators, as everywhere else they would end the
 * statement. Comments attached by the {@link CommentAttacher} are printed next to their nodes.
 */
class FormatVisitor implements AstVisitor<Doc, Doc, Doc> {

    private final CommentAttacher commentAttacher;
    private final SourceText sourceText;

    /** The number of brackets around the node currently visited. */
    private int bracketDepth = 0;

    FormatVisitor(CommentAttacher commentAttacher, SourceText sourceText) {
        this.commentAttacher = commentAttacher;
        this.sourceText = sourceText;
    }

    /** Returns the document of the given node, including its comments. */
    Doc print(AstNode node) {
        return this.print(node, false);
    }

    /**
     * Returns the document of the given node, including its comments. Leading comments are
     * printed on their own lines if line breaks are allowed before the node.
     */
    private Doc print(AstNode node, boolean isAtLineStart) {
        Doc doc =
                switch (node) {
                    case Stmt stmt -> stmt.accept(this);
                    case Expr expr -> expr.accept(this);
                    case AstType type -> type.accept(this);
                    default -> throw new IllegalArgumentException("Unknown AST node " + node);
                };
        return this.attachComments(node, doc, isAtLineStart);
    }

    private Doc attachComments(AstNode node, Doc doc, boolean isAtLineStart) {
        CommentAttacher.NodeComments comments = this.commentAttacher.getComments(node);
        if (comments.leading.isEmpty() && comments.trailing.isEmpty()) return doc;

        List<Doc> parts = new ArrayList<>();
        for (Token comment : comments.leading) {
            if (isAtLineStart) {
                parts.add(Doc.text(comment.lexeme));
                parts.add(Doc.HARD_LINE);
            } else if (0 < this.bracketDepth) {
                // the comment has to start on its own line, as it would otherwise become a trailing comment
                parts.add(Doc.HARD_LINE);
                parts.add(Doc.text(comment.lexeme));
                parts.add(Doc.HARD_LINE);
            } else {
                // without a line break, the comment can only be moved to the end of the line
                parts.add(new Doc.LineSuffix(" " + comment.lexeme));
            }
        }

        parts.add(doc);

        for (Token comment : comments.trailing) {
            parts.add(new Doc.LineSuffix(" " + comment.lexeme));
        }

        return Doc.concat(parts);
    }

    /* statements */

    @Override
    public Doc visitAssignment(Stmt.Assignment stmt) {
        return this.printDefinition(stmt.type, stmt.name, " = ", stmt.expression);
    }

    @Override
    public Doc visitDraw(Stmt.Draw stmt) {
        return this.printDefinition(stmt.type, stmt.name, " ~ ", stmt.expression);
    }

    private Doc printDefinition(AstType type, String name, String operator, Expr expression) {
        return Doc.concat(this.print(type), Doc.text(" " + name + operator), this.print(expression));
    }

    @Override
    public Doc visitImport(Stmt.Import stmt) {
        return Doc.text("use " + String.join(".", stmt.namespace));
    }

    @Override
    public Doc visitIndexedStmt(Stmt.Indexed indexed) {
        String indices =
                indexed.indices.stream().map(index -> index.variableName).collect(Collectors.joining(", "));

        List<Doc> parts = new ArrayList<>();
        parts.add(this.printIndexedStatement(indexed.statement, "[" + indices + "]"));

        for (int i = 0; i < indexed.indices.size(); i++) {
            parts.add(Doc.text(" for " + indexed.indices.get(i).variableName + " in "));
            parts.add(this.print(indexed.ranges.get(i)));
        }

        return Doc.concat(parts);
    }

    /** Prints the statement of an indexed statement, where the indices follow the variable name. */
    private Doc printIndexedStatement(Stmt stmt, String indices) {
        Doc doc =
                switch (stmt) {
                    case Stmt.Assignment assignment ->
                        this.printDefinition(assignment.type, assignment.name + indices, " = ", assignment.expression);
                    case Stmt.Draw draw -> this.printDefinition(draw.type, draw.name + indices, " ~ ", draw.expression);
                    case Stmt.ObservedAs observedAs ->
                        this.printObservedAs(this.printIndexedStatement(observedAs.stmt, indices), observedAs);
                    case Stmt.ObservedBetween observedBetween ->
                        this.printObservedBetween(
                                this.printIndexedStatement(observedBetween.stmt, indices), observedBetween);
                    default -> throw new IllegalArgumentException("Statement " + stmt + " cannot be indexed.");
                };
        return this.attachComments(stmt, doc, false);
    }

    @Override
    public Doc visitObservedAsStmt(Stmt.ObservedAs observedAs) {
        return this.printObservedAs(this.print(observedAs.stmt), observedAs);
    }

    private Doc printObservedAs(Doc stmt, Stmt.ObservedAs observedAs) {
        return Doc.concat(stmt, Doc.text(" observed as "), this.print(observedAs.observedAs));
    }

    @Override
    public Doc visitObservedBetweenStmt(Stmt.ObservedBetween observedBetween) {
        return this.printObservedBetween(this.print(observedBetween.stmt), observedBetween);
    }

    private Doc printObservedBetween(Doc stmt, Stmt.ObservedBetween observedBetween) {
        // the bounds cannot be broken into several lines, as these brackets do not allow line breaks
        return Doc.concat(
                stmt,
                Doc.text(" observed between ["),
                this.print(observedBetween.observedFrom),
                Doc.text(", "),
                this.print(observedBetween.observedTo),
                Doc.text("]"));
    }

    /* expressions */

    @Override
    public Doc visitLiteral(Expr.Literal expr) {
        Range range = expr.getRange();

        if (range == null) {
            String unit = expr.unit == Unit.IMPLICIT ? "" : expr.unit.toString();
            return Doc.text(expr.value + unit);
        }

        // literals are printed as written, such that number formats and escape sequences are kept
        String text = this.sourceText.getText(range);
        if (expr.value instanceof String) return Doc.text(text);

        // there might be whitespace between a number and its unit
        return Doc.text(text.replaceAll("\\s+", " "));
    }

    @Override
    public Doc visitStringTemplate(Expr.StringTemplate expr) {
        return Doc.text(this.sourceText.getText(expr.getRange()));
    }

    @Override
    public Doc visitVariable(Expr.Variable expr) {
        return Doc.text(expr.variableName);
    }

    @Override
    public Doc visitTemplateVariable(Expr.TemplateVariable expr) {
        return Doc.text(expr.variableName);
    }

    @Override
    public Doc visitOptionalTemplateVariable(Expr.OptionalTemplateVariable expr) {
        return Doc.text(expr.variableName);
    }

    @Override
    public Doc visitUnary(Expr.Unary expr) {
        return Doc.concat(Doc.text(TokenType.getLexeme(expr.operator)), this.print(expr.right));
    }

    @Override
    public Doc visitBinary(Expr.Binary expr) {
        return Doc.concat(
                this.print(expr.left),
                Doc.text(" " + TokenType.getLexeme(expr.operator) + " "),
                this.print(expr.right));
    }

    @Override
    public Doc visitRange(Expr.Range range) {
        return Doc.concat(this.print(range.from), Doc.text(":"), this.print(range.to));
    }

    @Override
    public Doc visitCall(Expr.Call expr) {
        return this.printBrackets(expr, expr.functionName + "(", Arrays.asList(expr.arguments), ")");
    }

    @Override
    public Doc visitAssignedArgument(Expr.AssignedArgument expr) {
        if (expr.name == null) return this.print(expr.expression);

        // a variable with the same name as the argument does not need the argument name
        if (expr.expression instanceof Expr.Variable variable && variable.variableName.equals(expr.name)) {
            return this.print(expr.expression);
        }

        return Doc.concat(Doc.text(expr.name + "="), this.print(expr.expression));
    }

    @Override
    public Doc visitDrawnArgument(Expr.DrawnArgument expr) {
        return Doc.concat(Doc.text(expr.name + "~"), this.print(expr.expression));
    }

    @Override
    public Doc visitGrouping(Expr.Grouping expr) {
        return this.printBrackets(expr, "(", List.of(expr.expression), ")");
    }

    @Override
    public Doc visitArray(Expr.Array expr) {
        return this.printBrackets(expr, "[", expr.elements, "]");
    }

    @Override
    public Doc visitIndex(Expr.Index expr) {
        return Doc.concat(this.print(expr.object), this.printBrackets(expr, "[", expr.indices, "]"));
    }

    /**
     * Prints the comma-separated items within brackets. If they do not fit onto one line, the
     * items are moved to an indented line of their own, and if they do not fit there either,
     * every item gets its own line. Lists of short literals fill the lines instead.
     */
    private Doc printBrackets(AstNode owner, String opening, List<? extends AstNode> items, String closing) {
        CommentAttacher.NodeComments comments = this.commentAttacher.getComments(owner);
        if (items.isEmpty() && comments.afterOpening.isEmpty() && comments.beforeClosing.isEmpty()) {
            return Doc.text(opening + closing);
        }

        this.bracketDepth++;

        List<Doc> parts = new ArrayList<>();
        for (Token comment : comments.afterOpening) {
            parts.add(new Doc.LineSuffix(" " + comment.lexeme));
        }

        Doc content = this.canFill(owner, items) ? this.printFilledItems(items) : this.printItems(items, comments);
        // the items are kept on a single line if they fit, even if the brackets have to be broken
        parts.add(Doc.indent(Doc.SOFT_LINE, Doc.group(content)));

        this.bracketDepth--;

        return Doc.group(Doc.text(opening), Doc.concat(parts), Doc.SOFT_LINE, Doc.text(closing));
    }

    private Doc printItems(List<? extends AstNode> items, CommentAttacher.NodeComments comments) {
        List<Doc> parts = new ArrayList<>();

        for (int i = 0; i < items.size(); i++) {
            AstNode item = items.get(i);

            if (0 < i) {
                parts.add(Doc.text(","));

                // empty lines between items are kept, as they often separate groups of items
                if (this.hasBlankLineBefore(item, items.get(i - 1))) parts.add(Doc.HARD_LINE);
                parts.add(Doc.LINE);
            }

            parts.add(this.print(item, true));
        }

        for (Token comment : comments.beforeClosing) {
            if (!parts.isEmpty()) parts.add(Doc.HARD_LINE);
            parts.add(Doc.text(comment.lexeme));
            parts.add(Doc.BREAK_PARENT);
        }

        return Doc.concat(parts);
    }

    private Doc printFilledItems(List<? extends AstNode> items) {
        List<Doc> parts = new ArrayList<>();

        for (int i = 0; i < items.size(); i++) {
            Doc item = this.print(items.get(i));

            if (i < items.size() - 1) {
                parts.add(Doc.concat(item, Doc.text(",")));
                parts.add(Doc.LINE);
            } else {
                parts.add(item);
            }
        }

        return new Doc.Fill(parts);
    }

    /**
     * Checks if the items are short literals without comments, which are printed several
     * per line instead of one per line.
     */
    private boolean canFill(AstNode owner, List<? extends AstNode> items) {
        if (!(owner instanceof Expr.Array) || items.size() < 2) return false;
        if (!this.commentAttacher.getComments(owner).isEmpty()) return false;

        for (int i = 0; i < items.size(); i++) {
            AstNode item = items.get(i);
            if (0 < i && this.hasBlankLineBefore(item, items.get(i - 1))) return false;

            AstNode value = item instanceof Expr.Unary unary ? unary.right : item;
            if (!(value instanceof Expr.Literal) && !(value instanceof Expr.Variable)) return false;
            if (!this.commentAttacher.getComments(item).isEmpty()) return false;
            if (!this.commentAttacher.getComments(value).isEmpty()) return false;
        }

        return true;
    }

    private boolean hasBlankLineBefore(AstNode item, AstNode previousItem) {
        Range previousRange = this.commentAttacher.getRange(previousItem);
        Range range = this.commentAttacher.getRange(item);
        if (previousRange == null || range == null) return false;

        int startLine = range.startLine;
        for (Token comment : this.commentAttacher.getComments(item).leading) {
            startLine = Math.min(startLine, comment.range.startLine);
        }

        return this.sourceText.hasBlankLineBetween(previousRange.endLine, startLine);
    }

    /* types */

    @Override
    public Doc visitAtomicType(AstType.Atomic expr) {
        // an empty generic like "Real<>" is kept, as it is parsed as an atomic type
        boolean isEmptyGeneric = expr.getRange() != null
                && this.sourceText.getText(expr.getRange()).endsWith(">");
        return Doc.text(isEmptyGeneric ? expr.name + "<>" : expr.name);
    }

    @Override
    public Doc visitGenericType(AstType.Generic expr) {
        List<Doc> parts = new ArrayList<>();
        parts.add(Doc.text(expr.name + "<"));

        for (int i = 0; i < expr.typeParameters.length; i++) {
            if (0 < i) parts.add(Doc.text(", "));
            parts.add(this.print(expr.typeParameters[i]));
        }

        parts.add(Doc.text(">"));
        return Doc.concat(parts);
    }
}
