package tiles.trees;

import dr.evolution.util.Taxa;
import dr.evomodel.speciation.SpeciationLikelihood;
import dr.evomodel.tree.DefaultTreeModel;
import org.phylospec.ast.AstNode;
import org.phylospec.ast.Expr;
import org.phylospec.domain.NonNegativeReal;
import org.phylospec.domain.PositiveReal;
import org.phylospec.domain.UnitInterval;
import org.phylospec.tiling.errors.FailedTilingAttempt;
import org.phylospec.tiling.tiles.GeneratorTile;
import org.phylospec.tiling.tiles.Tile;
import org.phylospec.typeresolver.StochasticityResolver;
import org.phylospec.typeresolver.VariableResolver;
import org.phylospec.types.RealScalar;
import tiling.BeastXState;
import tiling.model.BoundDistribution;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;

/**
 * {@code FossilizedBirthDeath}, which BEAST X does not support yet.
 *
 * <p>PhyloSpec conditions the process on the number of taxa and the root age. BEAST X's
 * fossilized birth-death model is conditioned on an origin instead. The tile declares the
 * arguments of both overloads so that a matching call is rejected during tiling with this reason,
 * which {@code check} reports as well.</p>
 */
public class FossilizedBirthDeathTile extends GeneratorTile<
        BoundDistribution<DefaultTreeModel, SpeciationLikelihood>,
        BeastXState
        > {

    private static final String UNSUPPORTED =
            "BEAST X does not support FossilizedBirthDeath yet: its fossilized birth-death model is"
                    + " conditioned on an origin, not on the number of taxa and the root age as PhyloSpec defines it.";

    @Override
    public String getPhyloSpecGeneratorName() {
        return "FossilizedBirthDeath";
    }

    GeneratorTileInput<RealScalar<? extends PositiveReal>, BeastXState> speciationRateInput =
            new GeneratorTileInput<>("speciationRate", false);

    GeneratorTileInput<RealScalar<? extends PositiveReal>, BeastXState> extinctionRateInput =
            new GeneratorTileInput<>("extinctionRate", false);

    GeneratorTileInput<RealScalar<? extends PositiveReal>, BeastXState> diversificationRateInput =
            new GeneratorTileInput<>("diversificationRate", false);

    GeneratorTileInput<RealScalar<? extends PositiveReal>, BeastXState> turnoverInput =
            new GeneratorTileInput<>("turnover", false);

    GeneratorTileInput<RealScalar<? extends PositiveReal>, BeastXState> serialSamplingRateInput =
            new GeneratorTileInput<>("serialSamplingRate");

    GeneratorTileInput<RealScalar<UnitInterval>, BeastXState> samplingProbabilityInput =
            new GeneratorTileInput<>("samplingProbability", false);

    GeneratorTileInput<RealScalar<? extends NonNegativeReal>, BeastXState> rootAgeInput =
            new GeneratorTileInput<>("rootAge", false);

    GeneratorTileInput<Taxa, BeastXState> taxaInput =
            new GeneratorTileInput<>("taxa");

    @Override
    public Set<Tile<?, BeastXState>> tryToTile(
            AstNode node,
            Map<AstNode, Set<Tile<?, BeastXState>>> inputTiles,
            VariableResolver variableResolver,
            StochasticityResolver stochasticityResolver
    ) throws FailedTilingAttempt {
        // Other calls and wrong arguments fail as usual; a matching call is rejected.
        super.tryToTile(node, inputTiles, variableResolver, stochasticityResolver);

        throw new FailedTilingAttempt.Rejected(UNSUPPORTED);
    }

    @Override
    public BoundDistribution<DefaultTreeModel, SpeciationLikelihood> applyTile(
            BeastXState beastState,
            IdentityHashMap<Expr.Variable, Integer> indexVariables
    ) {
        throw new UnsupportedOperationException(UNSUPPORTED);
    }
}
