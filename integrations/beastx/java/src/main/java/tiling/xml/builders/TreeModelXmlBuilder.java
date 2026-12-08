package tiling.xml.builders;

import dr.evolution.util.Date;
import dr.evolution.util.Taxon;
import dr.evolution.util.TaxonList;
import dr.evomodel.coalescent.CoalescentLikelihood;
import dr.evomodel.coalescent.demographicmodel.ConstantPopulationModel;
import dr.evomodel.coalescent.demographicmodel.DemographicModel;
import dr.evomodel.coalescent.demographicmodel.ExponentialGrowthModel;
import dr.evomodel.coalescent.demographicmodel.PiecewisePopulationModel;
import dr.evomodel.tree.TreeModel;
import dr.inference.model.AbstractModelLikelihood;
import tiling.BeastXState;
import tiling.model.AgeCalibration;
import tiling.model.StartingTreeSpec;
import tiling.xml.XmlElement;
import tiling.xml.XmlPlan;

import java.util.Map;
import java.util.Set;

/**
 * Adds tree, taxon, and starting-tree XML definitions to an XML plan.
 */
public class TreeModelXmlBuilder {

    public void addTreeDefinitions(
            XmlPlan plan,
            BeastXState state,
            TreeModel treeModel,
            AbstractModelLikelihood treePrior,
            Set<String> emittedTaxonIds
    ) {
        addTaxonDefinitions(plan, state, treeModel, emittedTaxonIds);

        plan.add(
                XmlPlan.Section.STARTING_TREES,
                startingTreeDefinition(state, treeModel, treePrior)
        );

        plan.add(
                XmlPlan.Section.TREE_MODELS,
                treeModelDefinition(state, treeModel, treePrior)
        );
    }

    /**
     * Writes a fixed tree, such as Tree tree = fromNewick(...), that has no prior. Its node heights
     * come from the Newick branch lengths (usingHeights): without it, BEAST X would move every tip
     * to height 0 and change the branch lengths of a non-ultrametric tree.
     */
    public void addFixedTreeDefinitions(
            XmlPlan plan,
            BeastXState state,
            TreeModel treeModel,
            Set<String> emittedTaxonIds
    ) {
        addTaxonDefinitions(plan, state, treeModel, emittedTaxonIds);

        plan.add(
                XmlPlan.Section.STARTING_TREES,
                XmlElement.element("newick")
                        .withId(startingTreeId(treeModel))
                        .withAttribute("units", "years")
                        .withAttribute("usingDates", "false")
                        .withAttribute("usingHeights", "true")
                        .withText(ensureTrailingSemicolon(treeModel.getNewick()))
        );

        plan.add(
                XmlPlan.Section.TREE_MODELS,
                treeModelDefinition(state, treeModel, null)
        );
    }

    private void addTaxonDefinitions(
            XmlPlan plan,
            BeastXState state,
            TreeModel treeModel,
            Set<String> emittedTaxonIds
    ) {
        TaxonList taxa =
                taxaInGivenOrder(state, treeModel);

        for (int i = 0; i < taxa.getTaxonCount(); i++) {
            Taxon taxon =
                    taxa.getTaxon(i);

            String taxonId =
                    taxon.getId();

            if (taxonId == null || taxonId.isBlank()) {
                throw new IllegalArgumentException("Cannot serialize unnamed BEAST X taxon.");
            }

            if (!emittedTaxonIds.add(taxonId)) {
                continue;
            }

            plan.add(
                    XmlPlan.Section.TAXA,
                    taxonDefinition(taxon)
            );
        }
    }

    private XmlElement taxonDefinition(Taxon taxon) {
        XmlElement taxonElement =
                XmlElement.element("taxon")
                        .withId(taxon.getId());

        Date date =
                taxon.getDate();

        if (date == null) {
            return taxonElement;
        }

        return taxonElement.withChild(
                XmlElement.element("date")
                        .withAttribute("value", format(date.getTimeValue()))
                        .withAttribute("direction", "backwards")
                        .withAttribute("units", "years")
        );
    }

    /**
     * The starting tree, rescaled into the tree's calibrations if it has any: BEAST X starts from
     * it as it is, and a calibrated node outside its calibration makes the initial posterior zero.
     */
    private XmlElement startingTreeDefinition(
            BeastXState state,
            TreeModel treeModel,
            AbstractModelLikelihood treePrior
    ) {
        AgeCalibration calibration =
                state.rootCalibrations.get(treeModel);

        Map<Set<String>, AgeCalibration> cladeCalibrations =
                state.cladeCalibrations.getOrDefault(treeModel, Map.of());

        if (!cladeCalibrations.isEmpty()) {
            return cladeCalibratedStartingTreeDefinition(treeModel, calibration, cladeCalibrations);
        }

        if (calibration == null) {
            return unscaledStartingTreeDefinition(state, treeModel, treePrior, startingTreeId(treeModel));
        }

        // rescaledTree keeps the topology of the tree inside it, sets the root to this height
        // and spaces the other internal nodes between the root and the tips.
        return XmlElement.element("rescaledTree")
                .withId(startingTreeId(treeModel))
                .withAttribute("height", format(startingRootHeight(treeModel, calibration)))
                .withChild(
                        unscaledStartingTreeDefinition(
                                state,
                                treeModel,
                                treePrior,
                                treeId(treeModel) + "_unscaledStartingTree"
                        )
                );
    }

