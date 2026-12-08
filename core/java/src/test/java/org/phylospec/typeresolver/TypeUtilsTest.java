package org.phylospec.typeresolver;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.phylospec.Utils;
import org.phylospec.ast.Expr;
import org.phylospec.components.ComponentLibrary;
import org.phylospec.components.ComponentResolver;

public class TypeUtilsTest {
    @Test
    public void testCovers() throws IOException {
        ComponentResolver componentResolver = buildComponentResolver();

        assertTrue(TypeUtils.covers(
                ResolvedType.fromString("Real", componentResolver).iterator().next(),
                ResolvedType.fromString("Real", componentResolver).iterator().next(),
                componentResolver));

        assertTrue(TypeUtils.covers(
                ResolvedType.fromString("Real", componentResolver).iterator().next(),
                ResolvedType.fromString("PositiveReal", componentResolver)
                        .iterator()
                        .next(),
                componentResolver));

        assertTrue(TypeUtils.covers(
                ResolvedType.fromString("Real", componentResolver).iterator().next(),
                ResolvedType.fromString("NonNegativeReal", componentResolver)
                        .iterator()
                        .next(),
                componentResolver));

        assertTrue(TypeUtils.covers(
                ResolvedType.fromString("Vector<Real>", componentResolver)
                        .iterator()
                        .next(),
                ResolvedType.fromString("Vector<PositiveReal>", componentResolver)
                        .iterator()
                        .next(),
                componentResolver));

        assertFalse(TypeUtils.covers(
                ResolvedType.fromString("PositiveReal", componentResolver)
                        .iterator()
                        .next(),
                ResolvedType.fromString("Real", componentResolver).iterator().next(),
                componentResolver));

        assertFalse(TypeUtils.covers(
                ResolvedType.fromString("Vector<PositiveReal>", componentResolver)
                        .iterator()
                        .next(),
                ResolvedType.fromString("Vector<Real>", componentResolver)
                        .iterator()
                        .next(),
                componentResolver));

        // integer hierarchy
        assertTrue(TypeUtils.covers(
                ResolvedType.fromString("Integer", componentResolver).iterator().next(),
                ResolvedType.fromString("NonNegativeInteger", componentResolver)
                        .iterator()
                        .next(),
                componentResolver));

        assertTrue(TypeUtils.covers(
                ResolvedType.fromString("Integer", componentResolver).iterator().next(),
                ResolvedType.fromString("PositiveInteger", componentResolver)
                        .iterator()
                        .next(),
                componentResolver));

        assertTrue(TypeUtils.covers(
                ResolvedType.fromString("NonNegativeInteger", componentResolver)
                        .iterator()
                        .next(),
                ResolvedType.fromString("PositiveInteger", componentResolver)
                        .iterator()
                        .next(),
                componentResolver));

        assertFalse(TypeUtils.covers(
                ResolvedType.fromString("PositiveInteger", componentResolver)
                        .iterator()
                        .next(),
                ResolvedType.fromString("Integer", componentResolver).iterator().next(),
                componentResolver));

        // Probability is a subtype of NonNegativeReal
        assertTrue(TypeUtils.covers(
                ResolvedType.fromString("NonNegativeReal", componentResolver)
                        .iterator()
                        .next(),
                ResolvedType.fromString("Probability", componentResolver)
                        .iterator()
                        .next(),
                componentResolver));

        assertTrue(TypeUtils.covers(
                ResolvedType.fromString("Real", componentResolver).iterator().next(),
                ResolvedType.fromString("Probability", componentResolver)
                        .iterator()
                        .next(),
                componentResolver));

        assertFalse(TypeUtils.covers(
                ResolvedType.fromString("Probability", componentResolver)
                        .iterator()
                        .next(),
                ResolvedType.fromString("PositiveReal", componentResolver)
                        .iterator()
                        .next(),
                componentResolver));

        // Integer and Real are unrelated
        assertFalse(TypeUtils.covers(
                ResolvedType.fromString("Real", componentResolver).iterator().next(),
                ResolvedType.fromString("Integer", componentResolver).iterator().next(),
                componentResolver));

        assertFalse(TypeUtils.covers(
                ResolvedType.fromString("Integer", componentResolver).iterator().next(),
                ResolvedType.fromString("Real", componentResolver).iterator().next(),
                componentResolver));

        // Simplex extends Vector<Probability>, so Vector<Probability> covers Simplex
        assertTrue(TypeUtils.covers(
                ResolvedType.fromString("Vector<Probability>", componentResolver)
                        .iterator()
                        .next(),
                ResolvedType.fromString("Simplex", componentResolver).iterator().next(),
                componentResolver));

        assertFalse(TypeUtils.covers(
                ResolvedType.fromString("Simplex", componentResolver).iterator().next(),
                ResolvedType.fromString("Vector<Probability>", componentResolver)
                        .iterator()
                        .next(),
                componentResolver));

        // Boolean is unrelated to numeric types
        assertFalse(TypeUtils.covers(
                ResolvedType.fromString("Boolean", componentResolver).iterator().next(),
                ResolvedType.fromString("Real", componentResolver).iterator().next(),
                componentResolver));

        assertFalse(TypeUtils.covers(
                ResolvedType.fromString("Real", componentResolver).iterator().next(),
                ResolvedType.fromString("Boolean", componentResolver).iterator().next(),
                componentResolver));
    }

