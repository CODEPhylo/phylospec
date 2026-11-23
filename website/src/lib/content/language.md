# Modeling Language

This page describes the philosophy and features of the modeling language.

## Language Philosophy

- PhyloSpec is a language for describing phylogenetic models. It is _not_ a programming language.
- PhyloSpec aims to be expressive enough to describe a wide range of models, even if they cannot be efficiently inferred in current engines. However, its scope is explicitly restricted to __phylogenetic models__. Things like proposal distributions or the specific inference algorithm are not part of the core language.
- PhyloSpec is designed to be __human-readable__. It should be concise and easy to understand.
- PhyloSpec is designed to be __declarative__. Models should describe _what_ the relationships are, not _how_ to compute them. This promotes clarity, prevents side effects, and aligns with mathematical notation.
- PhyloSpec is designed to __prevent invalid models__. Types and other language features are used to detect invalid models before inference.
- PhyloSpec is designed to be __extensible__. Engines can add custom types, distributions, and functions to the language.

## Language Features

This example shows some features of the language:

```phylospec
Alignment observedSequences = fromNexus("alignment.nex")

QMatrix qMatrix = hky(
    kappa~LogNormal(logMean=1.0, logSd=0.5),
    baseFrequencies~Dirichlet(concentration=[1.0, 1.0, 1.0, 1.0])
)

Tree tree ~ Yule(
    birthRate~Exponential(10.0),
    taxa=taxa(observedSequences)
)

Alignment sequences ~ PhyloCTMC(
    tree, 
    qMatrix,
) observed as observedSequences
```

### General Syntax

PhyloSpec models describe a graphical model. Every statement corresponds to one variable in the graph.

The simplest statement is a constant assignment:

```phylospec
Rate birthRate = 2.5
```

This defines a new variable called `birthRate` of type `Rate` with a constant value of `2.5`. Every variable has a type. Whenever possible, PhyloSpec uses types that tell you what a variable actually represents. This is why `birthRate` has type `Rate` and not just `PositiveReal`.

There are other basic types:

```phylospec
String taxonName = "Chimpanzee"
Integer number = 100
Vector<String> taxonNames = ["Chimpanzee", "Human"]
```

We can apply functions and the usual numerical expressions:

```phylospec
Rate birthRate = 1.5
Rate deathRate = 0.5 * birthRate
Real diversificationRate = birthRate - deathRate
Real logDiversificationRate = log(birthRate)
```

Functions can create more sophisticated types:

```phylospec
Alignment alignment = fromNexus("sequences.nex")
Integer numTaxa = numTaxa(alignment)
Taxa taxa = taxa(alignment)
```

So far, we only have deterministic variables. Let's change that!

```phylospec
Distribution<Real> normalDistribution = Normal(mean=0.0, sd=1.0)
Real drawnValue ~ normalDistribution
```

Here, `Normal` is a function which returns a `Distribution<Real>` object (a distribution on real numbers). This distribution is then assigned to the *random variable* `drawnValue` using the `~` operator. This is where the randomness in our model comes from!

`~` assigns a distribution to a random variable, hence it always has to be preceded by a `Distribution` object. Use the `=` operator for assignments of constant values or for deterministic transformations of random variables.

Some examples of valid and invalid statements:

```phylospec
// ✅ Exponential is a function which returns a Distribution<PositiveReal>
PositiveReal a ~ Exponential(rate=1.0)

// ✅
Real b = log(a)

// 🚫 b is not a distribution
Real c ~ b                          

// 🚫 can't add a number to a distribution object
Real d ~ Normal(mean=0.0, sd=1.0) + 10

// 🚫 can't apply log to a distribution object    
Real e ~ log(Normal(mean=0.0, sd=1.0))

// ✅ the function IID takes a distribution object and creates a new distribution object
Vector<Real> f ~ IID(
    base=Normal(mean=0.0, sd=1.0), 
    num=5
)
```

By convention, functions returning a distribution always start with an uppercase letter, whereas all others start with a lowercase letter.

We now look at more details, but we've already covered the main things to know.

!> Check out the [Core Component Library](components) for a current list of all types, distributions, and functions.

### Types

Every object has [one of many types](components).

#### Literals are associated with one or more types

A `"string"` is always of type `String`, `true` and `false` are always of type `Boolean`.

What about numbers? `10` could refer to a `PositiveInteger`, a `NonNegativeInteger`, a `Integer`, a `PositiveReal`, a `NonNegativeReal`, a `Real`, a `Rate`. `0.5` could also refer to a `Probability` among others. In these cases, the exact type is determined by its usage:

