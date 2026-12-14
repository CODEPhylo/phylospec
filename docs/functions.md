# PhyloSpec Functions

> **Note:** This page lists the names, arguments and types of the core component library, version 2.0.0.
> The definitions are in
> [`phylospec-core-component-library.json`](../core/java/src/main/resources/phylospec-core-component-library.json),
> and the website has a browsable [components page](https://codephylo.github.io/phylospec/components).

This page lists the 45 functions (54 signatures) of the **PhyloSpec Core** component library (version 2.0.0).

A function is a generator that returns a value. The value is assigned with `=`:

```phylospec
QMatrix qMatrix = hky(kappa=2.0, baseFrequencies=[0.25, 0.25, 0.25, 0.25])
```

See also the [distributions](distributions.md) and [types](types.md), and the [language reference](https://codephylo.github.io/phylospec/language) for the syntax.

## Reading the signatures

```
name(required: Type, optional?: Type = default) -> ReturnType
```

- An argument marked with `?` is optional. `= default` is the value used when the argument is left out.
- Arguments are passed by name, as in `Normal(mean=0.0, sd=1.0)`. The name can only be left out when a variable with the same name as the argument is passed, or when a single value is passed to a generator with a single required argument, as in `Exponential(1.0)`.
- A name with several signatures is overloaded. The signature that matches the arguments of the call is used.
- `<T>` after a name is a type parameter. It stands for the same type everywhere in the signature.
- A constraint such as `baseFrequencies.num == 4` compares a [type property](types.md) of an argument, here the number of elements of `baseFrequencies`. The tools warn when a model violates a constraint.

## Contents

- `phylospec.functions.math`: [`log`](#log), [`exp`](#exp), [`sqrt`](#sqrt), [`linspace`](#linspace), [`range`](#range), [`repeat`](#repeat), [`sum`](#sum)
- `phylospec.functions.io`: [`fromNexus`](#fromnexus), [`fromFasta`](#fromfasta), [`fromTree`](#fromtree), [`fromCSV`](#fromcsv), [`discreteTraitsFromTaxa`](#discretetraitsfromtaxa), [`continuousTraitsFromTaxa`](#continuoustraitsfromtaxa), [`env`](#env), [`fromNewick`](#fromnewick), [`parse`](#parse)
- `phylospec.functions.accessor`: [`taxa`](#taxa), [`taxon`](#taxon), [`numBranches`](#numbranches), [`numTaxa`](#numtaxa), [`numSites`](#numsites), [`num`](#num), [`rootAge`](#rootage), [`age`](#age), [`mrca`](#mrca), [`numRows`](#numrows), [`numCols`](#numcols), [`name`](#name), [`species`](#species)
- `phylospec.functions.alignment`: [`subset`](#subset)
- `phylospec.functions.substitution`: [`jc69`](#jc69), [`k80`](#k80), [`f81`](#f81), [`hky`](#hky), [`gtr`](#gtr), [`wag`](#wag), [`jtt`](#jtt), [`lg`](#lg), [`gy94`](#gy94), [`mk`](#mk)
- `phylospec.functions.coalescent`: [`constantPopulationFunction`](#constantpopulationfunction), [`exponentialPopulationFunction`](#exponentialpopulationfunction), [`logisticPopulationFunction`](#logisticpopulationfunction), [`expansionPopulationFunction`](#expansionpopulationfunction), [`compoundPopulationFunction`](#compoundpopulationfunction)

## `phylospec.functions.math`

### log

Natural logarithm

```
log(x: PositiveReal, base?: Integer) -> Real
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `x` | `PositiveReal` | yes |  | Input value |
| `base` | `Integer` | no |  | Base value |

### exp

Exponential function

```
exp(x: Real) -> PositiveReal
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `x` | `Real` | yes |  | Input value |

### sqrt

Square root function

```
sqrt(x: NonNegativeReal) -> NonNegativeReal
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `x` | `NonNegativeReal` | yes |  | Input value |

### linspace

Generate a vector of evenly spaced values over a specified interval

```
linspace(start: Real, end: Real, num: PositiveInteger) -> Vector<Real>
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `start` | `Real` | yes |  | Starting value |
| `end` | `Real` | yes |  | Ending value |
| `num` | `PositiveInteger` | yes |  | Number of values to generate |

### range

Generate a vector of consecutive integers

```
range(start: Integer, end: Integer) -> Vector<Integer>
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `start` | `Integer` | yes |  | Starting value |
| `end` | `Integer` | yes |  | Ending value (inclusive) |

### repeat

Create a vector by repeating a value n times

```
repeat<T>(value: T, num: PositiveInteger) -> Vector<T>
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `value` | `T` | yes |  | Value to repeat |
| `num` | `PositiveInteger` | yes |  | Number of times to repeat |

### sum

Sum all elements in a vector of real numbers

```
sum(vector: Vector<Real>) -> Real
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `vector` | `Vector<Real>` | yes |  | Input vector |

Sum all elements in a vector of integers

```
sum(vector: Vector<Integer>) -> Integer
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `vector` | `Vector<Integer>` | yes |  | Input vector |

## `phylospec.functions.io`

### fromNexus

Load an alignment from Nexus file

```
fromNexus(file: String, age?: Parser, speciesName?: Parser) -> Alignment<Character>
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `file` | `String` | yes |  | Path to Nexus file |
| `age` | `Parser` | no |  | How to parse the taxon ages from the taxon names |
| `speciesName` | `Parser` | no |  | How to parse the species names from the taxon names |

File extensions: `.nex`, `.nexus`, `.nxs`

Load an alignment from Nexus file

```
fromNexus(file: String, date?: Parser, speciesName?: Parser) -> Alignment<Character>
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `file` | `String` | yes |  | Path to Nexus file |
| `date` | `Parser` | no |  | How to parse the absolute taxon dates from the taxon names |
| `speciesName` | `Parser` | no |  | How to parse the species names from the taxon names |

File extensions: `.nex`, `.nexus`, `.nxs`

### fromFasta

Load alignment from FASTA file

```
fromFasta(file: String, age?: Parser, speciesName?: Parser) -> Alignment<Character>
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `file` | `String` | yes |  | Path to FASTA file |
| `age` | `Parser` | no |  | How to parse the taxon ages from the taxon names |
| `speciesName` | `Parser` | no |  | How to parse the species names from the taxon names |

File extensions: `.fasta`, `.fas`, `.fa`

Load alignment from FASTA file

```
fromFasta(file: String, date?: Parser, speciesName?: Parser) -> Alignment<Character>
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `file` | `String` | yes |  | Path to FASTA file |
| `date` | `Parser` | no |  | How to parse the absolute taxon dates from the taxon names |
| `speciesName` | `Parser` | no |  | How to parse the species names from the taxon names |

File extensions: `.fasta`, `.fas`, `.fa`

### fromTree

Load a phylogenetic tree from Newick or Nexus file

```
fromTree(file: String) -> Tree
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `file` | `String` | yes |  | Path to tree file |

File extensions: `.nwk`, `.newick`, `.tree`, `.tre`, `.nex`, `.nexus`

### fromCSV

Load a CSV file

```
fromCSV(file: String, delimiter?: String = ",", headers?: Vector<String>) -> Vector<Map<String, String>>
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `file` | `String` | yes |  | Path to csv file |
| `delimiter` | `String` | no | `","` | Delimiter string used between the columns |
| `headers` | `Vector<String>` | no |  | Headers to use instead of the first row |

File extensions: `.csv`, `.tsv`

### discreteTraitsFromTaxa

Retrieves an alignment with a single trait from taxa names.

```
discreteTraitsFromTaxa(taxa: Taxa, trait: Parser) -> Alignment<Character>
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `taxa` | `Taxa` | yes |  | The taxa to extract the traits from |
| `trait` | `Parser` | yes |  | How to parse the trait from the taxon names |

### continuousTraitsFromTaxa

Retrieves an alignment with a single trait from taxa names.

```
continuousTraitsFromTaxa(taxa: Taxa, trait: Parser) -> Alignment<Real>
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `taxa` | `Taxa` | yes |  | The taxa to extract the traits from |
| `trait` | `Parser` | yes |  | How to parse the trait from the taxon names |

### env

Reads an env variable.

```
env(variable: String) -> String
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `variable` | `String` | yes |  | Name of the environment variable |

### fromNewick

Parse a phylogenetic tree from Newick string

```
fromNewick(newickString: String) -> Tree
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `newickString` | `String` | yes |  | Newick format tree string |

### parse

Creates a parser to extract information out of a delimited string

```
parse(delimiter: String, part: PositiveInteger) -> Parser
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `delimiter` | `String` | yes |  | The delimiter to separate parts of the input string |
| `part` | `PositiveInteger` | yes |  | Which part to take from the delimited input string (one-based) |

Creates a parser to extract information out of a string using regex

```
parse(regex: String) -> Parser
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `regex` | `String` | yes |  | The regex pattern with a capturing group |

## `phylospec.functions.accessor`

### taxa

Extract taxa from an alignment

```
taxa(alignment: Alignment) -> Taxa
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `alignment` | `Alignment` | yes |  | Input alignment |

Extract taxa from a tree

```
taxa(tree: Tree) -> Taxa
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `tree` | `Tree` | yes |  | Input tree |

### taxon

Create a taxon from a name, an optional species name and an optional age

```
taxon(name: String, species?: String, age?: NonNegativeReal = 0) -> Taxon
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `name` | `String` | yes |  | Taxon name |
| `species` | `String` | no |  | Species name |
| `age` | `NonNegativeReal` | no | `0` | The age of the sample of this taxon |

### numBranches

Count the number of branches in a tree

```
numBranches(tree: Tree) -> PositiveInteger
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `tree` | `Tree` | yes |  | Input tree |

### numTaxa

Count the number of taxa in an alignment

```
numTaxa(alignment: Alignment) -> PositiveInteger
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `alignment` | `Alignment` | yes |  | Input alignment |

Count the number of taxa in a tree

```
numTaxa(tree: Tree) -> PositiveInteger
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `tree` | `Tree` | yes |  | Input tree |

### numSites

Count the number of sites in an alignment

```
numSites(alignment: Alignment) -> PositiveInteger
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `alignment` | `Alignment` | yes |  | Input alignment |

Count the number of sites in a sequence

```
numSites<A>(sequence: Sequence<A>) -> PositiveInteger
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `sequence` | `Sequence<A>` | yes |  | Input sequence |

### num

Count the number of elements in a vector

```
num<T>(vector: Vector<T>) -> NonNegativeInteger
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `vector` | `Vector<T>` | yes |  | Input vector |

### rootAge

Get the age of the root node in a tree

```
rootAge(tree: Tree) -> NonNegativeReal
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `tree` | `Tree` | yes |  | Input tree |

### age

Get the age of a taxon in a tree

```
age(node: String, tree: Tree) -> NonNegativeReal
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `node` | `String` | yes |  | Taxon name or species name |
| `tree` | `Tree` | yes |  | Input tree |

Get the age of a taxon

```
age(taxon: Taxon) -> NonNegativeReal
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `taxon` | `Taxon` | yes |  | Input taxon |

### mrca

Get the age of the most recent common ancestor of a clade in the tree

```
mrca(clade: Vector<String>, tree: Tree) -> NonNegativeReal
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `clade` | `Vector<String>` | yes |  | Vector with the taxon or species names of the clade |
| `tree` | `Tree` | yes |  | Input tree |

### numRows

Count the number of rows in a matrix

```
numRows<T>(matrix: Matrix<T>) -> PositiveInteger
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `matrix` | `Matrix<T>` | yes |  | Input matrix |

### numCols

Count the number of columns in a matrix

```
numCols<T>(matrix: Matrix<T>) -> PositiveInteger
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `matrix` | `Matrix<T>` | yes |  | Input matrix |

### name

Get the name of a taxon

```
name(taxon: Taxon) -> String
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `taxon` | `Taxon` | yes |  | Input taxon |

### species

Get the species name of a taxon

```
species(taxon: Taxon) -> String
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `taxon` | `Taxon` | yes |  | Input taxon |

## `phylospec.functions.alignment`

### subset

Extract a subset of sites from an alignment

```
subset<T>(alignment: Alignment<T>, start?: PositiveInteger, end?: PositiveInteger, codonPosition?: PositiveInteger) -> Alignment<T>
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `alignment` | `Alignment<T>` | yes |  | Input alignment |
| `start` | `PositiveInteger` | no |  | Starting site position |
| `end` | `PositiveInteger` | no |  | Ending site position (inclusive) |
| `codonPosition` | `PositiveInteger` | no |  | Codon position to extract (1, 2, or 3) |

Constraints: `start.value <= alignment.numSites`, `end.value <= alignment.numSites`, `start.value <= end.value`, `codonPosition.value <= 3`

## `phylospec.functions.substitution`

### jc69

Jukes-Cantor model (equal rates)

```
jc69() -> QMatrix
```

### k80

Kimura 2-parameter model

```
k80(kappa: PositiveReal) -> QMatrix
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `kappa` | `PositiveReal` | yes |  | Transition/transversion ratio |

### f81

Felsenstein 81 model

```
f81(baseFrequencies: Simplex) -> QMatrix
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `baseFrequencies` | `Simplex` | yes |  | Nucleotide frequencies |

Constraints: `baseFrequencies.num == 4`

### hky

Hasegawa-Kishino-Yano model

```
hky(kappa: PositiveReal, baseFrequencies: Simplex) -> QMatrix
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `kappa` | `PositiveReal` | yes |  | Transition/transversion ratio |
| `baseFrequencies` | `Simplex` | yes |  | Nucleotide frequencies |

Constraints: `baseFrequencies.num == 4`

### gtr

General Time-Reversible model

```
gtr(rateAC: PositiveReal, rateAG: PositiveReal, rateAT: PositiveReal, rateCG: PositiveReal, rateCT: PositiveReal, rateGT: PositiveReal, baseFrequencies: Simplex) -> QMatrix
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `rateAC` | `PositiveReal` | yes |  | Relative exchangeability between A and C |
| `rateAG` | `PositiveReal` | yes |  | Relative exchangeability between A and G |
| `rateAT` | `PositiveReal` | yes |  | Relative exchangeability between A and T |
| `rateCG` | `PositiveReal` | yes |  | Relative exchangeability between C and G |
| `rateCT` | `PositiveReal` | yes |  | Relative exchangeability between C and T |
| `rateGT` | `PositiveReal` | yes |  | Relative exchangeability between G and T |
| `baseFrequencies` | `Simplex` | yes |  | Nucleotide frequencies |

Constraints: `baseFrequencies.num == 4`

General Time-Reversible model with joint relative rates

```
gtr(relativeRates: Simplex, baseFrequencies: Simplex) -> QMatrix
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `relativeRates` | `Simplex` | yes |  | Relative substitution rates in AC, AG, AT, CG, CT, GT order |
| `baseFrequencies` | `Simplex` | yes |  | Nucleotide frequencies |

Constraints: `relativeRates.num == 6`, `baseFrequencies.num == 4`

### wag

Whelan And Goldman model

```
wag(baseFrequencies?: Simplex) -> QMatrix
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `baseFrequencies` | `Simplex` | no |  | Amino acid frequencies |

Constraints: `baseFrequencies.num == 20`

### jtt

Jones-Taylor-Thornton model

```
jtt(baseFrequencies?: Simplex) -> QMatrix
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `baseFrequencies` | `Simplex` | no |  | Amino acid frequencies |

Constraints: `baseFrequencies.num == 20`

### lg

Le-Gascuel model

```
lg(baseFrequencies?: Simplex) -> QMatrix
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `baseFrequencies` | `Simplex` | no |  | Amino acid frequencies |

Constraints: `baseFrequencies.num == 20`

### gy94

The M0 (GY94) codon substitution model

```
gy94(kappa: PositiveReal, omega: PositiveReal, baseFrequencies: Simplex) -> QMatrix
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `kappa` | `PositiveReal` | yes |  | The transition-transversion rate ratio |
| `omega` | `PositiveReal` | yes |  | The dN / dS rate ratio |
| `baseFrequencies` | `Simplex` | yes |  | Stationary codon frequencies |

Constraints: `baseFrequencies.num == 61`

### mk

The Lewis-Mk model for discrete traits

```
mk(rate?: PositiveReal = 1) -> QMatrix
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `rate` | `PositiveReal` | no | `1` | The expected rate of change |

## `phylospec.functions.coalescent`

### constantPopulationFunction

A population function of a constant population

```
constantPopulationFunction(populationSize: PositiveReal) -> PopulationFunction
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `populationSize` | `PositiveReal` | yes |  | Effective population size |

### exponentialPopulationFunction

A population function of a exponentially growing population

```
exponentialPopulationFunction(populationSize: PositiveReal, growthRate: Real, ancestralPopulationSize?: PositiveReal) -> PopulationFunction
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `populationSize` | `PositiveReal` | yes |  | Present-day population size |
| `growthRate` | `Real` | yes |  | The exponent of the exponential growth |
| `ancestralPopulationSize` | `PositiveReal` | no |  | Optional ancestral population size |

### logisticPopulationFunction

A population function of a logistically growing population

```
logisticPopulationFunction(inflectionAge: NonNegativeReal, carryingCapacity: PositiveReal, growthRate: Real) -> PopulationFunction
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `inflectionAge` | `NonNegativeReal` | yes |  | The age of the inflection point t50 |
| `carryingCapacity` | `PositiveReal` | yes |  | The carrying capacity K |
| `growthRate` | `Real` | yes |  | The logistic growth rate |

### expansionPopulationFunction

A population function with constant recent size followed by exponential expansion

```
expansionPopulationFunction(populationSize: PositiveReal, growthRate: PositiveReal, transitionAge: NonNegativeReal, ancestralPopulationSize?: PositiveReal) -> PopulationFunction
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `populationSize` | `PositiveReal` | yes |  | Present-day population size |
| `growthRate` | `PositiveReal` | yes |  | Exponential growth rate |
| `transitionAge` | `NonNegativeReal` | yes |  | Age at which exponential growth begins |
| `ancestralPopulationSize` | `PositiveReal` | no |  | Optional ancestral population size |

Constraints: `ancestralPopulationSize.value < populationSize.value`

### compoundPopulationFunction

Combines several population functions in a piece-wise manner

```
compoundPopulationFunction(functions: Vector<PopulationFunction>, changeTimes: Vector<PositiveReal>) -> PopulationFunction
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `functions` | `Vector<PopulationFunction>` | yes |  | The population functions to combine |
| `changeTimes` | `Vector<PositiveReal>` | yes |  | The change times |
