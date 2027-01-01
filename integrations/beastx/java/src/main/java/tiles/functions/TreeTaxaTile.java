package tiles.functions;

import dr.evolution.tree.NodeRef;
import dr.evolution.util.Date;
import dr.evolution.util.Taxa;
import dr.evolution.util.Taxon;
import dr.evolution.util.Units;
import dr.evomodel.tree.TreeModel;
import org.phylospec.ast.Expr;
import org.phylospec.tiling.tiles.GeneratorTile;
import tiling.BeastXState;

import java.util.IdentityHashMap;
import java.util.Iterator;

/**
 * The taxa of a tree, each with the age of its tip.
 *
 * <p>The tree tiles read the age of a taxon from its date, and the taxa of an imported tree carry
 * none, so the taxa of a tree with tips of different ages are returned as copies dated by the
 * heights of their tips. Like a list of taxa, the youngest is at age 0.</p>
 */
public class TreeTaxaTile extends GeneratorTile<Taxa, BeastXState> {

    /**
     * Heights are sums of branch lengths from the root, so tips of one age can differ in the last
     * bits. A tip this close to the youngest, relative to the height of the root, is at age 0.
     */
    private static final double SAME_AGE = 1e-10;

    @Override
    public String getPhyloSpecGeneratorName() {
        return "taxa";
    }

    GeneratorTileInput<TreeModel, BeastXState> treeInput =
            new GeneratorTileInput<>("tree");

    @Override
    public Taxa applyTile(
            BeastXState beastState,
            IdentityHashMap<Expr.Variable, Integer> indexVariables
    ) {
        TreeModel tree =
                this.treeInput.apply(beastState, indexVariables);

        double youngest =
                Double.POSITIVE_INFINITY;

        for (int i = 0; i < tree.getExternalNodeCount(); i++) {
            youngest =
                    Math.min(youngest, tree.getNodeHeight(tree.getExternalNode(i)));
        }

        double sameAge =
                SAME_AGE * (tree.getNodeHeight(tree.getRoot()) - youngest);

        Taxa dated =
                new Taxa();

        boolean anyAge =
                false;

        for (int i = 0; i < tree.getExternalNodeCount(); i++) {
            NodeRef tip =
                    tree.getExternalNode(i);

            Taxon taxon =
                    tree.getNodeTaxon(tip);

            double age =
                    tree.getNodeHeight(tip) - youngest;

            if (age <= sameAge) {
                age = 0.0;
            }

            anyAge |= age > 0.0;

            Taxon copy =
                    new Taxon(taxon.getId());

            copy.setDate(Date.createRelativeAge(age, Units.Type.YEARS));

            for (Iterator<String> names = taxon.getAttributeNames(); names != null && names.hasNext(); ) {
                String name =
                        names.next();

                if (!"date".equals(name)) {
                    copy.setAttribute(name, taxon.getAttribute(name));
                }
            }

            dated.addTaxon(copy);
        }

        // The taxa of a tree with every tip at one age are the taxa of the tree, as they are.
        return anyAge ? dated : new Taxa(tree);
    }
}