```phylospec
Real a = 10     // here, 10 is a Real
Real b = log(5) // log takes a PositiveReal, so 5 is a PositiveReal
```

Numbers can be written in scientific notation, and underscores can be used to group digits:

```phylospec
Real tolerance = 1e-10
Rate clockRate = 3.0e-4
Integer numSites = 100_000
Real c = 100_000.2345
```

A number with an exponent is always a real number, even if it has no fractional part (`1e6` is not an integer).

#### Types can be aliased

One reason why PhyloSpec uses types is to make scripts more readable. One part of this is the use of aliases:

```phylospec
Rate birthRate ~ LogNormal(logMean=1, logSd=2) // Rate is an alias for PositiveReal
```

If type `A` is an alias of type `B`, the two of them can be used interchangeably.

?> __Open question__: How far do we go with aliases? Do we use things like `Count` (for `NonNegativeInteger`), `Frequencies` (for `Simplex`), or `Path` and `TaxonName` (for `String`?).

#### Types can be parameterized

Every type can have one or more type parameters. Examples of parameterized types are `Vector<T>`, `Map<K,V>`, and `Sequence<T>`.

From the perspective of an object, its type parameter is *fixed upon generation*.

Some languages allow to set *bounds* to a type parameter. However, we only ever interact with objects through generators. Hence, it is sufficient (and more flexible) to specify type parameter bounds there.

#### Types can extend from another type.

We have the luxury that we can define our type hierarchy from a purely conceptual perspective—we don't have to care (too much) about implementation details. A type `A` extends from a type `B` if *an object of type `B` is also an object of type `A`*. A `PositiveReal` is also a `Real`, a `TimeTree` is also a `Tree`.

An object of a subtype can always be used in places where a supertype is required:

```phylospec
PositiveReal a = 10
Real b = a  // this still works, as PositiveReal extends Real
```

