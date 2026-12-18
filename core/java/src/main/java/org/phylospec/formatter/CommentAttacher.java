package org.phylospec.formatter;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;
import org.phylospec.ast.AstNode;
import org.phylospec.ast.AstType;
import org.phylospec.ast.Expr;
import org.phylospec.ast.Stmt;
import org.phylospec.lexer.Range;
import org.phylospec.lexer.Token;

/**
 * Attaches the comments within a statement to the AST nodes they belong to, such that the
 * {@link FormatVisitor} can print them next to these nodes.
 *
 * <p>A comment is attached to the innermost node enclosing it. Within that node, a comment on
 * the same line as the preceding child is a trailing comment of that child. Other comments are
 * leading comments of the following child. Comments in brackets without a following child are
 * printed next to the brackets.
 */
class CommentAttacher {

    /** The comments attached to a single AST node. */
    static class NodeComments {
        /** Comments on their own lines before the node. */
        final List<Token> leading = new ArrayList<>();

        /** Comments at the end of the line on which the node ends. */
        final List<Token> trailing = new ArrayList<>();

        /** Comments directly after the opening bracket of the node. */
        final List<Token> afterOpening = new ArrayList<>();

        /** Comments on their own lines before the closing bracket of the node. */
        final List<Token> beforeClosing = new ArrayList<>();

        boolean isEmpty() {
            return this.leading.isEmpty()
                    && this.trailing.isEmpty()
                    && this.afterOpening.isEmpty()
                    && this.beforeClosing.isEmpty();
        }
    }

    private static final NodeComments NO_COMMENTS = new NodeComments();

    private final Map<AstNode, NodeComments> comments = new IdentityHashMap<>();
    private final Map<AstNode, Range> ranges = new IdentityHashMap<>();

    /** Attaches the given comment, which lies within the given node, to the right descendant. */
    void attach(Token comment, AstNode node) {
        List<AstNode> children = this.getChildren(node).stream()
                .filter(child -> this.getRange(child) != null)
                .toList();

        // descend into the child containing the comment

        for (AstNode child : children) {
            if (this.contains(this.getRange(child), comment)) {
                this.attach(comment, child);
                return;
            }
        }

        // otherwise, attach it to the closest child

        AstNode preceding = null;
        AstNode following = null;
        for (AstNode child : children) {
            if (isBefore(this.getRange(child), comment)) {
                preceding = child;
            } else if (following == null) {
                following = child;
            }
        }

        boolean isOnStartLine = comment.range.startLine == this.getRange(node).startLine;

        if (preceding != null && this.getRange(preceding).endLine == comment.range.startLine) {
            this.getOrCreate(preceding).trailing.add(comment);
        } else if (preceding == null && isOnStartLine && hasBrackets(node)) {
            this.getOrCreate(node).afterOpening.add(comment);
        } else if (following != null) {
            this.getOrCreate(following).leading.add(comment);
        } else if (hasBrackets(node)) {
            this.getOrCreate(node).beforeClosing.add(comment);
        } else {
            this.getOrCreate(node).trailing.add(comment);
        }
    }

    /** Returns the comments attached to the given node. */
    NodeComments getComments(AstNode node) {
        return this.comments.getOrDefault(node, NO_COMMENTS);
    }

    /**
     * Returns the range covered by the given node and all its descendants. Some nodes do not
     * know their own range, or only part of it (like the inner statement of an indexed
     * statement), which is why the ranges of the children are included.
     */
    Range getRange(AstNode node) {
        if (this.ranges.containsKey(node)) return this.ranges.get(node);

        Range range = node.getRange();
        for (AstNode child : this.getChildren(node)) {
            Range childRange = this.getRange(child);
            if (childRange == null) continue;
            if (range == null) {
                range = childRange;
                continue;
            }

            Range start = comparePositions(childRange.startLine, childRange.start, range.startLine, range.start) < 0
                    ? childRange
                    : range;
            Range end = comparePositions(childRange.endLine, childRange.end, range.endLine, range.end) > 0
                    ? childRange
                    : range;
            range = Range.combine(start, end);
        }

        this.ranges.put(node, range);
        return range;
    }

    /** Returns the children of the given node in the order in which they appear in the source. */
    private List<AstNode> getChildren(AstNode node) {
        Stream<? extends AstNode> children =
                switch (node) {
                    case Stmt.Assignment assignment -> Stream.of(assignment.type, assignment.expression);
                    case Stmt.Draw draw -> Stream.of(draw.type, draw.expression);
                    case Stmt.Decorated decorated -> Stream.of(decorated.decorator, decorated.statement);
                    case Stmt.Indexed indexed -> Stream.concat(Stream.of(indexed.statement), indexed.ranges.stream());
                    case Stmt.ObservedAs observedAs -> Stream.of(observedAs.stmt, observedAs.observedAs);
                    case Stmt.ObservedBetween observedBetween ->
                        Stream.of(observedBetween.stmt, observedBetween.observedFrom, observedBetween.observedTo);
                    case Expr.Unary unary -> Stream.of(unary.right);
                    case Expr.Binary binary -> Stream.of(binary.left, binary.right);
                    case Expr.Grouping grouping -> Stream.of(grouping.expression);
                    case Expr.Call call -> Arrays.stream(call.arguments);
                    case Expr.Argument argument -> Stream.of(argument.expression);
                    case Expr.Array array -> array.elements.stream();
                    case Expr.Index index -> Stream.concat(Stream.of(index.object), index.indices.stream());
                    case Expr.Range range -> Stream.of(range.from, range.to);
                    case AstType.Generic generic -> Arrays.stream(generic.typeParameters);
                    default -> Stream.empty();
                };
        return children.filter(Objects::nonNull).map(AstNode.class::cast).toList();
    }

    /** Checks if the node is printed with brackets, between which comments can be placed. */
    private static boolean hasBrackets(AstNode node) {
        return node instanceof Expr.Call
                || node instanceof Expr.Array
                || node instanceof Expr.Grouping
                || node instanceof Expr.Index;
    }

    private NodeComments getOrCreate(AstNode node) {
        return this.comments.computeIfAbsent(node, ignored -> new NodeComments());
    }

    private boolean contains(Range range, Token comment) {
        return comparePositions(range.startLine, range.start, comment.range.startLine, comment.range.start) <= 0
                && comparePositions(comment.range.endLine, comment.range.end, range.endLine, range.end) <= 0;
    }

    private static boolean isBefore(Range range, Token comment) {
        return comparePositions(range.endLine, range.end, comment.range.startLine, comment.range.start) <= 0;
    }

    private static int comparePositions(int firstLine, int firstColumn, int secondLine, int secondColumn) {
        if (firstLine != secondLine) return Integer.compare(firstLine, secondLine);
        return Integer.compare(firstColumn, secondColumn);
    }
}
