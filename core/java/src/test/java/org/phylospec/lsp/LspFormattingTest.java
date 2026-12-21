package org.phylospec.lsp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.eclipse.lsp4j.Position;
import org.eclipse.lsp4j.Range;
import org.eclipse.lsp4j.TextEdit;
import org.junit.jupiter.api.Test;

public class LspFormattingTest {

    @Test
    public void testReplacesTheWholeDocument() {
        String content = "Real   x=1\r\ndata {\nReal y = 2\n}";

        List<TextEdit> edits = LspDocument.computeFormattingEdits(content);

        assertEquals(1, edits.size());
        assertEquals(
                new Range(new Position(0, 0), new Position(3, 1)),
                edits.getFirst().getRange());
        assertEquals(
                "Real x = 1\n\ndata {\n    Real y = 2\n}\n", edits.getFirst().getNewText());
    }

    @Test
    public void testEndsAfterTrailingLineBreak() {
        List<TextEdit> edits = LspDocument.computeFormattingEdits("Real   x=1\n");

        assertEquals(new Position(1, 0), edits.getFirst().getRange().getEnd());
    }

    @Test
    public void testReturnsNoEditsForFormattedDocuments() {
        assertTrue(LspDocument.computeFormattingEdits("Real x = 1\n").isEmpty());
    }

    @Test
    public void testReturnsNoEditsForDocumentsWithSyntaxErrors() {
        assertTrue(LspDocument.computeFormattingEdits("Real x = (1 +\n").isEmpty());
    }
}
