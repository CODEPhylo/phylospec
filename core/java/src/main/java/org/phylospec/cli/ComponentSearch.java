package org.phylospec.cli;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.phylospec.Utils;
import org.phylospec.components.Argument;
import org.phylospec.components.ComponentLibrary;
import org.phylospec.components.Generator;
import org.phylospec.components.ParsedType;
import org.phylospec.components.Type;

/**
 * Searches the generators (distributions and functions) and types of a set of component
 * libraries, and reports them as JSON.
 *
 * <p>The libraries are only read, never registered with a {@link
 * org.phylospec.components.ComponentResolver}, so the names and types are reported exactly as
 * they are written in the library files.
 */
public class ComponentSearch {

    /** The kind of component: a distribution, a (deterministic) function, or a type. */
    public enum Kind {
        DISTRIBUTION,
        FUNCTION,
        TYPE;

        @Override
        public String toString() {
            return this.name().toLowerCase(Locale.ROOT);
        }

        /** Returns the kind with the given name, or null if there is none. */
        public static Kind fromString(String name) {
            return Arrays.stream(values())
                    .filter(kind -> kind.toString().equalsIgnoreCase(name))
                    .findFirst()
                    .orElse(null);
        }
    }

    /**
     * The filters of a search. Every filter that is null is ignored.
     *
     * @param text      words which all have to appear in the name, description or argument names
     * @param kind      only components of this kind
     * @param namespace only components whose namespace starts with this prefix
     * @param returns   only generators producing a value of this type (or of a subtype of it)
     * @param takes     only generators with an argument of this type
     */
    public record Query(String text, Kind kind, String namespace, String returns, String takes) {}

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final List<ComponentLibrary> libraries;
    private final Map<String, Type> typesByName;

    public ComponentSearch(List<ComponentLibrary> libraries) {
        this.libraries = libraries;
        this.typesByName = new HashMap<>();
        for (ComponentLibrary library : libraries) {
            for (Type type : library.getTypes()) {
                this.typesByName.putIfAbsent(type.getName(), type);
            }
        }
    }

    /* find */

    /** Returns a JSON array with a summary of every component matching the query, best matches first. */
    public ArrayNode find(Query query) {
        List<String> words = query.text() == null
                ? List.of()
                : Arrays.stream(query.text().toLowerCase(Locale.ROOT).split("\\s+"))
                        .filter(word -> !word.isEmpty())
                        .toList();

        record Match(int score, String name, ObjectNode summary) {}
        List<Match> matches = new ArrayList<>();

        for (ComponentLibrary library : this.libraries) {
            for (Generator generator : library.getGenerators()) {
                if (!this.matchesFilters(generator, query)) continue;

                List<String> searchable = new ArrayList<>();
                searchable.add(generator.getDescription());
                generator.getArguments().forEach(argument -> searchable.add(argument.getName()));

                int score = this.computeScore(getUnqualifiedName(generator), searchable, words, query.text());
                if (score > 0) {
                    matches.add(new Match(score, generator.getName(), this.summarizeGenerator(generator, library)));
                }
            }

            for (Type type : library.getTypes()) {
                if (!this.matchesFilters(type, query)) continue;

                int score = this.computeScore(
                        type.getName(), List.of(nullToEmpty(type.getDescription())), words, query.text());
                if (score > 0) {
                    matches.add(new Match(score, type.getName(), this.summarizeType(type, library)));
                }
            }
        }

        matches.sort(Comparator.comparingInt(Match::score).reversed().thenComparing(Match::name));

        ArrayNode result = MAPPER.createArrayNode();
        matches.forEach(match -> result.add(match.summary()));
        return result;
    }

    private boolean matchesFilters(Generator generator, Query query) {
        if (query.kind() != null && query.kind() != getKind(generator)) return false;
        if (query.namespace() != null && !generator.getNamespace().startsWith(query.namespace())) return false;

        if (query.returns() != null) {
            String producedType = new ParsedType(getProducedType(generator)).getAtomicTypeName();
            if (!this.isSubtypeOf(producedType, new ParsedType(query.returns()).getAtomicTypeName())) return false;
        }

        if (query.takes() != null) {
            String wanted = new ParsedType(query.takes()).getAtomicTypeName();
            boolean takesType = generator.getArguments().stream()
                    .anyMatch(argument -> mentionsType(new ParsedType(argument.getType()), wanted));
            if (!takesType) return false;
        }

        return true;
    }

    private boolean matchesFilters(Type type, Query query) {
        if (query.kind() != null && query.kind() != Kind.TYPE) return false;
        if (query.namespace() != null && !nullToEmpty(type.getNamespace()).startsWith(query.namespace())) return false;

        // types neither return nor take values
        return query.returns() == null && query.takes() == null;
    }

