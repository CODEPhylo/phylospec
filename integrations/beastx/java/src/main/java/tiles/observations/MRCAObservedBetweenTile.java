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
import tiles.functions.CladeTaxa;
import tiling.BeastXState;
import tiling.model.AgeCalibration;
import tiling.params.BeastXStatisticRealScalar;

import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

public class MRCAObservedBetweenTile extends TemplateTile<RealScalar<NonNegativeReal>, BeastXState> {

    @Override
    protected String getPhyloSpecTemplate() {
        return "Any x = mrca(clade=$clade, tree=$tree) observed between [$from, $to]";
    }

    TemplateTileInput<List<String>, BeastXState> cladeInput =
            new TemplateTileInput<>("$clade");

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
        List<String> clade =
                this.cladeInput.apply(beastState, indexVariables);

        TreeModel tree =
                this.treeInput.apply(beastState, indexVariables);

        RealScalar<?> from =
                this.fromInput.apply(beastState, indexVariables);

        RealScalar<?> to =
                this.toInput.apply(beastState, indexVariables);

        if (clade.isEmpty()) {
            throw new TileApplicationError(
                    this.getRootNode(),
                    "MRCA calibration requires at least one taxon.",
                    "Provide a non-empty clade.",
                    List.of("Age h = mrca(clade=[\"Homo_sapiens\", \"Pan\"], tree=tree) observed between [1.0, 10.0]")
            );
        }

        if (from.get() < 0.0 || to.get() < 0.0) {
            throw new TileApplicationError(
                    this.getRootNode(),
                    "MRCA calibration bounds must be non-negative.",
                    "Use calibration bounds greater than or equal to zero.",
                    List.of("Age h = mrca(clade=[\"Homo_sapiens\", \"Pan\"], tree=tree) observed between [1.0, 10.0]")
            );
        }

        if (from.get() > to.get()) {
            throw new TileApplicationError(
                    this.getRootNode(),
                    "MRCA calibration lower bound must not be greater than upper bound.",
                    "Use lower <= upper.",
                    List.of("Age h = mrca(clade=[\"Homo_sapiens\", \"Pan\"], tree=tree) observed between [1.0, 10.0]")
            );
        }

        UniformDistributionModel distributionModel =
                new UniformDistributionModel(
                        new Parameter.Default(from.get()),
                        new Parameter.Default(to.get())
                );

        DistributionLikelihood calibrationPrior =
                new DistributionLikelihood(distributionModel);

        TMRCAStatistic mrcaStatistic =
                CladeTaxa.mrcaStatistic(
                        this.getRootNode(),
                        tree,
                        clade,
                        "Age h = mrca(clade=[\"Homo_sapiens\", \"Pan\"], tree=tree) observed between [1.0, 10.0]"
                );

        // Each calibration has its own statistic id: two calibrations would otherwise write two
        // statistics (and taxon lists) with one id to XML.
        mrcaStatistic.setId(beastState.getAvailableID("mrcaAge"));

        calibrationPrior.addData(mrcaStatistic);

        beastState.addCalibrationPriorDistribution(
                calibrationPrior,
                "mrcaCalibration"
        );

        // The starting tree places the common ancestor inside the interval: the default tree may
        // put it elsewhere, which would make the initial posterior zero. A clade of every tip has
        // the root as its ancestor; a single tip's age is fixed by its date and is left alone.
        Set<String> tips =
                new HashSet<>(clade);

        AgeCalibration calibration =
                new AgeCalibration(from.get(), to.get());

        if (tips.size() == tree.getTaxonCount()) {
            beastState.addRootCalibration(tree, calibration);
        } else if (tips.size() > 1) {
            beastState.addCladeCalibration(tree, tips, calibration);
        }

        // The age can be logged by its PhyloSpec name, as for an assignment without a calibration.
        if (this.getRootNode() instanceof Stmt statement) {
            beastState.calculationNodesByPhyloSpecName.putIfAbsent(statement.getName(), mrcaStatistic);
        }

        // The age follows the tree during MCMC, as for mrca(clade, tree) without a calibration.
        return new BeastXStatisticRealScalar<>(
                mrcaStatistic,
                NonNegativeReal.INSTANCE,
                beastState.treePriorDistributions.containsKey(tree)
        );
    }
}