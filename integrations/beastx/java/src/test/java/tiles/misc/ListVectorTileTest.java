package tiles.misc;

import org.junit.jupiter.api.Test;
import org.phylospec.ast.AstNode;
import org.phylospec.ast.Expr;
import org.phylospec.tiling.TypeToken;
import org.phylospec.tiling.errors.FailedTilingAttempt;
import org.phylospec.tiling.tiles.Tile;
import org.phylospec.typeresolver.StochasticityResolver;
import tiling.BeastXState;

import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

/**
 * Checks that a vector literal is tiled once for each element type its elements share, without
 * trying every combination of element tiles, which grows exponentially with the length.
 */
public class ListVectorTileTest {

    @Test
    public void tilesLongVectorsOncePerCommonElementType() throws FailedTilingAttempt {
        Expr.Literal element = new Expr.Literal(0.05);
        Expr.Array array = new Expr.Array(Collections.nCopies(20, element));

        Set<Tile<?, BeastXState>> elementTiles =
                new LiteralTile<>().tryToTile(element, Map.of(), null, null);

        Set<Tile<?, BeastXState>> vectorTiles = assertTimeoutPreemptively(
                Duration.ofSeconds(5),
                () -> tile(array, Map.of(element, elementTiles))
        );

        Set<TypeToken<?>> expectedTypes = elementTiles.stream()
                .map(tile -> TypeToken.listOf(tile.getTypeToken()))
                .collect(Collectors.toSet());

        assertEquals(elementTiles.size(), vectorTiles.size());
        assertEquals(expectedTypes, vectorTiles.stream().map(Tile::getTypeToken).collect(Collectors.toSet()));
    }

    @Test
    public void keepsEveryCombinationWithinTheSameElementType() throws FailedTilingAttempt {
        Expr.Literal first = new Expr.Literal(1.0);
        Expr.Literal second = new Expr.Literal(2.0);
        Expr.Array array = new Expr.Array(List.of(first, second));
        TypeToken<Double> doubleType = new TypeToken<>() {};

        Set<Tile<?, BeastXState>> firstTiles =
                Set.of(new LiteralTile<>(doubleType, 1.0, first), new LiteralTile<>(doubleType, 10.0, first));
        Set<Tile<?, BeastXState>> secondTiles =
                Set.of(new LiteralTile<>(doubleType, 2.0, second), new LiteralTile<>(doubleType, 20.0, second));

        Set<Tile<?, BeastXState>> vectorTiles = tile(array, Map.of(first, firstTiles, second, secondTiles));

        assertEquals(4, vectorTiles.size());
    }

    @Test
    public void rejectsElementsWithoutACommonType() {
        Expr.Literal text = new Expr.Literal("a");
        Expr.Literal number = new Expr.Literal(1.0);
        Expr.Array array = new Expr.Array(List.of(text, number));

        Map<AstNode, Set<Tile<?, BeastXState>>> inputTiles = Map.of(
                text, Set.of(new LiteralTile<>(new TypeToken<String>() {}, "a", text)),
                number, Set.of(new LiteralTile<>(new TypeToken<Double>() {}, 1.0, number))
        );

        assertThrows(FailedTilingAttempt.Rejected.class, () -> tile(array, inputTiles));
    }

    private static Set<Tile<?, BeastXState>> tile(
            Expr.Array array,
            Map<AstNode, Set<Tile<?, BeastXState>>> inputTiles
    ) throws FailedTilingAttempt {
        StochasticityResolver stochasticityResolver = new StochasticityResolver();
        array.accept(stochasticityResolver);

        return new ListVectorTile().tryToTile(array, inputTiles, null, stochasticityResolver);
    }
}
