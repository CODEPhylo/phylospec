package org.phylospec.tools;

import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import org.phylospec.components.ComponentLibrary;
import org.phylospec.components.ComponentResolver;
import org.phylospec.repository.PhyloSpecRepository;
import picocli.CommandLine.Command;
import picocli.CommandLine.Mixin;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Option;
import picocli.CommandLine.ParameterException;
import picocli.CommandLine.Parameters;
import picocli.CommandLine.Spec;

/**
 * The {@code find} and {@code describe} tools, which search the component libraries and print
 * the matching components as JSON.
 */
class ComponentTools {

    /**
     * Searches the component libraries and prints the matching distributions, functions and types
     * as JSON, best matches first.
     *
     * <p>The report has the form:
     *
     * <pre>{@code
     * {
     *   "count": 1,
     *   "omitted": 0,
     *   "matches": [
     *     {
     *       "kind": "distribution",
     *       "qualifiedName": "phylospec.distributions.tree.Yule",
     *       "description": "...",
     *       "signature": "Yule(birthRate: PositiveReal, taxa: Taxa) -> Tree<;numTaxa=taxa.num>"
     *     }
     *   ]
     * }
     * }</pre>
     *
     * {@code count} includes the {@code omitted} matches, which are left out because of the limit.
     */
    @Command(
            name = "find",
            description = "Searches the component libraries and prints the matches as JSON, best matches first.")
    static class Find implements Callable<Integer> {

        @Spec
        private CommandSpec spec;

        @Parameters(
                paramLabel = "query",
                description = "Words which all have to appear in the qualified name, description or argument names.")
        private List<String> words = List.of();

        @Option(names = "--kind", description = "Only components of this kind: ${COMPLETION-CANDIDATES}.")
        private ComponentSearch.Kind kind;

        @Option(
                names = "--returns",
                paramLabel = "Type",
                description = "Only generators producing a value of this type (or of a subtype of it).")
        private String returns;

        @Option(
                names = "--limit",
                paramLabel = "n",
                defaultValue = "20",
                description = "Print at most this many matches (default: ${DEFAULT-VALUE}).")
        private int limit;

        @Mixin
        private SearchOptions options;

        @Override
        public Integer call() throws IOException {
            if (this.limit < 0) {
                throw new ParameterException(this.spec.commandLine(), "--limit must not be negative.");
            }

            String text = this.words.isEmpty() ? null : String.join(" ", this.words);
            ArrayNode matches =
                    new ComponentSearch(this.options.loadComponentLibraries()).find(text, this.kind, this.returns);

            ObjectNode report = Tools.JSON_MAPPER.createObjectNode();
            report.put("count", matches.size());
            report.put("omitted", Math.max(0, matches.size() - this.limit));
            matches.valueStream().limit(this.limit).forEach(report.putArray("matches")::add);

            this.spec.commandLine().getOut().println(Tools.formatPrettyJson(report));
            return 0;
        }
    }

    /**
     * Prints everything known about the generators and types with the given (qualified or
     * unqualified) name as JSON, in the same form as {@link Find}. If there is no such component,
     * the report lists similar names under {@code suggestions}.
     */
    @Command(
            name = "describe",
            description = "Prints everything known about the generators and types with the given name as JSON.",
            exitCodeListHeading = "Exit codes:%n",
            exitCodeList = {
                "0:A component was found.",
                "1:There is no such component.",
                "2:The command is used incorrectly or a library cannot be read."
            })
    static class Describe implements Callable<Integer> {

        @Spec
        private CommandSpec spec;

        @Parameters(paramLabel = "Name", description = "The qualified or unqualified name of the component.")
        private String name;

        @Mixin
        private SearchOptions options;

        @Override
        public Integer call() throws IOException {
            ComponentSearch search = new ComponentSearch(this.options.loadComponentLibraries());
            ArrayNode matches = search.describe(this.name);

            ObjectNode report = Tools.JSON_MAPPER.createObjectNode();
            report.put("count", matches.size());
            report.set("matches", matches);
            if (matches.isEmpty()) {
                report.set("suggestions", Tools.JSON_MAPPER.valueToTree(search.findSimilarNames(this.name)));
            }

            this.spec.commandLine().getOut().println(Tools.formatPrettyJson(report));
            return matches.isEmpty() ? 1 : 0;
        }
    }

    /** The options shared by both tools. */
    static class SearchOptions {

        @Option(
                names = "--library",
                paramLabel = "file.json",
                description = "Also search this component library. Can be repeated.")
        private List<String> libraryFiles = List.of();

        /** Loads the component libraries of the central repository and every library passed with {@code --library}. */
        private List<ComponentLibrary> loadComponentLibraries() throws IOException {
            try {
                List<ComponentLibrary> bundledLibraries = ComponentResolver.loadCoreComponentLibraries();
                List<ComponentLibrary> libraries = new ArrayList<>(loadRepositoryLibraries(bundledLibraries));
                for (String libraryFile : this.libraryFiles) {
                    libraries.add(ComponentResolver.loadLibraryFromFile(libraryFile));
                }
                return libraries;
            } catch (IOException e) {
                throw new IOException("Could not read a component library: " + e.getMessage(), e);
            }
        }

        /**
         * Returns the newest version of every library in the central repository, also considering the
         * bundled libraries. If the repository can neither be reached nor found in the cache, the
         * bundled libraries are returned instead.
         */
        private List<ComponentLibrary> loadRepositoryLibraries(List<ComponentLibrary> bundledLibraries) {
            try {
                return PhyloSpecRepository.loadCentral().getLatestLibraries(bundledLibraries);
            } catch (IOException e) {
                System.err.println("Could not load the PhyloSpec repository: " + e.getMessage());
                return bundledLibraries;
            }
        }
    }
}
