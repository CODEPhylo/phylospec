package org.phylospec.formatter;

import java.util.List;
import org.phylospec.errors.Error;

/** Thrown if a script cannot be formatted because it contains syntax errors. */
public class FormatterException extends Exception {

    private final List<Error> errors;

    public FormatterException(List<Error> errors) {
        super("The script cannot be formatted because it contains syntax errors: "
                + errors.getFirst().description());
        this.errors = List.copyOf(errors);
    }

    /** Returns the syntax errors that prevented formatting. */
    public List<Error> getErrors() {
        return this.errors;
    }
}
