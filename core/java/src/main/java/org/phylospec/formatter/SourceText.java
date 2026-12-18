package org.phylospec.formatter;

import java.util.ArrayList;
import java.util.List;
import org.phylospec.lexer.Range;

/** Gives access to the lines and ranges of a PhyloSpec source code. */
class SourceText {

    private final String source;
    private final List<Integer> lineStarts = new ArrayList<>();

    SourceText(String source) {
        this.source = source;

        // the lexer treats "\n", "\r\n" and "\r" as line breaks

        this.lineStarts.add(0);
        for (int i = 0; i < source.length(); i++) {
            char c = source.charAt(i);
            if (c == '\r' && i + 1 < source.length() && source.charAt(i + 1) == '\n') i++;
            if (c == '\r' || c == '\n') this.lineStarts.add(i + 1);
        }
    }

    /** Returns the source code covered by the given range. */
    String getText(Range range) {
        return this.source.substring(
                this.getOffset(range.startLine, range.start), this.getOffset(range.endLine, range.end));
    }

    /** Checks if there is an empty line strictly between the two given lines (counted from 1). */
    boolean hasBlankLineBetween(int firstLine, int secondLine) {
        for (int line = firstLine + 1; line < secondLine; line++) {
            if (this.getLine(line).isBlank()) return true;
        }
        return false;
    }

    private String getLine(int line) {
        int start = this.lineStarts.get(line - 1);
        int end = line < this.lineStarts.size() ? this.lineStarts.get(line) : this.source.length();
        return this.source.substring(start, end);
    }

    private int getOffset(int line, int column) {
        return Math.min(this.lineStarts.get(line - 1) + column, this.source.length());
    }
}
