package org.phylospec.formatter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

public class FormatterTest {

    /* whitespace within statements */

    @Test
    public void testNormalizesSpacesWithinStatements() {
        assertFormatted("""
                use   phylospec.io
                Real   x=10
                Real y   ~Normal( mean = x , sd=1.0 )
                Real z = -x+  (x*2) / 3
                Integer i = x [ 1 , 2 ]
                Vector<Integer> r = 1 : 10
                Real<> e = 1
                """, """
                use phylospec.io
                Real x = 10
                Real y ~ Normal(mean=x, sd=1.0)
                Real z = -x + (x * 2) / 3
                Integer i = x[1, 2]
                Vector<Integer> r = 1:10
                Real<> e = 1
                """);
    }

    @Test
    public void testOmitsArgumentNamesRepeatedByTheVariable() {
        assertFormatted("""
                Tree tree ~ Yule(birthRate=birthRate, taxa = taxa)
                Alignment a ~ PhyloCTMC(tree=tree, qMatrix=HKY(kappa=kappa), siteRates=rates)
                Real x ~ Normal(mean=mean[1], sd~sd, rate=rate + 1)
                Real y = f(x=x)
                """, """
                Tree tree ~ Yule(birthRate, taxa)
                Alignment a ~ PhyloCTMC(
                    tree, qMatrix=HKY(kappa), siteRates=rates
                )
                Real x ~ Normal(mean=mean[1], sd~sd, rate=rate + 1)
                Real y = f(x)
                """);
    }

    @Test
    public void testKeepsLiteralsAsWritten() {
        assertFormatted("""
                Real a = 1_000.5e-3
                Age b = 10   Myr
                Age c = 3Ma
                String d = "with   spaces  "
                String e = "file_${seed}.nex"
                Real f = $tmpl + $$opt
                Boolean g = !true
                """, """
                Real a = 1_000.5e-3
                Age b = 10 Myr
                Age c = 3Ma
                String d = "with   spaces  "
                String e = "file_${seed}.nex"
                Real f = $tmpl + $$opt
                Boolean g = !true
                """);
    }

    @Test
    public void testFormatsIndexedAndObservedStatements() {
        assertFormatted("""
                Real   x ~ Exponential(1.0)   observed between [ 20.0,30.0 ]
                Real y[i,j] ~ Normal(mean=0.0, sd=1.0)   observed as 1.0 for i in 1:10   for j in 1:2
                Real z ~ Normal(mean=0.0, sd=1.0) observed\tas 3.0
                """, """
                Real x ~ Exponential(1.0) observed between [20.0, 30.0]
                Real y[i, j] ~ Normal(
                    mean=0.0, sd=1.0
                ) observed as 1.0 for i in 1:10 for j in 1:2
                Real z ~ Normal(mean=0.0, sd=1.0) observed as 3.0
                """);
    }

    /* line breaking */

    @Test
    public void testJoinsStatementsWhichFitOntoOneLine() {
        assertFormatted("""
                Tree tree ~ Yule(
                    birthRate=1.0,
                    taxa=taxa
                )
                Vector<Real> v = [
                    1.0,
                    2.0,
                ]
                """, """
                Tree tree ~ Yule(birthRate=1.0, taxa)
                Vector<Real> v = [1.0, 2.0]
                """);
    }

    @Test
    public void testBreaksLongCallsIntoOneArgumentPerLine() {
        assertFormatted("""
                Alignment alignment ~ PhyloCTMC(tree=tree, qMatrix=HKY(kappa=kappa, baseFrequencies=frequencies), siteRates=rates, branchRates=clock)
                """, """
                Alignment alignment ~ PhyloCTMC(
                    tree,
                    qMatrix=HKY(kappa, baseFrequencies=frequencies),
                    siteRates=rates,
                    branchRates=clock
                )
                """, 80);
    }

    @Test
    public void testBreaksNestedCallsOnlyWhereNeeded() {
        assertFormatted("""
                Tree tree ~ Yule(birthRate~LogNormal(logMean=0.0, logSd=1.0), taxa=taxa(alignment), rootAge=10.0 Myr)
                """, """
                Tree tree ~ Yule(
                    birthRate~LogNormal(
                        logMean=0.0, logSd=1.0
                    ),
                    taxa=taxa(alignment),
                    rootAge=10.0 Myr
                )
                """, 30);
    }

    @Test
    public void testFillsLinesWithShortArrayItems() {
        assertFormatted("""
                Vector<Real> v = [1.0, 2.0, 3.0, 4.0, 5.0, 6.0, 7.0, 8.0, 9.0, 10.0, 11.0, 12.0, 13.0, -14.0]
                """, """
                Vector<Real> v = [
                    1.0, 2.0, 3.0, 4.0, 5.0, 6.0, 7.0,
                    8.0, 9.0, 10.0, 11.0, 12.0, 13.0,
                    -14.0
                ]
                """, 40);
    }

    @Test
    public void testKeepsEmptyLinesBetweenItems() {
        assertFormatted("""
                Vector<Real> v = [
                    1.0,

                    2.0,
                    3.0,


                    4.0
                ]
                """, """
                Vector<Real> v = [
                    1.0,

                    2.0,
                    3.0,

                    4.0
                ]
                """);
    }

    @Test
    public void testNeverBreaksMultiLineStrings() {
        assertFormatted("""
                String s = "first line
                  second line  "
                """, """
                String s = "first line
                  second line  "
                """);
    }

