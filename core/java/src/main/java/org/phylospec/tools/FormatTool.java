package org.phylospec.tools;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Path;
import java.util.concurrent.Callable;
import org.phylospec.formatter.Formatter;
import org.phylospec.formatter.FormatterException;
import picocli.CommandLine.Command;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Parameters;
import picocli.CommandLine.Spec;

/**
 * Formats a script and prints the formatted script to stdout. The file itself is not changed.
 */
@Command(
        name = "format",
        description = "Formats a script and prints the result to stdout, without changing the file.",
        exitCodeListHeading = "Exit codes:%n",
        exitCodeList = {
            "0:The script was formatted.",
            "1:The script contains syntax errors and cannot be formatted.",
            "2:The command is used incorrectly or a file cannot be read."
        })
class FormatTool implements Callable<Integer> {

    @Spec
    private CommandSpec spec;

    @Parameters(paramLabel = "file.phylospec", description = Tools.SCRIPT_DESCRIPTION)
    private Path file;

    @Override
    public Integer call() throws IOException {
        PrintWriter out = this.spec.commandLine().getOut();
        String source = Tools.readPhyloSpecSource(this.file);

        try {
            out.print(new Formatter().format(source));
            out.flush();
            return 0;
        } catch (FormatterException e) {
            this.spec.commandLine().getErr().println(e.getMessage());
            return 1;
        }
    }
}
