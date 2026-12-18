package org.phylospec.cli;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The parsed arguments of a single CLI command: boolean flags like {@code --json}, options
 * with a value like {@code --format dot}, and positional arguments like a file name.
 *
 * <p>Options may be repeated, in which case all values are kept in order.
 *
 * @param flags       the flags that were passed
 * @param options     the values of every option that was passed
 * @param positionals the remaining positional arguments, in order
 */
public record CommandArguments(Set<String> flags, Map<String, List<String>> options, List<String> positionals) {

    /** Thrown if the arguments do not match what a command accepts. */
    public static class UsageError extends Exception {
        public UsageError(String message) {
            super(message);
        }
    }

    /**
     * Parses the given arguments, skipping the first one, which is the command name.
     *
     * @param args           the raw CLI arguments, starting with the command name
     * @param allowedFlags   the flags the command accepts, e.g. {@code --json}
     * @param allowedOptions the options taking a value the command accepts, e.g. {@code --format}
     * @throws UsageError if an unknown flag or option is passed, or if an option has no value
     */
    public static CommandArguments parse(String[] args, Set<String> allowedFlags, Set<String> allowedOptions)
            throws UsageError {
        Set<String> flags = new HashSet<>();
        Map<String, List<String>> options = new LinkedHashMap<>();
        List<String> positionals = new ArrayList<>();

        for (int i = 1; i < args.length; i++) {
            String argument = args[i];
            if (allowedFlags.contains(argument)) {
                flags.add(argument);
            } else if (allowedOptions.contains(argument)) {
                if (i + 1 >= args.length) {
                    throw new UsageError("The option " + argument + " requires a value.");
                }
                options.computeIfAbsent(argument, x -> new ArrayList<>()).add(args[++i]);
            } else if (argument.startsWith("--")) {
                throw new UsageError("Unknown option " + argument + ".");
            } else {
                positionals.add(argument);
            }
        }

        return new CommandArguments(flags, options, positionals);
    }

    public boolean hasFlag(String flag) {
        return this.flags.contains(flag);
    }

    /** Returns the last value passed for the given option, or the fallback if it was not passed. */
    public String getOption(String option, String fallback) {
        List<String> values = this.options.get(option);
        return values == null ? fallback : values.getLast();
    }

    /** Returns every value passed for the given option, in order. */
    public List<String> getOptions(String option) {
        return this.options.getOrDefault(option, List.of());
    }
}