    @Test
    public void testGetLowestCover() throws IOException {
        ComponentResolver componentResolver = buildComponentResolver();

        assertEquals(
                ResolvedType.fromString("Real", componentResolver).iterator().next(),
                TypeUtils.getLowestCover(
                        ResolvedType.fromString("Real", componentResolver)
                                .iterator()
                                .next(),
                        ResolvedType.fromString("NonNegativeReal", componentResolver)
                                .iterator()
                                .next(),
                        componentResolver));

        // NonNegativeReal is the lowest cover of PositiveReal and Probability
        assertEquals(
                ResolvedType.fromString("NonNegativeReal", componentResolver)
                        .iterator()
                        .next(),
                TypeUtils.getLowestCover(
                        ResolvedType.fromString("PositiveReal", componentResolver)
                                .iterator()
                                .next(),
                        ResolvedType.fromString("Probability", componentResolver)
                                .iterator()
                                .next(),
                        componentResolver));

        // NonNegativeReal is the lowest cover of PositiveReal and NonNegativeReal
        assertEquals(
                ResolvedType.fromString("NonNegativeReal", componentResolver)
                        .iterator()
                        .next(),
                TypeUtils.getLowestCover(
                        ResolvedType.fromString("PositiveReal", componentResolver)
                                .iterator()
                                .next(),
                        ResolvedType.fromString("NonNegativeReal", componentResolver)
                                .iterator()
                                .next(),
                        componentResolver));

        // NonNegativeInteger is the lowest cover of PositiveInteger and NonNegativeInteger
        assertEquals(
                ResolvedType.fromString("NonNegativeInteger", componentResolver)
                        .iterator()
                        .next(),
                TypeUtils.getLowestCover(
                        ResolvedType.fromString("PositiveInteger", componentResolver)
                                .iterator()
                                .next(),
                        ResolvedType.fromString("NonNegativeInteger", componentResolver)
                                .iterator()
                                .next(),
                        componentResolver));

        // covers with self returns self
        assertEquals(
                ResolvedType.fromString("PositiveReal", componentResolver)
                        .iterator()
                        .next(),
                TypeUtils.getLowestCover(
                        ResolvedType.fromString("PositiveReal", componentResolver)
                                .iterator()
                                .next(),
                        ResolvedType.fromString("PositiveReal", componentResolver)
                                .iterator()
                                .next(),
                        componentResolver));

        // the lowest cover of aliases is determined through their aliased types
        assertEquals(
                resolvedTypeNamed("NonNegativeReal", "NonNegativeReal", componentResolver),
                TypeUtils.getLowestCover(
                        resolvedTypeNamed("Rate", "Rate", componentResolver),
                        resolvedTypeNamed("Age", "Age", componentResolver),
                        componentResolver));

        // generic aliases preserve their resolved type parameters
        assertEquals(
                resolvedTypeNamed("Vector<Vector<Real>>", "Vector", componentResolver),
                TypeUtils.getLowestCover(
                        resolvedTypeNamed("Matrix<Real>", "Matrix", componentResolver),
                        resolvedTypeNamed("Vector<Vector<PositiveReal>>", "Vector", componentResolver),
                        componentResolver));
    }

