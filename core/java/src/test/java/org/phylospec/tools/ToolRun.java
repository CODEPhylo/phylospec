package org.phylospec.tools;

import com.fasterxml.jackson.databind.JsonNode;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;

/** The exit code, stdout and stderr of a tool run. */
record ToolRun(int exitCode, String out, String err) {

    static ToolRun run(String... args) {
        StringWriter out = new StringWriter();
        StringWriter err = new StringWriter();
        int exitCode = Tools.createCommandLine()
                .setOut(new PrintWriter(out))
                .setErr(new PrintWriter(err))
                .execute(args);
        return new ToolRun(exitCode, out.toString(), err.toString());
    }

    JsonNode json() throws IOException {
        return Tools.JSON_MAPPER.readTree(this.out);
    }
}
