package tiling.xml.builders;

import dr.evolution.tree.SimpleNode;
import dr.evolution.tree.SimpleTree;
import dr.evolution.tree.TreeUtils;
import dr.evolution.util.Date;
import dr.evolution.util.Taxon;
import dr.evomodel.tree.TreeModel;
import tiling.model.AgeCalibration;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The starting tree of a tree with calibrated clades: a topology in which every calibrated clade
 * is monophyletic, and a height inside its calibration for the root and for each such clade.
 * BEAST X's rescaledTree sets these heights and places the other internal nodes between them.
 *
 * <p>The clades must be nested or disjoint, as the clades of one tree are. Two calibrated clades
 * that share some tips but not all cannot both be monophyletic, so they are rejected.</p>
 */
final class CalibratedStartingTree {

    /** A calibrated clade, by the names of its tips, and the height of its common ancestor. */
    record Clade(Set<String> tips, double height) {
    }

    private final String newick;
    private final double rootHeight;
    private final List<Clade> clades;

    private CalibratedStartingTree(String newick, double rootHeight, List<Clade> clades) {
        this.newick = newick;
        this.rootHeight = rootHeight;
        this.clades = clades;
    }

    String newick() {
        return newick;
    }

    double rootHeight() {
        return rootHeight;
    }

    List<Clade> clades() {
        return clades;
    }

    static CalibratedStartingTree of(
            TreeModel treeModel,
            AgeCalibration rootCalibration,
            Map<Set<String>, AgeCalibration> cladeCalibrations
    ) {
        List<String> tips =
                new ArrayList<>();

        Map<String, Taxon> taxa =
                new HashMap<>();

        Map<String, Double> tipAges =
                new HashMap<>();

        for (int i = 0; i < treeModel.getTaxonCount(); i++) {
            Taxon taxon =
                    treeModel.getTaxon(i);

            Date date =
                    taxon.getDate();

            tips.add(taxon.getId());
            taxa.put(taxon.getId(), taxon);
            // Tip dates are ages before the youngest tip, as written by TreeModelXmlBuilder.
            tipAges.put(taxon.getId(), date == null ? 0.0 : date.getTimeValue());
        }

        Group root =
                new Group(new LinkedHashSet<>(tips), rootCalibration);

        // Larger clades first, so that each clade is placed inside every clade that contains it.
        List<Map.Entry<Set<String>, AgeCalibration>> byDecreasingSize =
                new ArrayList<>(cladeCalibrations.entrySet());

        byDecreasingSize.sort(Comparator.comparingInt(entry -> -entry.getKey().size()));

        for (Map.Entry<Set<String>, AgeCalibration> entry : byDecreasingSize) {
            root.insert(new Group(orderedLike(tips, entry.getKey()), entry.getValue()), treeModel);
        }

        root.assignHeights(Double.POSITIVE_INFINITY, tipAges, treeModel);

        List<Clade> clades =
                new ArrayList<>();

        root.collectClades(clades);

        String newick =
                TreeUtils.newick(new SimpleTree(root.toNode(taxa, tipAges)));

        return new CalibratedStartingTree(newick, root.height, List.copyOf(clades));
    }

    private static Set<String> orderedLike(List<String> tips, Set<String> clade) {
        Set<String> ordered =
                new LinkedHashSet<>();

        for (String tip : tips) {
            if (clade.contains(tip)) {
                ordered.add(tip);
            }
        }

        return ordered;
    }

    /** The root or a calibrated clade, with the calibrated clades directly inside it. */
    private static final class Group {

        private final Set<String> tips;
        private final AgeCalibration calibration;
        private final List<Group> children = new ArrayList<>();
        private double height;

        Group(Set<String> tips, AgeCalibration calibration) {
            this.tips = tips;
            this.calibration = calibration;
        }

        void insert(Group clade, TreeModel treeModel) {
            for (Group child : children) {
                if (child.tips.containsAll(clade.tips)) {
                    child.insert(clade, treeModel);
                    return;
                }

                if (!Collections.disjoint(child.tips, clade.tips)) {
                    throw new IllegalArgumentException(
                            "The calibrated clades " + child.tips + " and " + clade.tips + " of tree "
                                    + treeModel.getId() + " share some tips but not all, so BEAST X"
                                    + " cannot start from a tree in which both are monophyletic."
                    );
                }
            }

            children.add(clade);
        }

        /**
         * Places each common ancestor in the middle of the part of its calibration that is above
         * its tips and calibrated subclades and below its calibrated ancestors. An uncalibrated
         * root is placed at twice the height of what is below it.
         */
        void assignHeights(double ancestorUpper, Map<String, Double> tipAges, TreeModel treeModel) {
            double upper =
                    calibration == null ? ancestorUpper : Math.min(calibration.upper(), ancestorUpper);

            double lower =
                    calibration == null ? 0.0 : calibration.lower();

            for (String tip : tips) {
                lower = Math.max(lower, tipAges.get(tip));
            }

            for (Group child : children) {
                child.assignHeights(upper, tipAges, treeModel);
                lower = Math.max(lower, child.height);
            }

            if (lower >= upper) {
                throw new IllegalArgumentException(
                        "The calibrations of tree " + treeModel.getId() + " cannot all hold: "
                                + (calibration == null ? "the root" : "the common ancestor of " + tips)
                                + " would have to be older than " + lower + " and younger than "
                                + upper + "."
                );
            }

            height = Double.isInfinite(upper) ? 2.0 * lower : (lower + upper) / 2.0;
        }

        void collectClades(List<Clade> clades) {
            for (Group child : children) {
                clades.add(new Clade(child.tips, child.height));
                child.collectClades(clades);
            }
        }

        /**
         * A binary subtree joining the calibrated subclades and the other tips, in tip order. Its
         * internal heights only make a valid tree: rescaledTree replaces them.
         */
        SimpleNode toNode(Map<String, Taxon> taxa, Map<String, Double> tipAges) {
            List<SimpleNode> parts =
                    new ArrayList<>();

            Set<String> inChildren =
                    new LinkedHashSet<>();

            for (Group child : children) {
                inChildren.addAll(child.tips);
            }

            for (String tip : tips) {
                if (!inChildren.contains(tip)) {
                    parts.add(leaf(taxa.get(tip), tipAges.get(tip)));
                    continue;
                }

                for (Group child : children) {
                    if (child.tips.iterator().next().equals(tip)) {
                        parts.add(child.toNode(taxa, tipAges));
                    }
                }
            }

            return join(parts, 0, parts.size());
        }

        private static SimpleNode leaf(Taxon taxon, double age) {
            SimpleNode leaf =
                    new SimpleNode();

            leaf.setTaxon(taxon);
            leaf.setHeight(age);

            return leaf;
        }

        private static SimpleNode join(List<SimpleNode> parts, int from, int to) {
            if (to - from == 1) {
                return parts.get(from);
            }

            int mid =
                    from + (to - from) / 2;

            SimpleNode left =
                    join(parts, from, mid);

            SimpleNode right =
                    join(parts, mid, to);

            SimpleNode parent =
                    new SimpleNode();

            parent.addChild(left);
            parent.addChild(right);
            parent.setHeight(Math.max(left.getHeight(), right.getHeight()) + 1.0);

            return parent;
        }
    }
}
