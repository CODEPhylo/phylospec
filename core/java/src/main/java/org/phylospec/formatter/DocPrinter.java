package org.phylospec.formatter;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Renders a {@link Doc} into a string, breaking groups which do not fit into the maximum line
 * width. Broken lines never end with whitespace.
 */
class DocPrinter {

    private enum Mode {
        FLAT,
        BREAK
    }

    private record Command(int indent, Mode mode, Doc doc) {}

    private final int maxWidth;
    private final int indentWidth;
    private final Map<Doc, Boolean> forcedBreaks = new IdentityHashMap<>();

    DocPrinter(int maxWidth, int indentWidth) {
        this.maxWidth = maxWidth;
        this.indentWidth = indentWidth;
    }

    /**
     * Prints the document assuming that the cursor is at column {@code indent}, which is
     * also the indentation used for broken lines.
     */
    String print(Doc doc, int indent) {
        StringBuilder output = new StringBuilder();
        List<String> lineSuffixes = new ArrayList<>();
        Deque<Command> commands = new ArrayDeque<>();
        commands.push(new Command(indent, Mode.BREAK, doc));

        int position = indent;

        while (!commands.isEmpty()) {
            Command command = commands.pop();

            switch (command.doc()) {
                case Doc.Text text -> {
                    output.append(text.text());
                    position = this.computePositionAfter(text.text(), position);
                }
                case Doc.Concat concat -> this.pushAll(commands, command, concat.parts());
                case Doc.Indent indented ->
                    commands.push(new Command(command.indent() + this.indentWidth, command.mode(), indented.content()));
                case Doc.Group group -> {
                    Mode mode = Mode.FLAT;
                    if (this.isBreakForced(group)) {
                        mode = Mode.BREAK;
                    } else if (command.mode() == Mode.BREAK) {
                        Command flat = new Command(command.indent(), Mode.FLAT, group.content());
                        mode = this.fits(flat, commands, this.maxWidth - position) ? Mode.FLAT : Mode.BREAK;
                    }
                    commands.push(new Command(command.indent(), mode, group.content()));
                }
                case Doc.Fill fill -> this.processFill(commands, command, fill, position);
                case Doc.LineSuffix suffix -> lineSuffixes.add(suffix.text());
                case Doc.BreakParent ignored -> {}
                case Doc.Line line
                when command.mode() == Mode.FLAT -> {
                    output.append(line.flat());
                    position += line.flat().length();
                }
                case Doc.Line ignored -> position = this.breakLine(output, commands, command, lineSuffixes, position);
                case Doc.HardLine ignored ->
                    position = this.breakLine(output, commands, command, lineSuffixes, position);
            }
        }

        // trailing comments still have to be printed at the very end

        for (String suffix : lineSuffixes) {
            output.append(suffix);
        }

        return output.toString();
    }

    /**
     * Starts a new line at the indentation of the given command. Pending line suffixes are
     * printed first.
     */
    private int breakLine(
            StringBuilder output, Deque<Command> commands, Command command, List<String> lineSuffixes, int position) {
        if (!lineSuffixes.isEmpty()) {
            // print the suffixes and then come back to this line break
            this.trimTrailingSpaces(output);
            commands.push(command);
            for (int i = lineSuffixes.size() - 1; 0 <= i; i--) {
                commands.push(new Command(command.indent(), command.mode(), Doc.text(lineSuffixes.get(i))));
            }
            lineSuffixes.clear();
            return output.length() - output.lastIndexOf("\n") - 1;
        }

        this.trimTrailingSpaces(output);
        output.append("\n").append(" ".repeat(command.indent()));
        return command.indent();
    }

    private void trimTrailingSpaces(StringBuilder output) {
        int end = output.length();
        while (0 < end && output.charAt(end - 1) == ' ') end--;
        output.setLength(end);
    }

