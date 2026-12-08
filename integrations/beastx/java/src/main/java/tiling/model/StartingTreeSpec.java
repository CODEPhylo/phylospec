package tiling.model;

import dr.evolution.util.TaxonList;

/**
 * Describes how a tree model should receive its starting tree during XML export.
 *
 * <p>A simulated starting tree also keeps its taxa in the order they were given. The tree
 * simulated for the in-memory model numbers its tips in a random order, and the XML would
 * otherwise list the taxa in that order.</p>
 */
public record StartingTreeSpec(Type type, TaxonList taxa) {

    public enum Type {
        COALESCENT_SIMULATOR,
        FIXED_NEWICK
    }

    public static StartingTreeSpec coalescentSimulator(TaxonList taxa) {
        return new StartingTreeSpec(Type.COALESCENT_SIMULATOR, taxa);
    }

    public static StartingTreeSpec fixedNewick() {
        return new StartingTreeSpec(Type.FIXED_NEWICK, null);
    }
}
