package tiles.observations;

import dr.evomodel.tree.TMRCAStatistic;
import dr.evomodel.tree.TreeModel;
import dr.inference.distribution.DistributionLikelihood;
import dr.inference.distribution.UniformDistributionModel;
import dr.inference.model.Parameter;
import org.phylospec.ast.Expr;
import org.phylospec.ast.Stmt;
import org.phylospec.domain.NonNegativeReal;
import org.phylospec.tiling.errors.TileApplicationError;
import org.phylospec.tiling.tiles.TemplateTile;
import org.phylospec.types.RealScalar;
import org.phylospec.typeresolver.Stochasticity;
import tiling.BeastXState;
import tiling.model.AgeCalibration;
import tiling.params.BeastXStatisticRealScalar;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

public class RootObservedBetweenTile extends TemplateTile<RealScalar<NonNegativeReal>, BeastXState> {

    @Override
    protected String getPhyloSpecTemplate() {
        return "Any x = rootAge(tree=$tree) observed between [$from, $to]";
    }

    TemplateTileInput<TreeModel, BeastXState> treeInput =
            new TemplateTileInput<>("$tree");

    // The bounds are copied into the calibration prior, so sampled bounds would be frozen.
    TemplateTileInput<RealScalar<?>, BeastXState> fromInput =
            new TemplateTileInput<>("$from", Set.of(Stochasticity.CONSTANT, Stochasticity.DETERMINISTIC));

    TemplateTileInput<RealScalar<?>, BeastXState> toInput =
            new TemplateTileInput<>("$to", Set.of(Stochasticity.CONSTANT, Stochasticity.DETERMINISTIC));

    @Override
    public RealScalar<NonNegativeReal> applyTile(
            BeastXState beastState,
            IdentityHashMap<Expr.Variable, Integer> indexVariables
    ) {
        TreeModel tree =
                this.treeInput.apply(beastState, indexVariables);

        RealScalar<?> from =
                this.fromInput.apply(beastState, indexVariables);

        RealScalar<?> to =
                this.toInput.apply(beastState, indexVariables);

        if (from.get() < 0.0 || to.get() < 0.0) {
            throw new TileApplicationError(
                    this.getRootNode(),
                    "Root age calibration bounds must be non-negative.",
                    "Use calibration bounds greater than or equal to zero.",
                    List.of("Age root = rootAge(tree=tree) observed between [1.0, 5.0]")
            );
        }

        if (from.get() > to.get()) {
            throw new TileApplicationError(
                    this.getRootNode(),
                    "Root age calibration lower bound must not be greater than upper bound.",
                    "Use lower <= upper.",
                    List.of("Age root = rootAge(tree=tree) observed between [1.0, 5.0]")
            );
        }

        UniformDistributionModel distributionModel =
                new UniformDistributionModel(
                        new Parameter.Default(from.get()),
                        new Parameter.Default(to.get())
                );

        DistributionLikelihood calibrationPrior =
                new DistributionLikelihood(distributionModel);

        TMRCAStatistic rootAgeStatistic;

        try {
            rootAgeStatistic =
                    new TMRCAStatistic(
                            "rootAge",
                            tree,
                            null,
                            false,
                            false
                    );
        } catch (Exception exception) {
            throw new TileApplicationError(
                    this.getRootNode(),
                    "Could not create a root age statistic for the tree.",
                    "Use a valid BEAST X tree model for rootAge(tree=tree).",
                    List.of("Age root = rootAge(tree=tree) observed between [1.0, 5.0]")
            );
        }

        // Each calibration has its own statistic id: two calibrations would otherwise write two
        // statistics (and taxon lists) with one id to XML.
        rootAgeStatistic.setId(beastState.getAvailableID("rootAge"));

        calibrationPrior.addData(rootAgeStatistic);

        beastState.addCalibrationPriorDistribution(
                calibrationPrior,
                "rootCalibration"
        );

        // The starting tree is placed inside the interval: its default root height would
        // otherwise make the calibration, and so the initial posterior, zero.
        beastState.addRootCalibration(tree, new AgeCalibration(from.get(), to.get()));

        // The age can be logged by its PhyloSpec name, as for an assignment without a calibration.
        if (this.getRootNode() instanceof Stmt statement) {
            beastState.calculationNodesByPhyloSpecName.putIfAbsent(statement.getName(), rootAgeStatistic);
        }

        // The root age follows the tree during MCMC, as for rootAge(tree) without a calibration.
        return new BeastXStatisticRealScalar<>(
                rootAgeStatistic,
                NonNegativeReal.INSTANCE,
                beastState.treePriorDistributions.containsKey(tree)
        );
    }
}