    /* blocks and empty lines */

    @Test
    public void testIndentsBlocks() {
        assertFormatted("""
                PositiveReal outside = 1.0
                data {
                Integer n = 10
                        Real x = 2.5
                }
                model {
                  Real y ~ Normal(mean=outside, sd=x)
                }
                revbayes {
                    Integer moves = 5
                }
                """, """
                PositiveReal outside = 1.0

                data {
                    Integer n = 10
                    Real x = 2.5
                }

                model {
                    Real y ~ Normal(mean=outside, sd=x)
                }

                revbayes {
                    Integer moves = 5
                }
                """);
    }

    @Test
    public void testBreaksLinesWithinBlocksAtTheIndentation() {
        assertFormatted("""
                model {
                    Tree tree ~ Yule(birthRate=1.0, taxa=taxa(alignment))
                }
                """, """
                model {
                    Tree tree ~ Yule(
                        birthRate=1.0,
                        taxa=taxa(alignment)
                    )
                }
                """, 40);
    }

    @Test
    public void testCollapsesEmptyLines() {
        assertFormatted("""


                Real x = 1



                Real y = 2
                model {

                    Real z = 3


                    Real w = 4

                }


                """, """
                Real x = 1

                Real y = 2

                model {
                    Real z = 3

                    Real w = 4
                }
                """);
    }

    @Test
    public void testFormatsEmptyBlocks() {
        assertFormatted("""
                data {

                }
                model {
                }
                """, """
                data {
                }

                model {
                }
                """);
    }

    @Test
    public void testFormatsEmptyScripts() {
        assertFormatted("", "");
        assertFormatted("\n\n  \n", "");
    }

    /* comments */

    @Test
    public void testKeepsCommentsBetweenStatements() {
        assertFormatted("""
                 // comment 1
                Real x = 5   // comment 2
                  // comment 3

                // comment 4
                Real y = 5
                // comment 5""", """
                // comment 1
                Real x = 5 // comment 2
                // comment 3

                // comment 4
                Real y = 5
                // comment 5
                """);
    }

    @Test
    public void testKeepsCommentsInBlocks() {
        assertFormatted("""
                // the data
                data { // data block
                // first
                       Real x = 5  // trailing
                    // last
                } // end of data
                // the model
                model {
                  // only a comment
                }
                """, """
                // the data
                data { // data block
                    // first
                    Real x = 5 // trailing
                    // last
                } // end of data

                // the model
                model {
                    // only a comment
                }
                """);
    }

    @Test
    public void testKeepsCommentsInCalls() {
        assertFormatted("""
                Real z = log( // after opening
                // leading
                x=10 // trailing
                // before closing
                ) // after statement
                """, """
                Real z = log( // after opening
                    // leading
                    x=10 // trailing
                    // before closing
                ) // after statement
                """);
    }

    @Test
    public void testCommentsForceLineBreaks() {
        assertFormatted("""
                Real a = f(x=1, // one
                y=2)
                Real b = empty(
                    // nothing here
                )
                Vector<Real> c = [1.0, // one
                    2.0]
                """, """
                Real a = f(
                    x=1, // one
                    y=2
                )
                Real b = empty(
                    // nothing here
                )
                Vector<Real> c = [
                    1.0, // one
                    2.0
                ]
                """);
    }

    @Test
    public void testKeepsCommentsWithinExpressions() {
        assertFormatted("""
                Real z = (
                    1 + // trailing
                    2 +
                    // leading
                    3
                )
                Real i = x[ // index
                    1]
                """, """
                Real z = (
                    1 + 2 + // trailing
                    // leading
                    3
                )
                Real i = x[1] // index
                """);
    }

    @Test
    public void testKeepsCommentsInsideNestedCalls() {
        assertFormatted("""
                Vector<Real> y = [
                    // in-array comment
                    10.0,
                    exp(
                        // in-function comment
                        x=10
                    )
                ]
                """, """
                Vector<Real> y = [
                    // in-array comment
                    10.0,
                    exp(
                        // in-function comment
                        x=10
                    )
                ]
                """);
    }

    /* line endings and errors */

    @Test
    public void testHandlesWindowsLineEndings() {
        assertFormatted("Real x = 1\r\n\r\n\r\n// comment\r\nReal y = 2 // trailing\r\n", """
                Real x = 1

                // comment
                Real y = 2 // trailing
                """);
    }

    @Test
    public void testRejectsScriptsWithSyntaxErrors() {
        FormatterException exception =
                assertThrows(FormatterException.class, () -> new Formatter().format("Real x = (1 + \n"));
        assertFalse(exception.getErrors().isEmpty());

        assertThrows(FormatterException.class, () -> new Formatter().format("data {\nReal x = 1\n"));
        assertThrows(FormatterException.class, () -> new Formatter().format("Real x = 1;\n"));
    }

    /* helper methods */

    private static void assertFormatted(String source, String expected) {
        assertFormatted(source, expected, Formatter.DEFAULT_MAX_WIDTH);
    }

    private static void assertFormatted(String source, String expected, int maxWidth) {
        Formatter formatter = new Formatter(maxWidth);

        try {
            String formatted = formatter.format(source);
            assertEquals(expected, formatted);
            assertEquals(expected, formatter.format(formatted), "The formatter is not idempotent.");
        } catch (FormatterException e) {
            throw new AssertionError(e);
        }
    }
}
