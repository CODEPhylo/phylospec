package tiles.functions;

import beastconfig.BEASTState;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import org.phylospec.Utils;
import org.phylospec.ast.Expr;
import org.phylospec.tiling.errors.TileApplicationError;
import org.phylospec.tiling.tiles.GeneratorTile;
import org.phylospec.typeresolver.Stochasticity;
import tiles.input.TaxonValue;

/**
 * The species of a set of taxa, as taxa: one for each species name, ordered by name, at the
 * youngest age of its taxa.
 */
public class TaxaSpeciesTile extends GeneratorTile<List<TaxonValue>, BEASTState> {

    @Override
    public String getPhyloSpecGeneratorName() {
        return "species";
    }

    GeneratorTileInput<List<TaxonValue>, BEASTState> taxaInput =
            new GeneratorTileInput<>("taxa", Set.of(Stochasticity.CONSTANT, Stochasticity.DETERMINISTIC));

    @Override
    public List<TaxonValue> applyTile(BEASTState state, IdentityHashMap<Expr.Variable, Integer> indexVariables) {
        Map<String, Double> ages = new TreeMap<>(Utils.NAME_ORDER);
        for (TaxonValue taxon : taxaInput.apply(state, indexVariables)) {
            if (taxon.species() == null) {
                throw new TileApplicationError(
                        getRootNode(),
                        "Species name is not available.",
                        "Taxon '" + taxon.name() + "' has no species name. Supply species in taxon(...) "
                                + "or speciesName when reading the alignment.");
            }
            ages.merge(taxon.species(), taxon.age(), Math::min);
        }
        List<TaxonValue> species = new ArrayList<>();
        ages.forEach((name, age) -> species.add(new TaxonValue(name, null, age)));
        return species;
    }
}
