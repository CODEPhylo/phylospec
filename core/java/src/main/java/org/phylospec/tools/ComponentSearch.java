package org.phylospec.tools;

import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import org.phylospec.Utils;
import org.phylospec.components.Argument;
import org.phylospec.components.ComponentLibrary;
import org.phylospec.components.ComponentResolver;
import org.phylospec.components.Generator;
import org.phylospec.components.ParsedType;
import org.phylospec.components.Type;
import org.phylospec.typeresolver.ResolvedType;
import org.phylospec.typeresolver.ResolvedTypeSet;
import org.phylospec.typeresolver.TypeError;
import org.phylospec.typeresolver.TypeUtils;

/**
 * Searches the generators (distributions and functions) and types of a set of component
 * libraries, and reports them as JSON.
 *
 * <p>The libraries are registered with a {@link ComponentResolver}, so the types are reported
 * with their qualified names, and a type filter matches subtypes the same way the type checker
 * does. The libraries are changed by the registration, so they must not be shared with other
 * users.
 */
class ComponentSearch {

    /** The kind of component: a distribution, a (deterministic) function, or a type. */
    enum Kind {
        DISTRIBUTION,
        FUNCTION,
        TYPE;

        @Override
        public String toString() {
            return this.name().toLowerCase(Locale.ROOT);
        }
    }

    private final List<Entry> entries = new ArrayList<>();
    private final ComponentResolver componentResolver;

    ComponentSearch(List<ComponentLibrary> libraries) {
        this.componentResolver = new ComponentResolver(libraries);

        for (ComponentLibrary library : libraries) {
            for (Generator generator : library.getGenerators()) {
                this.entries.add(Entry.fromGenerator(generator));
            }
            for (Type type : library.getTypes()) {
                this.entries.add(Entry.fromType(type));
            }
        }
    }

    /* find */

    /**
     * Returns a JSON array with a summary of every matching component. Components with a matching
     * name come first. Filters which are null are ignored.
     *
     * @param text    words which all have to appear in the qualified name, description or argument names
     * @param kind    only components of this kind
     * @param returns only generators producing a value of this type (or of a subtype of it)
     */
    ArrayNode find(String text, Kind kind, String returns) {
        String query = text == null ? "" : text.strip().toLowerCase(Locale.ROOT);
        List<String> words = List.of(query.split("\\s+"));

        ArrayNode result = Tools.JSON_MAPPER.createArrayNode();
        this.entries.stream()
                .filter(entry -> kind == null || kind == entry.kind())
                .filter(entry -> returns == null || this.isProducing(entry, returns))
                .filter(entry -> words.stream().allMatch(entry.getSearchText()::contains))
                .sorted(Comparator.comparing((Entry entry) -> !entry.name().equalsIgnoreCase(query))
                        .thenComparing(
                                entry -> !entry.name().toLowerCase(Locale.ROOT).contains(query))
                        .thenComparing(Entry::name))
                .forEach(entry -> result.add(entry.summarize()));
        return result;
    }

    /**
     * Checks if the component produces values of the given type or of one of its subtypes. Throws
     * a {@link org.phylospec.typeresolver.TypeError} if the given type does not exist.
     */
    private boolean isProducing(Entry entry, String typeName) {
        if (entry.producedType() == null) return false;

        ResolvedTypeSet wanted = ResolvedType.fromString(typeName, this.componentResolver, true);

        // the produced type of a generic generator is a type parameter, which does not match any type
        ResolvedTypeSet produced;
        try {
            produced = ResolvedType.fromString(entry.producedType(), this.componentResolver, true);
        } catch (TypeError e) {
            return false;
        }
        return TypeUtils.canBeAssignedTo(produced, wanted, this.componentResolver);
    }

    /* describe */

    /**
     * Returns a JSON array with everything known about the generators and types with the given
     * qualified or unqualified name.
     */
    ArrayNode describe(String name) {
        ArrayNode result = Tools.JSON_MAPPER.createArrayNode();
        this.entries.stream()
                .filter(entry -> name.equals(entry.name()) || name.equals(entry.qualifiedName()))
                .forEach(entry -> result.add(entry.describe()));
        return result;
    }

    /** Returns up to five existing names which the given one is likely a misspelling of. */
    List<String> findSimilarNames(String name) {
        List<String> names = this.entries.stream().map(Entry::name).toList();
        return Utils.findSimilar(names, name).stream().limit(5).toList();
    }

    /**
     * A generator or type of one of the libraries.
     *
     * @param component    the {@link Generator} or {@link Type} itself
     * @param producedType the type of the values a generator produces, or null for types
     * @param arguments    the arguments of a generator, empty for types
     */
    private record Entry(
            Object component,
            Kind kind,
            String name,
            String qualifiedName,
            String description,
            String producedType,
            List<Argument> arguments) {

        static Entry fromGenerator(Generator generator) {
            Kind kind = Kind.FUNCTION;
            String producedType = generator.getGeneratedType();

            ParsedType generatedType = new ParsedType(producedType);
            if (generatedType.getAtomicTypeName().equals("Distribution")) {
                // distributions produce the values they draw
                kind = Kind.DISTRIBUTION;
                if (!generatedType.getTypeParameters().isEmpty()) {
                    producedType = generatedType.getTypeParameters().getFirst().getTypeString();
                }
            }

            String name = generator.getName().substring(generator.getName().lastIndexOf('.') + 1);
            return new Entry(
                    generator,
                    kind,
                    name,
                    generator.getNamespace() + "." + name,
                    generator.getDescription(),
                    producedType,
                    generator.getArguments());
        }

        static Entry fromType(Type type) {
            // the registration has qualified the name of the type already
            String name = type.getName().substring(type.getName().lastIndexOf('.') + 1);
            return new Entry(
                    type, Kind.TYPE, name, type.getNamespace() + "." + name, type.getDescription(), null, List.of());
        }

        String getSearchText() {
            String argumentNames =
                    this.arguments.stream().map(Argument::getName).collect(Collectors.joining(" "));
            String text = this.qualifiedName + " " + argumentNames;
            if (this.description != null) text += " " + this.description;
            return text.toLowerCase(Locale.ROOT);
        }

        /** Returns the summary together with everything the library states about the component. */
        ObjectNode describe() {
            ObjectNode node = this.summarize();
            ObjectNode details = Tools.JSON_MAPPER.valueToTree(this.component);
            details.put("name", this.name);
            return node.setAll(details);
        }

        ObjectNode summarize() {
            ObjectNode node = Tools.JSON_MAPPER.createObjectNode();
            node.put("kind", this.kind.toString());
            node.put("qualifiedName", this.qualifiedName);
            node.put("description", this.description);
            if (this.kind != Kind.TYPE) node.put("signature", this.getSignature());
            return node;
        }

        /**
         * Returns a signature like {@code Yule(birthRate: PositiveReal, rootAge?: NonNegativeReal)
         * -> Tree}. Optional arguments are marked with a question mark.
         */
        String getSignature() {
            return this.arguments.stream()
                    .map(argument -> argument.getName()
                            + (Boolean.TRUE.equals(argument.getRequired()) ? ": " : "?: ")
                            + argument.getType())
                    .collect(Collectors.joining(", ", this.name + "(", ") -> " + this.producedType));
        }
    }
}