    /**
     * Prints the first content of the fill flat if it fits, and breaks the following line only
     * if the next content does not fit on the current line anymore.
     */
    private void processFill(Deque<Command> commands, Command command, Doc.Fill fill, int position) {
        List<Doc> parts = fill.parts();
        if (parts.isEmpty()) return;

        int remainingWidth = this.maxWidth - position;

        Doc content = parts.getFirst();
        Command flatContent = new Command(command.indent(), Mode.FLAT, content);
        Mode contentMode = this.fits(flatContent, new ArrayDeque<>(), remainingWidth) ? Mode.FLAT : Mode.BREAK;

        if (parts.size() == 1) {
            commands.push(new Command(command.indent(), contentMode, content));
            return;
        }

        Doc separator = parts.get(1);

        if (2 < parts.size()) {
            // the rest of the fill is processed once this content and separator are printed
            commands.push(new Command(command.indent(), command.mode(), new Doc.Fill(parts.subList(2, parts.size()))));

            Doc nextContent = parts.get(2);
            Command flatPair = new Command(command.indent(), Mode.FLAT, Doc.concat(content, separator, nextContent));
            Mode separatorMode = this.fits(flatPair, new ArrayDeque<>(), remainingWidth) ? Mode.FLAT : Mode.BREAK;
            commands.push(new Command(command.indent(), separatorMode, separator));
        } else {
            commands.push(new Command(command.indent(), contentMode, separator));
        }

        commands.push(new Command(command.indent(), contentMode, content));
    }

    /**
     * Checks if the given command fits into the remaining width when printed flat. The
     * commands following it are considered until the next line break, as they have to
     * fit onto the same line.
     */
    private boolean fits(Command next, Deque<Command> rest, int remainingWidth) {
        Deque<Command> stack = new ArrayDeque<>();
        stack.push(next);
        Iterator<Command> restIterator = rest.iterator();

        while (0 <= remainingWidth) {
            if (stack.isEmpty()) {
                if (!restIterator.hasNext()) return true;
                stack.push(restIterator.next());
                continue;
            }

            Command command = stack.pop();

            switch (command.doc()) {
                case Doc.Text text -> {
                    int lineBreak = text.text().indexOf('\n');
                    if (0 <= lineBreak) return lineBreak <= remainingWidth;
                    remainingWidth -= text.text().length();
                }
                case Doc.Concat concat -> this.pushAll(stack, command, concat.parts());
                case Doc.Fill fill -> this.pushAll(stack, command, fill.parts());
                case Doc.Indent indented ->
                    stack.push(new Command(command.indent(), command.mode(), indented.content()));
                case Doc.Group group -> {
                    Mode mode = this.isBreakForced(group) ? Mode.BREAK : command.mode();
                    stack.push(new Command(command.indent(), mode, group.content()));
                }
                case Doc.Line line -> {
                    if (command.mode() == Mode.BREAK) return true;
                    remainingWidth -= line.flat().length();
                }
                case Doc.HardLine ignored -> {
                    return true;
                }
                case Doc.LineSuffix ignored -> {}
                case Doc.BreakParent ignored -> {}
            }
        }

        return false;
    }

    private void pushAll(Deque<Command> commands, Command parent, List<Doc> parts) {
        for (int i = parts.size() - 1; 0 <= i; i--) {
            commands.push(new Command(parent.indent(), parent.mode(), parts.get(i)));
        }
    }

    private int computePositionAfter(String text, int position) {
        int lineBreak = text.lastIndexOf('\n');
        if (lineBreak < 0) return position + text.length();
        return text.length() - lineBreak - 1;
    }

    /**
     * Checks if the document contains a hard line break or a line suffix, which forces all
     * enclosing groups to break.
     */
    private boolean isBreakForced(Doc doc) {
        Boolean cached = this.forcedBreaks.get(doc);
        if (cached != null) return cached;

        boolean forced =
                switch (doc) {
                    case Doc.HardLine ignored -> true;
                    case Doc.LineSuffix ignored -> true;
                    case Doc.BreakParent ignored -> true;
                    case Doc.Text ignored -> false;
                    case Doc.Line ignored -> false;
                    case Doc.Group group -> this.isBreakForced(group.content());
                    case Doc.Indent indented -> this.isBreakForced(indented.content());
                    case Doc.Concat concat -> concat.parts().stream().anyMatch(this::isBreakForced);
                    case Doc.Fill fill -> fill.parts().stream().anyMatch(this::isBreakForced);
                };

        this.forcedBreaks.put(doc, forced);
        return forced;
    }
}
