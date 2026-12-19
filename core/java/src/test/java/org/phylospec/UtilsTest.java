package org.phylospec;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

public class UtilsTest {

    private static final List<String> NAMES = List.of("Normal", "LogNormal", "Yule", "log", "x");

    @Test
    public void misspelledNamesAreFound() {
        assertEquals(List.of("LogNormal"), Utils.findSimilar(NAMES, "LogNorml"));
        assertEquals(List.of("Normal"), Utils.findSimilar(NAMES, "Nromal"));
        assertEquals(List.of("Yule"), Utils.findSimilar(NAMES, "yul"));
        assertEquals(List.of("Yule"), Utils.findSimilar(NAMES, "Yuel"));
    }

    @Test
    public void unrelatedNamesAreNotFound() {
        assertEquals(List.of(), Utils.findSimilar(NAMES, "Foo"));
        assertEquals(List.of(), Utils.findSimilar(NAMES, "b"));
        assertEquals(List.of(), Utils.findSimilar(NAMES, "Dirichlet"));
    }

    @Test
    public void closestNamesComeFirst() {
        assertEquals(List.of("rate1", "rates"), Utils.findSimilar(List.of("rates", "rate1", "age"), "rate1"));
    }
}
