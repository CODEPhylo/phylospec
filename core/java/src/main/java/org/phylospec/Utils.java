package org.phylospec;

import java.util.*;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.ToIntFunction;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.phylospec.typeresolver.TypeUtils;

public class Utils {

    /// Calls the given visitor function for every combination of the given variants.
    ///
    /// A combination is a list of the same size as {@code variants}.
    /// The i-th element of a combination is one of the items in the i-th {@code Set<T>}
    /// in {@code variants}.
    ///
    /// If the order of the visitor calls is important, consider using {@code
    // visitOrderedCombinations}.
    public static <T> void visitCombinations(List<? extends Set<T>> variants, Consumer<List<T>> visitor) {
        for (int i = 0; i < variants.size(); i++) {
            Set<T> parameterTypeSet = variants.get(i);

            if (parameterTypeSet.size() == 1) continue;

            for (T parameterType : parameterTypeSet) {
                Set<T> clonedParameterTypeSet = new HashSet<>();
                clonedParameterTypeSet.add(parameterType);

                List<Set<T>> clonedTypeParams = new ArrayList<>(variants);
                clonedTypeParams.set(i, clonedParameterTypeSet);

                visitCombinations(clonedTypeParams, visitor);
            }

            return;
        }

        visitor.accept(variants.stream().map(x -> x.iterator().next()).collect(Collectors.toList()));
    }

    /// Calls the given visitor function for every combination of the given variants.
    ///
    /// A combination is a list of the same size as {@code variants}.
    /// The i-th element of a combination is one of the items in the i-th {@code Set<T>}
    /// in {@code variants}.
    ///
    /// Compared to {@code visitCombinations}, here the order of the visitor calls matches the given
    /// order of the variants. Furthermore, the visitor can return `TypeUtils.Visitor.STOP` to signal
    /// that no more visits have to be made.
    ///
    /// Note that the object passed to the visitor is reused across visits.
    public static <T> void visitOrderedCombinations(
            List<? extends List<T>> variants, Function<List<T>, TypeUtils.VisitorResult> visitor) {
        // we have one combination object which we re-use
        List<T> combination = new ArrayList<>(Collections.nCopies(variants.size(), null));
        visitOrderedCombinations(variants, 0, combination, visitor);
    }

    private static <T> TypeUtils.VisitorResult visitOrderedCombinations(
            List<? extends List<T>> variants,
            int index,
            List<T> combination,
            Function<List<T>, TypeUtils.VisitorResult> visitor) {

        if (index == variants.size()) {
            return visitor.apply(combination);
        }

        for (T variant : variants.get(index)) {
            combination.set(index, variant);
            TypeUtils.VisitorResult result = visitOrderedCombinations(variants, index + 1, combination, visitor);

            if (result == TypeUtils.VisitorResult.STOP) {
                return TypeUtils.VisitorResult.STOP;
            }
        }

        return TypeUtils.VisitorResult.CONTINUE;
    }

    /// Like {@code visitOrderedCombinations}, but visits the combinations lightest first. The weight
    /// of a combination is the sum of the weights of its items, and each list in
    /// {@code sortedVariants} has to be sorted by weight, lightest first.
    public static <T> void visitCombinationsByWeight(
            List<? extends List<T>> sortedVariants,
            ToIntFunction<T> weight,
            Function<List<T>, TypeUtils.VisitorResult> visitor) {
        if (sortedVariants.stream().anyMatch(List::isEmpty)) return;

        // a combination is given by the index of its item in each list. every combination can be
        // reached from a lighter one by taking the next item in one list

        Function<List<Integer>, List<T>> getCombination = indices -> IntStream.range(0, indices.size())
                .mapToObj(i -> sortedVariants.get(i).get(indices.get(i)))
                .toList();
        PriorityQueue<List<Integer>> queue = new PriorityQueue<List<Integer>>(Comparator.comparingInt(indices ->
                getCombination.apply(indices).stream().mapToInt(weight).sum()));
        Set<List<Integer>> queued = new HashSet<>(List.of(Collections.nCopies(sortedVariants.size(), 0)));
        queue.addAll(queued);

        while (!queue.isEmpty()) {
            List<Integer> indices = queue.poll();
            if (visitor.apply(getCombination.apply(indices)) == TypeUtils.VisitorResult.STOP) return;

            for (int i = 0; i < indices.size(); i++) {
                if (indices.get(i) + 1 == sortedVariants.get(i).size()) continue;
                List<Integer> next = new ArrayList<>(indices);
                next.set(i, indices.get(i) + 1);
                if (queued.add(next)) queue.add(next);
            }
        }
    }

    /**
     * Returns the candidates which the given name is likely a misspelling of, closest first.
     * Longer names may contain more typos, up to about a third of their characters. The case
     * is ignored.
     */
    public static List<String> findSimilar(Collection<String> candidates, String name) {
        String lowerName = name.toLowerCase(Locale.ROOT);
        ToIntFunction<String> getDistance = candidate -> editDistance(candidate.toLowerCase(Locale.ROOT), lowerName);
        int maxDistance = (name.length() + 1) / 3;

        return candidates.stream()
                .distinct()
                .filter(candidate -> getDistance.applyAsInt(candidate) <= maxDistance)
                .sorted(Comparator.comparingInt(getDistance).thenComparing(Comparator.naturalOrder()))
                .toList();
    }

    /**
     * Returns the hint with the most similar candidate filled in, or an empty string if the given
     * name is not likely a misspelling of any candidate.
     *
     * @param hint the hint with a {@code %s} in place of the candidate
     */
    public static String suggestSimilar(String hint, Collection<String> candidates, String name) {
        List<String> similar = findSimilar(candidates, name);
        return similar.isEmpty() ? "" : hint.formatted(similar.getFirst());
    }

    /**
     * Returns the number of inserted, deleted, replaced, or swapped neighboring characters which
     * turn one string into the other.
     */
    public static int editDistance(String a, String b) {
        if (a.equalsIgnoreCase(b)) return 0;
        int[] beforePrev = null;
        int[] prev = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) prev[j] = j;
        for (int i = 1; i <= a.length(); i++) {
            int[] curr = new int[b.length() + 1];
            curr[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                if (a.charAt(i - 1) == b.charAt(j - 1)) {
                    curr[j] = prev[j - 1];
                } else {
                    curr[j] = 1 + Math.min(prev[j - 1], Math.min(prev[j], curr[j - 1]));

                    boolean isSwapped =
                            1 < i && 1 < j && a.charAt(i - 1) == b.charAt(j - 2) && a.charAt(i - 2) == b.charAt(j - 1);
                    if (isSwapped) curr[j] = Math.min(curr[j], 1 + beforePrev[j - 2]);
                }
            }
            beforePrev = prev;
            prev = curr;
        }
        return prev[b.length()];
    }

    /// The order of names that does not depend on a locale or on how a string is stored: by Unicode
    /// code point, one code point after another, a name before the names it is a prefix of. It is
    /// the order of the taxa where an order of them is needed and none is given.
    public static final Comparator<String> NAME_ORDER = (a, b) -> {
        int i = 0;
        int j = 0;
        while (i < a.length() && j < b.length()) {
            int x = a.codePointAt(i);
            int y = b.codePointAt(j);
            if (x != y) return Integer.compare(x, y);
            i += Character.charCount(x);
            j += Character.charCount(y);
        }
        return Integer.compare(a.length() - i, b.length() - j);
    };
}