    /**
     * The starting tree of a tree with calibrated clades. The default topology need not have the
     * clades monophyletic, which rescaledTree requires to set their heights, so it is replaced by
     * one that has (see CalibratedStartingTree).
     */
    private static XmlElement cladeCalibratedStartingTreeDefinition(
            TreeModel treeModel,
            AgeCalibration rootCalibration,
            Map<Set<String>, AgeCalibration> cladeCalibrations
    ) {
        CalibratedStartingTree startingTree =
                CalibratedStartingTree.of(treeModel, rootCalibration, cladeCalibrations);

        XmlElement rescaledTree =
                XmlElement.element("rescaledTree")
                        .withId(startingTreeId(treeModel))
                        .withAttribute("height", format(startingTree.rootHeight()))
                        .withChild(
                                XmlElement.element("newick")
                                        .withId(treeId(treeModel) + "_unscaledStartingTree")
                                        .withAttribute("units", "years")
                                        .withAttribute("usingDates", Boolean.toString(hasDatedTips(treeModel)))
                                        .withAttribute("usingHeights", "false")
                                        .withText(ensureTrailingSemicolon(startingTree.newick()))
                        );

        int index =
                1;

        for (CalibratedStartingTree.Clade clade : startingTree.clades()) {
            XmlElement taxa =
                    XmlElement.element("taxa")
                            .withId(treeId(treeModel) + "_startingClade" + index++);

            for (String tip : clade.tips()) {
                taxa = taxa.withChild(XmlElement.ref("taxon", tip));
            }

            rescaledTree = rescaledTree.withChild(
                    XmlElement.element("clade")
                            .withAttribute("height", format(clade.height()))
                            .withChild(taxa)
            );
        }

        return rescaledTree;
    }

    /**
     * The middle of the part of the calibration above the oldest tip, so that the root is above
     * every tip and the operators can move it either way.
     */
    private static double startingRootHeight(TreeModel treeModel, AgeCalibration calibration) {
        double oldestTipAge =
                oldestTipAge(treeModel);

        if (calibration.upper() <= oldestTipAge) {
            throw new IllegalArgumentException(
                    "The root age calibration [" + format(calibration.lower()) + ", "
                            + format(calibration.upper()) + "] of tree " + treeId(treeModel)
                            + " is not above its oldest tip, of age " + format(oldestTipAge) + "."
            );
        }

        return (Math.max(calibration.lower(), oldestTipAge) + calibration.upper()) / 2.0;
    }

    /** Tip dates are ages before the youngest tip (see taxonDefinition). */
    private static double oldestTipAge(TreeModel treeModel) {
        double oldest =
                0.0;

        for (int i = 0; i < treeModel.getTaxonCount(); i++) {
            Date date =
                    treeModel.getTaxon(i).getDate();

            if (date != null) {
                oldest =
                        Math.max(oldest, date.getTimeValue());
            }
        }

        return oldest;
    }

    private XmlElement unscaledStartingTreeDefinition(
            BeastXState state,
            TreeModel treeModel,
            AbstractModelLikelihood treePrior,
            String id
    ) {
        StartingTreeSpec startingTreeSpec =
                state.startingTreeSpecs.getOrDefault(
                        treeModel,
                        StartingTreeSpec.fixedNewick()
                );

        if (startingTreeSpec.type() == StartingTreeSpec.Type.COALESCENT_SIMULATOR) {
            if (!(treePrior instanceof CoalescentLikelihood coalescentLikelihood)) {
                throw new IllegalArgumentException(
                        "BEAST X coalescentSimulator starting trees require a Coalescent tree prior."
                );
            }

            return coalescentSimulatorDefinition(startingTreeSpec.taxa(), treeModel, coalescentLikelihood, id);
        }

        boolean hasDatedTips =
                hasDatedTips(treeModel);

        return XmlElement.element("newick")
                .withId(id)
                .withAttribute("units", "years")
                .withAttribute("usingDates", Boolean.toString(hasDatedTips))
                .withAttribute("usingHeights", "false")
                .withText(ensureTrailingSemicolon(treeModel.getNewick()));
    }

    private XmlElement coalescentSimulatorDefinition(
            TaxonList taxa,
            TreeModel treeModel,
            CoalescentLikelihood coalescentLikelihood,
            String id
    ) {
        return XmlElement.element("coalescentSimulator")
                .withId(id)
                .withChild(taxaContainer(taxa, treeModel))
                .withChild(
                        XmlElement.ref(
                                coalescentModelTag(coalescentLikelihood.getDemoModel()),
                                treePriorModelId(coalescentLikelihood)
                        )
                );
    }

