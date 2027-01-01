package tiles.functions;

import beastconfig.BEASTState;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import org.phylospec.Utils;
import org.phylospec.ast.Expr;
import org.phylospec.tiling.errors.TileApplicationError;
import org.phylospec.tiling.tiles.GeneratorTile;
import tiles.input.DecoratedAlignment;
import tiles.input.TaxaData;
import tiles.input.TaxonValue;

/** The taxa of several alignments together: each taxon once, ordered by name. */
public class AlignmentsTaxaTile extends GeneratorTile<List<TaxonValue>, BEASTState> {

    @Override
    public String getPhyloSpecGeneratorName() {
        return "taxa";
    }

    GeneratorTileInput<List<DecoratedAlignment>, BEASTState> alignmentsInput = new GeneratorTileInput<>("alignments");

    @Override
    public List<TaxonValue> applyTile(BEASTState beastState, IdentityHashMap<Expr.Variable, Integer> indexVariables) {
        Map<String, TaxonValue> taxa = new TreeMap<>(Utils.NAME_ORDER);
        for (DecoratedAlignment alignment : this.alignmentsInput.apply(beastState, indexVariables)) {
            for (TaxonValue taxon : new TaxaData(alignment.taxonSet(), alignment.ages(), alignment.speciesNames())) {
                TaxonValue other = taxa.putIfAbsent(taxon.name(), taxon);
                if (other != null
                        && !(Objects.equals(other.species(), taxon.species()) && other.age() == taxon.age())) {
                    throw new TileApplicationError(
                            getRootNode(),
                            "A taxon differs between alignments.",
                            "Taxon '" + taxon.name() + "' has the species " + other.species() + " and the age "
                                    + other.age() + " in one alignment, and the species " + taxon.species()
                                    + " and the age " + taxon.age() + " in another.");
                }
            }
        }
        return new ArrayList<>(taxa.values());
    }
}
