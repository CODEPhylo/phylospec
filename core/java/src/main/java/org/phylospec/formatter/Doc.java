package org.phylospec.formatter;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * A document describing formatted source code together with the places where it may be broken
 * into several lines. This follows Wadler's "prettier printer": a {@link Group} is printed on a
 * single line if it fits, otherwise all of its {@link Line}s are broken. Documents are rendered
 * by the {@link DocPrinter}.
 */
sealed interface Doc {

    /** Text which is printed as is. */
    record Text(String text) implements Doc {}

    /** A sequence of documents printed one after another. */
    record Concat(List<Doc> parts) implements Doc {}

    /** A document whose lines are either all broken or all printed flat. */
    record Group(Doc content) implements Doc {}

    /** A document whose broken lines are indented by one more level. */
    record Indent(Doc content) implements Doc {}

    /**
     * Alternating contents and lines, where each line is only broken if the following content
     * does not fit on the current line anymore. This is used to fill lines with short items.
     */
    record Fill(List<Doc> parts) implements Doc {}

    /** A possible line break, printed as {@code flat} if the enclosing group is not broken. */
    record Line(String flat) implements Doc {}

    /** A line break which is always printed and forces the enclosing groups to break. */
    record HardLine() implements Doc {}

    /**
     * Text which is moved to the end of the current line, like a trailing comment. It forces the
     * enclosing groups to break.
     */
    record LineSuffix(String text) implements Doc {}

    /** Forces the enclosing groups to break, for example after a comment. */
    record BreakParent() implements Doc {}

    Doc LINE = new Line(" ");
    Doc SOFT_LINE = new Line("");
    Doc HARD_LINE = new HardLine();
    Doc BREAK_PARENT = new BreakParent();

    static Doc text(String text) {
        return new Text(text);
    }

    static Doc concat(Doc... parts) {
        return new Concat(Arrays.asList(parts));
    }

    static Doc concat(List<Doc> parts) {
        return new Concat(new ArrayList<>(parts));
    }

    static Doc group(Doc... parts) {
        return new Group(concat(parts));
    }

    static Doc indent(Doc... parts) {
        return new Indent(concat(parts));
    }
}