    /**
     * Ranks how well a component matches the search words. Returns 0 if it does not match at all.
     * Without search words, every component matches equally.
     */
    private int computeScore(String name, List<String> searchable, List<String> words, String fullQuery) {
        if (words.isEmpty()) return 1;

        String lowerName = name.toLowerCase(Locale.ROOT);
        String lowerQuery = fullQuery.trim().toLowerCase(Locale.ROOT);
        if (lowerName.equals(lowerQuery)) return 100;
        if (lowerName.startsWith(lowerQuery)) return 50;
        if (words.stream().allMatch(lowerName::contains)) return 30;

        String everything = (lowerName + " " + String.join(" ", searchable)).toLowerCase(Locale.ROOT);
        if (words.stream().allMatch(everything::contains)) return 10;

        return 0;
    }

    /* describe */

    /**
     * Returns a JSON object with every generator and type with the given name, or with the given
     * fully-qualified name. If there is none, {@code found} is false and {@code suggestions} lists
     * the closest existing names.
     */
    public ObjectNode describe(String name) {
        ObjectNode result = MAPPER.createObjectNode();
        result.put("query", name);

        ArrayNode generators = MAPPER.createArrayNode();
        ArrayNode types = MAPPER.createArrayNode();

        for (ComponentLibrary library : this.libraries) {
            for (Generator generator : library.getGenerators()) {
                if (name.equals(getUnqualifiedName(generator)) || name.equals(getQualifiedName(generator))) {
                    generators.add(this.describeGenerator(generator, library));
                }
            }
            for (Type type : library.getTypes()) {
                if (name.equals(type.getName()) || name.equals(type.getNamespace() + "." + type.getName())) {
                    types.add(this.describeType(type, library));
                }
            }
        }

        boolean found = !generators.isEmpty() || !types.isEmpty();
        result.put("found", found);
        if (found) {
            result.set("generators", generators);
            result.set("types", types);
        } else {
            ArrayNode suggestions = result.putArray("suggestions");
            this.getAllNames().stream()
                    .sorted(Comparator.comparingInt((String candidate) -> Utils.editDistance(
                                    candidate.toLowerCase(Locale.ROOT), name.toLowerCase(Locale.ROOT)))
                            .thenComparing(Comparator.naturalOrder()))
                    .limit(5)
                    .forEach(suggestions::add);
        }

        return result;
    }

    private ObjectNode describeGenerator(Generator generator, ComponentLibrary library) {
        ObjectNode node = this.summarizeGenerator(generator, library);
        node.put("generatedType", generator.getGeneratedType());

        ArrayNode typeParameters = node.putArray("typeParameters");
        generator.getTypeParameters().forEach(typeParameters::add);

        node.set("arguments", MAPPER.valueToTree(generator.getArguments()));
        node.set("constraints", MAPPER.valueToTree(generator.getConstraints()));

        ArrayNode examples = node.putArray("examples");
        generator.getExamples().forEach(examples::add);

        if (generator.getIoHints() != null) {
            node.set("ioHints", MAPPER.valueToTree(generator.getIoHints()));
        }

        return node;
    }

    private ObjectNode describeType(Type type, ComponentLibrary library) {
        ObjectNode node = this.summarizeType(type, library);
        node.put("extends", type.getExtends());
        node.put("alias", type.getAlias());

        ArrayNode typeParameters = node.putArray("typeParameters");
        type.getTypeParameters().forEach(typeParameters::add);

        ArrayNode typeProperties = node.putArray("typeProperties");
        type.getTypeProperties().forEach(typeProperties::add);

        ArrayNode properties = node.putArray("properties");
        if (type.getProperties() != null) {
            type.getProperties().getAdditionalProperties().forEach((propertyName, property) -> properties
                    .addObject()
                    .put("name", propertyName)
                    .put("type", property.getType())
                    .put("description", property.getDescription()));
        }

        ArrayNode subtypes = node.putArray("subtypes");
        this.typesByName.values().stream()
                .filter(other -> type.getName().equals(getParentTypeName(other)))
                .map(Type::getName)
                .sorted()
                .forEach(subtypes::add);

        // list the generators which produce this type, so an agent knows how to obtain a value of it
        ArrayNode producedBy = node.putArray("producedBy");
        for (ComponentLibrary otherLibrary : this.libraries) {
            for (Generator generator : otherLibrary.getGenerators()) {
                String producedType = new ParsedType(getProducedType(generator)).getAtomicTypeName();
                if (producedType.equals(type.getName())) producedBy.add(getSignature(generator));
            }
        }

        return node;
    }

