package org.phylospec.converters;

import java.util.List;
import org.phylospec.ast.Stmt;

/** The JSON representation of a PhyloSpec script: its parsed statements and its source. */
public record JSONModel(List<Stmt> statements, String phyloSpecModel) {}
