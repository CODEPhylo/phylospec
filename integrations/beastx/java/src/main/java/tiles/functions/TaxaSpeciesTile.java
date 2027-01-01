package tiles.functions;

import dr.evolution.util.Date;
import dr.evolution.util.Taxa;
import dr.evolution.util.Taxon;
import dr.evolution.util.Units;
import org.phylospec.Utils;
import org.phylospec.ast.Expr;
import org.phylospec.tiling.errors.TileApplicationError;
import org.phylospec.tiling.tiles.GeneratorTile;
import tiling.BeastXState;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * The species of a set of taxa, as taxa: one for each species name, ordered by name, at the
 * youngest age of its taxa.
 */
public class TaxaSpeciesTile extends GeneratorTile<Taxa, BeastXState> {

    @Override
    public String getPhyloSpecGeneratorName() {
        return "species";
    }

    GeneratorTileInput<Taxa, BeastXState> taxaInput =
            new GeneratorTileInput<>("taxa");

    @Override
    public Taxa applyTile(
            BeastXState beastState,
            IdentityHashMap<Expr.Variable, Integer> indexVariables
    ) {
        Map<String, Double> ages =
                new TreeMap<>(Utils.NAME_ORDER);

        for (Taxon taxon : this.taxaInput.apply(beastState, indexVariables)) {
            // Set by taxon(name, species=...) or by the speciesName parser of fromNexus/fromFasta.
            Object species =
                    taxon.getAttribute("species");

            if (species == null) {
                throw new TileApplicationError(
                        this.getRootNode(),
                        "Taxon '" + taxon.getId() + "' has no species name.",
                        "Give the species in taxon(...), or use speciesName when reading the alignment.",
                        List.of("Alignment data = fromNexus(file=\"data.nex\", speciesName=parse(delimiter=\"_\", part=1))")
                );
            }

            ages.merge(species.toString(), age(taxon), Math::min);
        }

        Taxa result =
                new Taxa();

        ages.forEach((name, age) -> {
            Taxon species =
                    new Taxon(name);

            species.setDate(Date.createRelativeAge(age, Units.Type.YEARS));
            result.addTaxon(species);
        });

        return result;
    }

    private static double age(Taxon taxon) {
        return taxon.getDate() == null ? 0.0 : taxon.getDate().getTimeValue();
    }
}
