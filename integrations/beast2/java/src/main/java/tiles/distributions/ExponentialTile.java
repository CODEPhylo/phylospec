package tiles.distributions;

import beast.base.spec.domain.NonNegativeReal;
import beast.base.spec.domain.PositiveReal;
import beast.base.spec.inference.distribution.Exponential;
import beast.base.spec.inference.parameter.RealScalarParam;
import beast.base.spec.type.RealScalar;
import beastconfig.BEASTState;
import beastconfig.OperatorSelector;
import java.util.IdentityHashMap;
import org.phylospec.ast.Expr;
import org.phylospec.tiling.tiles.GeneratorTile;
import tiling.BoundDistribution;
import tiling.ReciprocalValue;

public class ExponentialTile
        extends GeneratorTile<BoundDistribution<RealScalarParam<PositiveReal>, Exponential>, BEASTState> {

    @Override
    public String getPhyloSpecGeneratorName() {
        return "Exponential";
    }

    GeneratorTileInput<RealScalar<PositiveReal>, BEASTState> rateInput = new GeneratorTileInput<>("rate");

    @Override
    public BoundDistribution<RealScalarParam<PositiveReal>, Exponential> applyTile(
            BEASTState beastState, IdentityHashMap<Expr.Variable, Integer> indexVariables) {
        RealScalar<PositiveReal> rate = this.rateInput.apply(beastState, indexVariables);

        // Convert the conditional distribution's parameterization without
        // replacing the sampled rate or changing its prior.
        ReciprocalValue mean = new ReciprocalValue();
        beastState.setInput(mean, mean.rateInput, rate);

        Exponential distribution = new Exponential();
        beastState.setInput(distribution, distribution.meanInput, mean);

        // The core library declares Exponential as Distribution<PositiveReal>, so the value can be
        // passed to PositiveReal arguments. BEAST's Exponential takes the wider NonNegativeReal.
        RealScalarParam<PositiveReal> defaultState = new RealScalarParam<>(1.0, PositiveReal.INSTANCE);

        return new BoundDistribution<>(
                distribution,
                defaultState,
                stateNode -> beastState.setInput(distribution, distribution.paramInput, asNonNegative(stateNode)),
                OperatorSelector::getDefaultOperators);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static RealScalar<NonNegativeReal> asNonNegative(RealScalar<PositiveReal> value) {
        return (RealScalar) value;
    }
}
