open module org.phylospec.beast2.popfunc {
    requires org.phylospec.beast2;
    requires popfunc.beast;

    provides org.phylospec.tiling.TileLibrary with
            tiles.popfunc.PopFuncTileLibrary;
}
