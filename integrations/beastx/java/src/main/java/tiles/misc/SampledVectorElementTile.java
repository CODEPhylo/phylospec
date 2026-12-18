package tiles.misc;

import dr.inference.model.Parameter;
import org.phylospec.ast.Expr;
import org.phylospec.domain.Int;
import org.phylospec.tiling.TypeToken;
import org.phylospec.tiling.errors.TileApplicationError;
import org.phylospec.tiling.tiles.AstNodeTile;
import org.phylospec.types.IntScalar;
import org.phylospec.types.Vector;
import org.phylospec.typeresolver.Stochasticity;
import tiling.BeastXState;
import tiling.params.BeastXParam;
import tiling.rpn.BeastXRPNCalculationResult;
import tiling.rpn.BeastXVectorElement;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

/**
 * Tiles {@code x[i]} for a sampled vector {@code x} into a live view of that element, like
 * BEAST 2.8's {@code VectorElement}.
 *
 * <p>{@link IndexedTile} indexes lists of objects built once. A sampled vector is one BEAST X
 * parameter whose values change during the run, so its element is a {@link BeastXVectorElement}
 * that reads the parameter. The element is returned as a calculation, so it can be logged or
 * used in computed values such as {@code log(x[1])}, but not passed to a distribution.</p>
 */
public class SampledVectorElementTile
        extends AstNodeTile<BeastXRPNCalculationResult, Expr.Index, BeastXState> {

    AstNodeTileInput<Vector<?, ?>, Expr.Index, BeastXState> vectorInput =
            new AstNodeTileInput<>(
                    "vector",
                    expr -> expr.object,
                    Set.of(Stochasticity.STOCHASTIC)
            );

    // The element is chosen once while building the model, so a sampled index would be frozen.
    AstNodeTileInput<? extends IntScalar<? extends Int>, Expr.Index, BeastXState> indexInput =
            new AstNodeTileInput<>(
                    "index",
                    expr -> expr.indices.getFirst(),
                    Set.of(Stochasticity.CONSTANT, Stochasticity.DETERMINISTIC)
            );

    @Override
    public BeastXRPNCalculationResult applyTile(
            BeastXState beastState,
            IdentityHashMap<Expr.Variable, Integer> indexVariables
    ) {
        if (this.getRootNode().indices.size() != 1) {
            throw new TileApplicationError(
                    this.getRootNode(),
                    "A vector takes one index.",
                    "Use x[i].",
                    List.of("x[1]")
            );
        }

        Vector<?, ?> vector =
                this.vectorInput.apply(beastState, indexVariables);

        if (!(vector instanceof BeastXParam beastXParam)) {
            throw new TileApplicationError(
                    this.getRootNode(),
                    "BEAST X can only index a sampled vector that is drawn from a distribution.",
                    "Index the drawn vector itself, such as x[1] after x ~ Dirichlet(...).",
                    List.of("x[1]")
            );
        }

        int index =
                this.indexInput.apply(beastState, indexVariables).get();

        IndexedTile.checkIndex(this.getRootNode(), index, Math.toIntExact(vector.size()));

        Parameter parameter =
                beastXParam.getParameter();

        // index - 1 because PhyloSpec uses 1-based indexing.
        BeastXVectorElement element =
                new BeastXVectorElement(parameter, index - 1);

        element.setId(beastState.getAvailableID(parameter.getId() + "_" + index));

        return BeastXRPNCalculationResult.from(element, beastState);
    }

    @Override
    public TypeToken<?> getTypeToken() {
        return new TypeToken<BeastXRPNCalculationResult>() {};
    }
}