    @Test
    public void testGetLowestCoverTypeSetOfManyDistinctLiterals() throws IOException {
        ComponentResolver componentResolver = buildComponentResolver();
        TypeResolver typeResolver = new TypeResolver(componentResolver);

        // 40 distinct numbers in (0, 1], each a Probability or a PositiveReal. Their values
        // differ, so the type sets are not duplicates, and there are 2^40 combinations.
        List<ResolvedTypeSet> typeSets = IntStream.rangeClosed(1, 40)
                .mapToObj(i -> typeResolver.visitLiteral(new Expr.Literal(i / 40.0)))
                .toList();

        ResolvedTypeSet lowestCovers = assertTimeoutPreemptively(
                Duration.ofSeconds(5), () -> TypeUtils.getLowestCoverTypeSet(typeSets, componentResolver));

        assertEquals(
                Set.of("Probability", "PositiveReal", "NonNegativeReal"),
                lowestCovers.stream().map(ResolvedType::getUnqualifiedName).collect(Collectors.toSet()));
    }

    @Test
    public void testGetLowestCoverTypeSetMatchesEveryCombination() throws IOException {
        ComponentResolver componentResolver = buildComponentResolver();
        TypeResolver typeResolver = new TypeResolver(componentResolver);

        // integer and real literals, with a repeated value, give overlapping type sets
        List<ResolvedTypeSet> typeSets = Stream.<Object>of(0.5, 2.0, 0.5, 1, 0, 3, 0.25)
                .map(value -> typeResolver.visitLiteral(new Expr.Literal(value)))
                .toList();

        ResolvedTypeSet expected = getLowestCoverOfEveryCombination(typeSets, componentResolver);
        ResolvedTypeSet actual = TypeUtils.getLowestCoverTypeSet(typeSets, componentResolver);

        assertFalse(expected.isEmpty());
        assertEquals(expected, actual);
    }

    /** Builds every combination of one type per type set and collects their lowest covers. */
    private static ResolvedTypeSet getLowestCoverOfEveryCombination(
            List<ResolvedTypeSet> typeSets, ComponentResolver componentResolver) {
        List<ResolvedTypeSet> distinctTypeSets = typeSets.stream().distinct().toList();

        ResolvedTypeSet lowestCovers = new ResolvedTypeSet();
        Utils.visitCombinations(distinctTypeSets, combination -> {
            ResolvedType lowestCover = TypeUtils.getLowestCover(combination, componentResolver);
            if (lowestCover != null) lowestCovers.add(lowestCover);
        });
        return lowestCovers;
    }

    private static ResolvedType resolvedTypeNamed(
            String typeString, String resolvedTypeName, ComponentResolver componentResolver) {
        return ResolvedType.fromString(typeString, componentResolver).stream()
                .filter(type -> type.getUnqualifiedName().equals(resolvedTypeName))
                .findFirst()
                .orElseThrow();
    }

    private static ComponentResolver buildComponentResolver() throws IOException {
        List<ComponentLibrary> componentLibraries = ComponentResolver.loadCoreComponentLibraries();
        return new ComponentResolver(componentLibraries);
    }
}
