# PhyloSpec Types

> **Note:** This page lists the names, arguments and types of the core component library, version 2.0.0.
> The definitions are in
> [`phylospec-core-component-library.json`](../core/java/src/main/resources/phylospec-core-component-library.json),
> and the website has a browsable [components page](https://codephylo.github.io/phylospec/components).

This page lists the 30 types of the **PhyloSpec Core** component library (version 2.0.0).

See also the [distributions](distributions.md) and [functions](functions.md) that use these types, and the [language reference](https://codephylo.github.io/phylospec/language) for the syntax.

## Reading the table

- **Extends**: a value of the type can be used wherever the extended type is expected.
- **Alias for**: the two names can be used interchangeably.
- **Properties**: what the tools track about a value of the type, such as the number of elements of a `Vector`. Generators use these properties in constraints on their arguments, written as `argument.property`.

## Types

| Type | Extends | Alias for | Properties | Description |
| --- | --- | --- | --- | --- |
| `Boolean` |  |  |  | Logical value |
| `String` |  |  | `value` | Text value |
| `Real` |  |  | `value` | Real-valued number |
| `NonNegativeReal` | `Real` |  |  | Non-negative real number (>= 0) |
| `PositiveReal` | `NonNegativeReal` |  |  | Positive real number (> 0) |
| `Probability` | `NonNegativeReal` |  |  | Probability value [0,1] |
| `Rate` |  | `PositiveReal` |  | A rate (a positive real number) |
| `Age` |  | `NonNegativeReal` |  | An age (a non-negative number) |
| `Integer` |  |  | `value` | Integer-valued number |
| `NonNegativeInteger` | `Integer` |  |  | Non-negative integer (>= 0) |
| `PositiveInteger` | `NonNegativeInteger` |  |  | Positive integer (> 0) |
| `Count` |  | `NonNegativeInteger` |  | Non-negative integer (>= 0) |
| `Map<K, V>` |  |  | `num` | Generic map of key-value pairs |
| `Vector<T>` |  |  | `num` | Generic ordered collection of elements |
| `Matrix<T>` |  | `Vector<Vector<T>>` | `numCols`, `numRows` | Generic two-dimensional grid of values |
| `SquareMatrix<T>` | `Matrix<T>` |  |  | Square matrix with equal number of rows and columns |
| `Simplex` | `Vector<Probability>` |  |  | Probability vector with elements that sum to 1.0 |
| `QMatrix` | `SquareMatrix<Real>` |  |  | Rate matrix for substitution models |
| `StochasticMatrix` | `Matrix<Probability>` |  |  | Stochastic matrix - probability transition matrix |
| `Character` |  |  |  | Discrete character |
| `Nucleotide` | `Character` |  |  | DNA/RNA nucleotide alphabet |
| `AminoAcid` | `Character` |  |  | Standard amino acid alphabet |
| `Sequence<A>` | `Vector<A>` |  |  | Biological sequence with elements from alphabet A |
| `Tree` |  |  | `numTaxa`, `numNodes`, `numBranches` | Phylogenetic tree structure |
| `Distribution<T>` |  |  |  | Abstract type representing a probability distribution |
| `PopulationFunction` |  |  |  | Population function mapping an age to the effective population size |
| `Taxon` |  |  |  | Taxonomic unit |
| `Taxa` |  | `Vector<Taxon>` |  | A set of taxa |
| `Alignment<T>` |  |  | `numTaxa`, `numSites` | Multiple sequence alignment with extractable properties |
| `Parser` |  |  |  | Description of how to parse a value from a string |
