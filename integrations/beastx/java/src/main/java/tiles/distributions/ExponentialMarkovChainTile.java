package tiles.distributions;

import dr.inference.model.Parameter;
import org.phylospec.ast.Expr;
import org.phylospec.domain.NonNegativeInt;
import org.phylospec.domain.PositiveReal;
import org.phylospec.tiling.errors.TileApplicationError;
import org.phylospec.tiling.tiles.GeneratorTile;
import org.phylospec.typeresolver.Stochasticity;
import org.phylospec.types.IntScalar;
import org.phylospec.types.RealScalar;
import tiling.BeastXState;
import tiling.model.BoundDistribution;
import tiling.model.ExponentialMarkovChainLikelihood;
import tiling.params.BeastXParameters;
import tiling.params.BeastXRealVectorParam;

import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.Set;

/**
 * A chain of positive values: x[1] ~ Exp(mean = initialMean) and x[i] ~ Exp(mean = x[i-1]).
 */
public class ExponentialMarkovChainTile extends GeneratorTile<
        BoundDistribution<BeastXRealVectorParam<PositiveReal>, ExponentialMarkovChainLikelihood>,
        BeastXState
        > {

    @Override
    public String getPhyloSpecGeneratorName() {
        return "ExponentialMarkovChain";
    }

    GeneratorTileInput<RealScalar<PositiveReal>, BeastXState> initialMeanInput =
            new GeneratorTileInput<>("initialMean");

    GeneratorTileInput<IntScalar<? extends NonNegativeInt>, BeastXState> numValuesInput =
            new GeneratorTileInput<>(
                    "numValues",
                    Set.of(Stochasticity.CONSTANT, Stochasticity.DETERMINISTIC)
            );

    @Override
    public BoundDistribution<BeastXRealVectorParam<PositiveReal>, ExponentialMarkovChainLikelihood> applyTile(
            BeastXState beastState,
            IdentityHashMap<Expr.Variable, Integer> indexVariables
    ) {
        Parameter initialMean =
                BeastXParameters.toParameter(this.initialMeanInput.apply(beastState, indexVariables));

        int numValues =
                this.numValuesInput.apply(beastState, indexVariables).get();

        if (numValues < 1) {
            throw new TileApplicationError(
                    "BEAST X cannot sample an empty ExponentialMarkovChain.",
                    "Use numValues >= 1."
            );
        }

        // Every value starts at the initial mean, as in BEAST 2.8.
        double[] defaultValues = new double[numValues];
        Arrays.fill(defaultValues, initialMean.getParameterValue(0));

        Parameter defaultParameter = new Parameter.Default(defaultValues);
        defaultParameter.addBounds(new Parameter.DefaultBounds(Double.POSITIVE_INFINITY, 0.0, numValues));

        // ExponentialMarkovModel takes its chain in the constructor, so the likelihood is built
        // once the parameter of the values is known.
        return new BoundDistribution<>(
                new BeastXRealVectorParam<>(defaultParameter, PositiveReal.INSTANCE),
                values -> new ExponentialMarkovChainLikelihood(initialMean, values.getParameter())
        );
    }
}