?> __Open questions:__ Subtyping combined with generics raises the question of [covariance](https://web.archive.org/web/20150905085310/http://blogs.msdn.com/b/ericlippert/archive/2009/11/30/what-s-the-difference-between-covariance-and-assignment-compatibility.aspx): if `A` extends `B`, does `T<A>` extend `T<B>`? I think yes, but a more careful argument will follow.

#### Some types constrain their values

A value must satisfy the constraint of its type:

| Type | Constraint |
|---|---|
| `Real` | not NaN (±∞ are allowed) |
| `NonNegativeReal`, `PositiveReal`, `Probability` | ≥ 0, > 0, in [0, 1] |
| `NonNegativeInteger`, `PositiveInteger` | ≥ 0, > 0 |
| `Simplex` | every element in [0, 1], and the elements sum to 1 within 1e-10 |
| `StochasticMatrix` | every element in [0, 1], and each row sums to 1 within 1e-10 |
| `QMatrix` | square, off-diagonal elements ≥ 0, diagonal elements ≤ 0, and each row sums to 0 within 1e-10 |

A vector literal of numbers that sum to 1 within 1e-10, such as `[0.25, 0.25, 0.5]`, is also a `Simplex`.

### Function Calls

```phylospec
PositiveReal mean ~ Exponential(1.0)
PositiveReal y ~ LogNormal(logMean=mean, logSd=2.0)
PositiveReal z ~ LogNormal(mean, logSd=2.0)
```

If there is only one argument, it can be passed directly (e.g., `Exponential(1.0)`). If there are multiple arguments, all must be named explicitly (e.g., `Normal(mean=1.0, sd=2.0)`).

There might be optional arguments. One can have multiple functions with the same name but different argument types. Functions with the same name cannot only differ in their return type.

If a variable has the same name as a function argument, it can be passed directly:

```phylospec
PositiveReal mean ~ Exponential(1.0)
PositiveReal sd ~ Exponential(1.0)
Real y ~ Normal(mean, sd)
```

?> __Open question:__ Do we allow default values?

### Nested Expressions

Nested expressions are allowed:

```phylospec
Real y ~ Normal(mean=log(100), sd=2.0)
```

is equivalent to:

```phylospec
Real mean = log(100)
Real y ~ Normal(mean=mean, sd=2.0)
```

Whereas

```phylospec
Real y ~ Normal(mean~Exponential(1.0), sd=2.0)
```

is equivalent to:

```phylospec
Real mean ~ Exponential(1.0)
Real y ~ Normal(mean=mean, sd=2.0)
```

### Vectorization

Instead of overly flexible loops, PhyloSpec supports indexed assignments:

```phylospec
Vector<Real> x = [1.0, 2.0, 3.0]
Real expX[i] = exp(x[i]) for i in 1:num(x)  // logX[i] is a Real, logX a Vector<Real>
Real xTimesLogX[i] = x[i] * expX[i] for i in 1:num(x)
```

**Justification for indexed assignments:**
Indexed assignments provide a declarative, mathematically-inspired syntax that naturally extends beyond simple function application. They excel at:
- Creating collections with complex expressions: `x[i]^2 + y[i] for i in 1:num(x)`
- Nested structures: `f(x[i], y[j]) for i in 1:num(x) for j in num(j)`
- Index-aware operations: `i * x[i] for i in 1:num(x)`

This syntax aligns well with mathematical set-builder notation and provides more flexibility than map-style vectorization while remaining declarative and side-effect free - ideal for model specification languages where clarity and mathematical expressiveness are paramount.

### Indexing

Elements of vectors, matrices and arrays can be accessed using special index accessors:

```phylospec
Vector<Real> x = [1.0, 2.0, 3.0]
Real x1 = x[1]   // 1.0

Matrix<Real> y = [
  [1.0, 2.0],
  [2.0, 1.0],
]
Real y12 = y[1, 2]   // 2.0

Vector<Map<String, String>> data = fromCSV("file.csv")
String entry = data[1]["header"]
```

We use one-based indexing.

### String Interpolation

We can inject variables into string literals using string interpolation:

```phylospec
String seed = env("seed") // reads in an environment variable
String fileName = "analysis_${seed}.nex"
```

Only variable names can be used within the curly brackets. If a string literal should actually contain `${`, we can escape it using `\`:

```phylospec
String fileName = "analysis_\\${seed}.nex"
```

### Distributions as Arguments

Distribution are normal objects produced by normal functions and can be assigned to variables and passed as arguments (distributions as first-class citizens):

```phylospec
// Create a vector of distribution objects
Vector<Distribution<Real>> components = [
    Normal(mean=0.0, sd=1.0),       // Normal is simply a function returning Distribution<Real>
    Normal(mean=5.0, sd=2.0),
    Normal(mean=10.0, sd=1.5)
]
Vector<Real> weights = [0.3, 0.5, 0.2]
Mixture mixture = Mixture(components=components, weights=weights)

Distribution<Real> components[i] = Normal(mean=i*2.0, sd=1.0) for i in 1:10
Vector<Real> weights = repeat(value=0.1, num=10)
Mixture mixture = Mixture(components=components, weights=weights)

// Sample from the mixture
Real x ~ mixture
```

### Clamping

We use the syntax `observed as` to assign an observation to a random variable:

```phylospec
Real x ~ Normal(mean=0.0, sd=1.0) observed as 50
```

The following syntax allows to clamp a scalar variable into an interval:

```phylospec
Age mrca = mrca(
    ["humans", "gorillas"], tree
) observed between [7, 8]
```

This syntax is short-hand for the following:

```phylospec
Age mrca = mrca(
    ["humans", "gorillas"], tree
)
Real uniformOverInterval ~ Uniform(lower=7, upper=8)
Real diff = (uniformOverInterval - mrca) observed as 0.0
```

This corresponds to a non-zero likelihood whenever the MRCA is in the given interval and mirrors to how RevBayes handles calibration (see e.g. [here](https://revbayes.github.io/tutorials/fbd_simple/) in section *Sampling Fossil Occurrence Times*).

### Time Units

Every rate and age in a model is implicitly tied to a time scale. This change makes this more apparent.

Adding explicit units to every variable can get complicated pretty quickly (what is the unit of the log mean?). However, we allow to indicate the global time scale by adding units to `Age`-typed literals:

```phylospec
Tree tree ~ Yule(birthRate=1.0, rootAge=20 Ma, taxa)
Age cladeAge = age(["humans", "chimpanzees"], tree) observed as 7 Ma
```

This also implicitly sets the time scale for rates and for parsed tip dates. For simplicity, we only allow a single type of time unit in a model.

Valid units are `d`, `yr`, `kyr`, `Myr`, `ka`, and `Ma`.

### Blocks

Optionally, blocks can be used to aid readability and group the statements:

```phylospec
data {
  Alignment alignment = fromNexus("file.nex")
}

model {
  NonNegativeInteger numAffectedSites ~ Binomial(
    p=0.1, numTrials=numSites(alignment)
  )
}

mcmc {
  Sampler sampler = mcmc(chainLength=1000000)
  Logger screenLogger = screenLogger(logEvery=1000)
  Logger fileLogger = fileLogger(file="model.log", logEvery=1000)
}
```

All blocks are optional. Statements in the `data` and `model` can also be put outside of any block.

The `data` block cannot contain any random variables drawn from distributions. No statement in the `data` can reference a variable defined in another block. Statements in the `model` block can reference variables defined in the `data` block.

The `mcmc` block describes how the posterior is sampled and what is logged. It can declare one sampler and any number of loggers:

- `mcmc(chainLength, stateFile)` is a simple MCMC sampler. The chain length defaults to 10 million. `stateFile` optionally sets where the final state is stored.
- `screenLogger(logEvery, parameters, parameterNames)` logs to the screen and `fileLogger(file, logEvery, parameters, parameterNames)` to a file. `parameters` is the list of logged parameters, which can have different types. Without it, all parameters as well as the posterior, prior and likelihood are logged. `parameterNames` optionally gives the names used in the log.
- `treeLogger(file, tree, logEvery)` logs a tree to a file.

`file` is optional and defaults to a file named after the run in the working folder. Use a relative or absolute path to write somewhere else.

`logEvery` defaults to 1000. An engine chooses reasonable defaults if no `mcmc` block is given. Settings of a single engine (e.g. its operators) go into a block named after the engine, and everything that leaves the analysis statistically equivalent (e.g. the random seed or the run name) is set on the command line.

### Numerical Expressions

PhyloSpec supports standard numerical operations to enable mathematical transformations of variables. These operations are particularly useful when canonical distributions provide convenient priors, but transformed values are needed for downstream model components.

#### Syntax Rules

- Numerical expressions can be used anywhere functions can be used (right-hand side of `=` assignments)
- Numerical expressions cannot be mixed with random variable declarations (`~`) on the same line
- Standard operator precedence applies: `^` > `*,/` > `+,-`
- Parentheses can be used to override precedence

## Naming Conventions

- Types and functions returning distributions should use PascalCase (e.g., `PositiveReal`).
- Variables, functions not returning distributions, function arguments, and attributes should use camelCase (e.g., `birthRate`). Mathematical names such as `π`, `κ`, `μ`, and `θ` are also supported.

All identifiers use the same Unicode rules, evaluated by code point:

- The first code point must satisfy Java's `Character.isUnicodeIdentifierStart(int)` or be an underscore (`_`).
- Each later code point must satisfy `Character.isUnicodeIdentifierPart(int)` and must not satisfy `Character.isIdentifierIgnorable(int)`.

These rules allow Unicode letters, including letters outside the Basic Multilingual Plane, and allow combining marks and decimal digits after the first code point. They reject identifier-ignorable control and format characters. Numeric literals still use only ASCII digits (`0`–`9`).

```phylospec
Real π = 3.14159
PositiveReal κ = 2.0
Rate μ = 0.01
Real θ = κ * μ
String label = "theta_${θ}"
```

Names are normalized to Unicode Normalization Form C (NFC), so canonically equivalent spellings refer to the same name. For example, `é` typed as a single character and `e` followed by a combining acute accent are the same name, including in string interpolation. Compatibility variants are not merged and no case folding is applied: `μ` (Greek small letter mu) and `µ` (micro sign) are distinct names, as are `α` and `𝛼` (mathematical italic alpha). String literals are kept exactly as written.

Editor and website highlighting uses Unicode identifier properties with Java's U+2E2F addition; the Java runtime's rules above determine validity.

## Engine-Specific Features

### Extensions

Engines can add custom types, distributions, and functions to the language. These extensions are namespaced and can be imported:

```phylospec
use revbayes.readAtlas
use revbayes.RlAtlas

RlAtlas atlas = readAtlas("atlas.csv")
```

Extensions are defined in *component libraries*. A [component library](specification) is a JSON file describing every additional types and functions.

### Engine Blocks

There can be engine-specific blocks that are not part of the language and can be used to configure the engine. _These blocks must not change the model specified and will be ignored by any other engine._

```phylospec
revbayes {
    // Configuration for RevBayes
    // these could be moves
}
```

Statements in engine-specific should adhere to the same syntax as any other PhyloSpec statements. However, statements in engine specific-blocks are neither resolved nor type-checked and are directly passed to the engine.

