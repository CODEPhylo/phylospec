package tiles.functions;

import dr.evolution.alignment.Alignment;
import dr.evolution.util.Taxa;
import dr.evolution.util.Taxon;
import org.phylospec.Utils;
import org.phylospec.ast.Expr;
import org.phylospec.tiling.errors.TileApplicationError;
import org.phylospec.tiling.tiles.GeneratorTile;
import tiling.BeastXState;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/** The taxa of several alignments together: each taxon once, ordered by name. */
public class AlignmentsTaxaTile extends GeneratorTile<Taxa, BeastXState> {

    @Override
    public String getPhyloSpecGeneratorName() {
        return "taxa";
    }

    GeneratorTileInput<List<Alignment>, BeastXState> alignmentsInput =
            new GeneratorTileInput<>("alignments");

    @Override
    public Taxa applyTile(
            BeastXState beastState,
            IdentityHashMap<Expr.Variable, Integer> indexVariables
    ) {
        Map<String, Taxon> taxa =
                new TreeMap<>(Utils.NAME_ORDER);

        for (Alignment alignment : this.alignmentsInput.apply(beastState, indexVariables)) {
            for (Taxon taxon : alignment) {
                Taxon other =
                        taxa.putIfAbsent(taxon.getId(), taxon);

                if (other != null && !(Objects.equals(other.getAttribute("species"), taxon.getAttribute("species"))
                        && age(other) == age(taxon))) {
                    throw new TileApplicationError(
                            this.getRootNode(),
                            "Taxon '" + taxon.getId() + "' differs between alignments.",
                            "It has the species " + other.getAttribute("species") + " and the age " + age(other)
                                    + " in one alignment, and the species " + taxon.getAttribute("species")
                                    + " and the age " + age(taxon) + " in another."
                    );
                }
            }
        }

        Taxa result =
                new Taxa();

        for (Taxon taxon : taxa.values()) {
            result.addTaxon(taxon);
        }

        return result;
    }

    private static double age(Taxon taxon) {
        return taxon.getDate() == null ? 0.0 : taxon.getDate().getTimeValue();
    }
}
