open module org.phylospec.beast2.phylonco {
    requires org.phylospec.beast2;
    requires phylonco.beast;
    requires beast.base;
    requires org.phylospec.core;

    provides org.phylospec.tiling.TileLibrary with
            tiles.phylonco.PhyloncoTileLibrary;
}