    /* summaries */

    private ObjectNode summarizeGenerator(Generator generator, ComponentLibrary library) {
        ObjectNode node = MAPPER.createObjectNode();
        node.put("kind", getKind(generator).toString());
        node.put("name", getUnqualifiedName(generator));
        node.put("qualifiedName", getQualifiedName(generator));
        node.put("namespace", generator.getNamespace());
        node.put("library", library.getName());
        node.put("description", generator.getDescription());
        node.put("produces", getProducedType(generator));
        node.put("signature", getSignature(generator));
        node.put("template", getTemplate(generator));
        return node;
    }

    private ObjectNode summarizeType(Type type, ComponentLibrary library) {
        ObjectNode node = MAPPER.createObjectNode();
        node.put("kind", Kind.TYPE.toString());
        node.put("name", type.getName());
        node.put("qualifiedName", type.getNamespace() + "." + type.getName());
        node.put("namespace", type.getNamespace());
        node.put("library", library.getName());
        node.put("description", type.getDescription());
        return node;
    }

    /**
     * Returns a signature like {@code Yule(birthRate: PositiveReal, rootAge?: NonNegativeReal) ->
     * Tree}. Optional arguments are marked with a question mark.
     */
    static String getSignature(Generator generator) {
        StringBuilder builder = new StringBuilder(getUnqualifiedName(generator)).append("(");
        List<Argument> arguments = generator.getArguments();
        for (int i = 0; i < arguments.size(); i++) {
            Argument argument = arguments.get(i);
            if (i > 0) builder.append(", ");
            builder.append(argument.getName());
            if (!Boolean.TRUE.equals(argument.getRequired())) builder.append("?");
            builder.append(": ").append(argument.getType());
        }
        return builder.append(") -> ").append(getProducedType(generator)).toString();
    }

    /** Returns a call with every required argument, ready to be filled in, like {@code Normal(mean=<Real>, sd=<PositiveReal>)}. */
    static String getTemplate(Generator generator) {
        List<String> arguments = generator.getArguments().stream()
                .filter(argument -> Boolean.TRUE.equals(argument.getRequired()))
                .map(argument -> argument.getName() + "=<" + argument.getType() + ">")
                .toList();
        return getUnqualifiedName(generator) + "(" + String.join(", ", arguments) + ")";
    }

    /* helpers */

    static Kind getKind(Generator generator) {
        return new ParsedType(generator.getGeneratedType()).getAtomicTypeName().equals("Distribution")
                ? Kind.DISTRIBUTION
                : Kind.FUNCTION;
    }

    /** Returns the type of the produced value. For a distribution, this is the type of the values it draws. */
    static String getProducedType(Generator generator) {
        ParsedType generatedType = new ParsedType(generator.getGeneratedType());
        if (getKind(generator) == Kind.DISTRIBUTION
                && !generatedType.getTypeParameters().isEmpty()) {
            return generatedType.getTypeParameters().getFirst().getTypeString();
        }
        return generator.getGeneratedType();
    }

    static String getUnqualifiedName(Generator generator) {
        String name = generator.getName();
        return name.substring(name.lastIndexOf('.') + 1);
    }

    static String getQualifiedName(Generator generator) {
        return generator.getNamespace() + "." + getUnqualifiedName(generator);
    }

    /** Returns true if the type is the given ancestor or inherits from it, possibly through several steps. */
    private boolean isSubtypeOf(String typeName, String ancestorName) {
        Set<String> visited = new HashSet<>();
        String current = typeName;
        while (current != null && visited.add(current)) {
            if (current.equalsIgnoreCase(ancestorName)) return true;
            Type type = this.typesByName.get(current);
            current = type == null ? null : getParentTypeName(type);
        }
        return false;
    }

    private static String getParentTypeName(Type type) {
        String parent = type.getExtends() != null ? type.getExtends() : type.getAlias();
        return parent == null ? null : new ParsedType(parent).getAtomicTypeName();
    }

    /** Returns true if the type or one of its type parameters has the given name. */
    private static boolean mentionsType(ParsedType type, String typeName) {
        if (type.getAtomicTypeName().equalsIgnoreCase(typeName)) return true;
        return type.getTypeParameters().stream().anyMatch(parameter -> mentionsType(parameter, typeName));
    }

    private Set<String> getAllNames() {
        Set<String> names = new HashSet<>(this.typesByName.keySet());
        this.libraries.stream()
                .flatMap(library -> library.getGenerators().stream())
                .map(ComponentSearch::getUnqualifiedName)
                .forEach(names::add);
        return names;
    }

    private static String nullToEmpty(String string) {
        return string == null ? "" : string;
    }
}
