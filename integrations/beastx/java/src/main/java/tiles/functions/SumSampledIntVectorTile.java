package tiles.functions;

import dr.inference.model.Statistic;
import org.phylospec.ast.Expr;
import org.phylospec.domain.Int;
import org.phylospec.tiling.TypeToken;
import org.phylospec.tiling.tiles.GeneratorTile;
import org.phylospec.typeresolver.Stochasticity;
import org.phylospec.types.IntVector;
import tiling.BeastXState;
import tiling.params.BeastXParam;
import tiling.rpn.BeastXRPNCalculationResult;
import tiling.rpn.BeastXSumStatistic;

import java.util.IdentityHashMap;
import java.util.Set;

/**
 * {@code sum(Vector<Integer>)} of a sampled integer vector: a statistic that follows the vector's
 * parameter during the run, built the same way as {@link SumRealVectorTile}.
 */
public class SumSampledIntVectorTile extends GeneratorTile<BeastXRPNCalculationResult, BeastXState> {

    @Override
    public String getPhyloSpecGeneratorName() {
        return "sum";
    }

    GeneratorTileInput<IntVector<? extends Int>, BeastXState> vectorInput =
            new GeneratorTileInput<>("vector", Set.of(Stochasticity.STOCHASTIC));

    @Override
    public BeastXRPNCalculationResult applyTile(
            BeastXState beastState,
            IdentityHashMap<Expr.Variable, Integer> indexVariables
    ) {
        IntVector<? extends Int> vector =
                this.vectorInput.apply(beastState, indexVariables);

        if (!(vector instanceof BeastXParam beastXParam)) {
            throw new IllegalStateException("A sampled integer vector must be backed by a BEAST X parameter.");
        }

        Statistic vectorStatistic =
                beastXParam.getParameter();

        String sumId =
                beastState.getAvailableID("sum");

        BeastXSumStatistic sumStatistic =
                new BeastXSumStatistic(sumId, vectorStatistic);

        sumStatistic.setId(sumId);

        return BeastXRPNCalculationResult.from(
                sumStatistic,
                beastState
        );
    }

    @Override
    public TypeToken<?> getTypeToken() {
        return new TypeToken<BeastXRPNCalculationResult>() {};
    }
}