    private XmlElement taxaContainer(TaxonList taxa, TreeModel treeModel) {
        XmlElement container =
                XmlElement.element("taxa")
                        .withId(treeId(treeModel) + "_startingTaxa");

        for (int i = 0; i < taxa.getTaxonCount(); i++) {
            container =
                    container.withChild(XmlElement.ref("taxon", taxa.getTaxon(i).getId()));
        }

        return container;
    }

    /**
     * The tree's taxa in the order they were given. A simulated starting tree numbers its tips in
     * a random order, so its spec keeps the given order; other trees number them in a fixed order.
     */
    private static TaxonList taxaInGivenOrder(BeastXState state, TreeModel treeModel) {
        StartingTreeSpec startingTreeSpec =
                state.startingTreeSpecs.get(treeModel);

        return startingTreeSpec != null && startingTreeSpec.taxa() != null
                ? startingTreeSpec.taxa()
                : treeModel;
    }

    private XmlElement treeModelDefinition(
            BeastXState state,
            TreeModel treeModel,
            AbstractModelLikelihood treePrior
    ) {
        String id =
                treeId(treeModel);

        String startingTreeTag =
                startingTreeTag(state, treeModel, treePrior);

        return XmlElement.element("treeModel")
                .withId(id)
                .withChild(XmlElement.ref(startingTreeTag, startingTreeId(treeModel)))
                .withChild(
                        XmlElement.element("rootHeight")
                                .withChild(
                                        XmlElement.element("parameter")
                                                .withId(state.rootHeightId(treeModel))
                                )
                )
                .withChild(
                        XmlElement.element("nodeHeights")
                                .withAttribute("internalNodes", "true")
                                .withAttribute("rootNode", "false")
                                .withChild(
                                        XmlElement.element("parameter")
                                                .withId(id + ".internalNodeHeights")
                                )
                )
                .withChild(
                        XmlElement.element("nodeHeights")
                                .withAttribute("internalNodes", "true")
                                .withAttribute("rootNode", "true")
                                .withChild(
                                        XmlElement.element("parameter")
                                                .withId(id + ".allInternalNodeHeights")
                                )
                );
    }

    private String startingTreeTag(
            BeastXState state,
            TreeModel treeModel,
            AbstractModelLikelihood treePrior
    ) {
        // A fixed tree (no prior) keeps its own newick; see addFixedTreeDefinitions.
        if (treePrior != null
                && (state.rootCalibrations.containsKey(treeModel) || state.cladeCalibrations.containsKey(treeModel))) {
            return "rescaledTree";
        }

        StartingTreeSpec startingTreeSpec =
                state.startingTreeSpecs.getOrDefault(
                        treeModel,
                        StartingTreeSpec.fixedNewick()
                );

        if (startingTreeSpec.type() == StartingTreeSpec.Type.COALESCENT_SIMULATOR) {
            if (!(treePrior instanceof CoalescentLikelihood)) {
                throw new IllegalArgumentException(
                        "BEAST X coalescentSimulator starting trees require a Coalescent tree prior."
                );
            }

            return "coalescentSimulator";
        }

        return "newick";
    }

    private static boolean hasDatedTips(TreeModel treeModel) {
        for (int i = 0; i < treeModel.getTaxonCount(); i++) {
            Taxon taxon =
                    treeModel.getTaxon(i);

            if (taxon.getDate() != null) {
                return true;
            }
        }

        return false;
    }

    private static String treeId(TreeModel treeModel) {
        String id =
                treeModel.getId();

        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Cannot serialize unnamed BEAST X tree model.");
        }

        return id;
    }

    private static String startingTreeId(TreeModel treeModel) {
        return treeId(treeModel) + "_startingTree";
    }

    private static String coalescentModelTag(DemographicModel demographicModel) {
        if (demographicModel instanceof ConstantPopulationModel) {
            return "constantSize";
        }

        if (demographicModel instanceof ExponentialGrowthModel) {
            return "exponentialGrowth";
        }

        if (demographicModel instanceof PiecewisePopulationModel) {
            return "piecewisePopulation";
        }

        throw new IllegalArgumentException(
                "Only constant, exponential, and piecewise coalescent starting-tree simulators are supported."
        );
    }

    private static String treePriorModelId(AbstractModelLikelihood treePrior) {
        String id =
                treePrior.getId();

        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Cannot serialize unnamed BEAST X tree prior.");
        }

        return id + "_model";
    }

    private static String ensureTrailingSemicolon(String newick) {
        String trimmed =
                newick.trim();

        if (trimmed.endsWith(";")) {
            return trimmed;
        }

        return trimmed + ";";
    }

    private static String format(double value) {
        return Double.toString(value);
    }
}
