# PhyloSpec Distributions

> **Note:** This page lists the names, arguments and types of the core component library, version 2.0.0.
> The definitions are in
> [`phylospec-core-component-library.json`](../core/java/src/main/resources/phylospec-core-component-library.json),
> and the website has a browsable [components page](https://codephylo.github.io/phylospec/components).

This page lists the 35 distributions (43 signatures) of the **PhyloSpec Core** component library (version 2.0.0).

A distribution is a generator that returns a `Distribution<T>`. A random variable of type `T` is drawn from it with `~`:

```phylospec
PositiveReal kappa ~ LogNormal(logMean=1.0, logSd=0.5)
```

See also the [functions](functions.md) and [types](types.md), and the [language reference](https://codephylo.github.io/phylospec/language) for the syntax.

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

- `phylospec.distributions`: [`IID`](#iid), [`Mixture`](#mixture), [`Truncated`](#truncated), [`Offset`](#offset), [`Normal`](#normal), [`LogNormal`](#lognormal), [`Gamma`](#gamma), [`DiscreteGamma`](#discretegamma), [`Beta`](#beta), [`Exponential`](#exponential), [`Uniform`](#uniform), [`DiscreteUniform`](#discreteuniform), [`Cauchy`](#cauchy), [`Dirichlet`](#dirichlet), [`WeightedDirichlet`](#weighteddirichlet), [`MultivariateNormal`](#multivariatenormal), [`Bernoulli`](#bernoulli), [`Categorical`](#categorical), [`Binomial`](#binomial), [`Multinomial`](#multinomial), [`RandomComposition`](#randomcomposition), [`Geometric`](#geometric), [`Poisson`](#poisson), [`ExponentialMarkovChain`](#exponentialmarkovchain)
- `phylospec.distributions.tree`: [`Yule`](#yule), [`BirthDeath`](#birthdeath), [`Coalescent`](#coalescent), [`SkylineCoalescent`](#skylinecoalescent), [`FossilizedBirthDeath`](#fossilizedbirthdeath)
- `phylospec.distributions.sequence`: [`PhyloCTMC`](#phyloctmc)
- `phylospec.distributions.continuous`: [`PhyloBM`](#phylobm), [`PhyloOU`](#phyloou)
- `phylospec.distributions.clock`: [`StrictClock`](#strictclock), [`RelaxedClock`](#relaxedclock)
- `phylospec.distributions.siterates`: [`DiscreteGammaInv`](#discretegammainv)

## `phylospec.distributions`

### IID

Vector of independent and identically distributed random variables

```
IID<T>(base: Distribution<T>, num: PositiveInteger) -> Distribution<Vector<T>>
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `base` | `Distribution<T>` | yes |  | Base distribution for each component |
| `num` | `PositiveInteger` | yes |  | Number of independent draws |

### Mixture

Mixture of distributions with the same return type

```
Mixture<T>(components: Vector<Distribution<T>>, weights: Simplex) -> Distribution<T>
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `components` | `Vector<Distribution<T>>` | yes |  | Component distributions that all generate type T |
| `weights` | `Simplex` | yes |  | Mixture weights for each component |

Constraints: `components.num == weights.num`

### Truncated

Truncated version of the given distribution on reals

```
Truncated<T>(base: Distribution<Real>, lower?: T = -Inf, upper?: T = +Inf) -> Distribution<T>
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `base` | `Distribution<Real>` | yes |  | The base distribution to truncate |
| `lower` | `T` | no | `-Inf` | Lower bound |
| `upper` | `T` | no | `+Inf` | Upper bound |

Constraints: `lower.value <= upper.value`

### Offset

Offset version of the given distribution on reals

```
Offset(base: Distribution<Real>, offset: Real) -> Distribution<Real>
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `base` | `Distribution<Real>` | yes |  | The base distribution to offset |
| `offset` | `Real` | yes |  | How much to offset the distribution |

### Normal

Normal (Gaussian) distribution

```
Normal(mean: Real, sd: PositiveReal) -> Distribution<Real>
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `mean` | `Real` | yes |  | Mean of the distribution |
| `sd` | `PositiveReal` | yes |  | Standard deviation |

### LogNormal

Log-normal distribution for positive real values

```
LogNormal(logMean: Real, logSd: PositiveReal) -> Distribution<PositiveReal>
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `logMean` | `Real` | yes |  | Mean of the distribution in log space |
| `logSd` | `PositiveReal` | yes |  | Standard deviation in log space |

Log-normal distribution for positive real values

```
LogNormal(mean: PositiveReal, logSd: PositiveReal) -> Distribution<PositiveReal>
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `mean` | `PositiveReal` | yes |  | Mean of the distribution in real space |
| `logSd` | `PositiveReal` | yes |  | Standard deviation in log space |

### Gamma

Gamma distribution for positive real values

```
Gamma(shape: PositiveReal, rate: PositiveReal) -> Distribution<PositiveReal>
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `shape` | `PositiveReal` | yes |  | Shape parameter |
| `rate` | `PositiveReal` | yes |  | Rate parameter |

### DiscreteGamma

Discrete gamma-distributed variable with mean 1.0 (equal shape and rate)

```
DiscreteGamma(shape: PositiveReal, numCategories: PositiveInteger) -> Distribution<Real>
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `shape` | `PositiveReal` | yes |  | Shape parameter |
| `numCategories` | `PositiveInteger` | yes |  | Number of discrete categories |

### Beta

Beta distribution for values in (0,1)

```
Beta(alpha: PositiveReal, beta: PositiveReal) -> Distribution<Probability>
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `alpha` | `PositiveReal` | yes |  | Alpha parameter |
| `beta` | `PositiveReal` | yes |  | Beta parameter |

### Exponential

Exponential distribution for rate parameters

```
Exponential(rate: PositiveReal) -> Distribution<PositiveReal>
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `rate` | `PositiveReal` | yes |  | Positive rate parameter (lambda), equal to the reciprocal of the distribution mean |

### Uniform

Uniform distribution for bounded values

```
Uniform(lower: Real, upper: Real) -> Distribution<Real>
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `lower` | `Real` | yes |  | Lower bound |
| `upper` | `Real` | yes |  | Upper bound |

Constraints: `lower.value <= upper.value`

### DiscreteUniform

Uniform distribution of integers for bounded values

```
DiscreteUniform(lower: Integer, upper: Integer) -> Distribution<Integer>
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `lower` | `Integer` | yes |  | Lower bound |
| `upper` | `Integer` | yes |  | Upper bound |

Constraints: `lower.value <= upper.value`

### Cauchy

Cauchy distribution

```
Cauchy(location: Real, scale: PositiveReal) -> Distribution<Real>
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `location` | `Real` | yes |  | Location parameter |
| `scale` | `PositiveReal` | yes |  | Scale parameter |

### Dirichlet

Dirichlet distribution for probability vectors

```
Dirichlet(concentration: Vector<Real>) -> Distribution<Simplex>
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `concentration` | `Vector<Real>` | yes |  | Concentration parameters |

### WeightedDirichlet

Draw p from Dirichlet(concentration) and return x[i] = mean * sum(weights) * p[i] / weights[i]. The weighted mean of x is mean.

```
WeightedDirichlet(concentration: Vector<PositiveReal>, weights: Vector<PositiveReal>, mean?: PositiveReal = 1) -> Distribution<Vector<PositiveReal>>
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `concentration` | `Vector<PositiveReal>` | yes |  | Positive Dirichlet concentration parameters |
| `weights` | `Vector<PositiveReal>` | yes |  | Positive weights, such as partition site counts |
| `mean` | `PositiveReal` | no | `1` | Weighted mean of the generated values |

Constraints: `concentration.num == weights.num`, `concentration.num > 0`

Draw p from Dirichlet(concentration) and return x[i] = mean * sum(weights) * p[i] / weights[i]. The weighted mean of x is mean.

```
WeightedDirichlet(concentration: Vector<PositiveReal>, weights: Vector<PositiveInteger>, mean?: PositiveReal = 1) -> Distribution<Vector<PositiveReal>>
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `concentration` | `Vector<PositiveReal>` | yes |  | Positive Dirichlet concentration parameters |
| `weights` | `Vector<PositiveInteger>` | yes |  | Positive integer weights, such as partition site counts |
| `mean` | `PositiveReal` | no | `1` | Weighted mean of the generated values |

Constraints: `concentration.num == weights.num`, `concentration.num > 0`

### MultivariateNormal

Multivariate normal for correlated values

```
MultivariateNormal(mean: Vector<Real>, covariance: Matrix<Real>) -> Distribution<Vector<Real>>
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `mean` | `Vector<Real>` | yes |  | Mean vector |
| `covariance` | `Matrix<Real>` | yes |  | Covariance matrix |

Constraints: `mean.num == covariance.numCols`, `mean.num == covariance.numRows`

### Bernoulli

Bernoulli distribution (either false or true)

```
Bernoulli(p: Real) -> Distribution<Boolean>
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `p` | `Real` | yes |  | Probability of success |

### Categorical

Categorical distribution

```
Categorical(probabilities: Simplex) -> Distribution<PositiveInteger>
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `probabilities` | `Simplex` | yes |  | Success probabilities |

### Binomial

Binomial distribution (number of successes)

```
Binomial(numTrials: NonNegativeInteger, p: Probability) -> Distribution<NonNegativeInteger>
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `numTrials` | `NonNegativeInteger` | yes |  | Number of trials |
| `p` | `Probability` | yes |  | Probability of success |

### Multinomial

Multinomial distribution

```
Multinomial(numTrials: NonNegativeInteger, numEvents: PositiveInteger, probabilities: Simplex) -> Distribution<NonNegativeInteger>
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `numTrials` | `NonNegativeInteger` | yes |  | Number of trials |
| `numEvents` | `PositiveInteger` | yes |  | Number of possible events |
| `probabilities` | `Simplex` | yes |  | The probabilities of each event |

Constraints: `numEvents.value == probabilities.num`

### RandomComposition

Uniform distribution over the compositions of total into numParts positive integers (vectors of positive integers that sum to total)

```
RandomComposition(total: Integer, numParts: PositiveInteger) -> Distribution<Vector<PositiveInteger>>
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `total` | `Integer` | yes |  | The integer to be split, e.g. the number of coalescent events |
| `numParts` | `PositiveInteger` | yes |  | The number of positive parts |

Constraints: `numParts.value <= total.value`

### Geometric

Geometric distribution (number of failures before the first success)

```
Geometric(p: Probability) -> Distribution<NonNegativeInteger>
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `p` | `Probability` | yes |  | Probability of success |

### Poisson

Poisson distribution

```
Poisson(rate: PositiveReal) -> Distribution<NonNegativeInteger>
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `rate` | `PositiveReal` | yes |  | Positive expected number of events (lambda), equal to the distribution mean |

### ExponentialMarkovChain

Generates a chain of auto-correlated positive random variables (each value is exponential with the previous value as its mean)

```
ExponentialMarkovChain(initialMean: PositiveReal, numValues: NonNegativeInteger) -> Distribution<Vector<PositiveReal>>
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `initialMean` | `PositiveReal` | yes |  | The mean of the exponential for the first value of the chain |
| `numValues` | `NonNegativeInteger` | yes |  | The length of the returned chain |

## `phylospec.distributions.tree`

### Yule

Yule pure-birth process for trees conditioned on the number of taxa

```
Yule(birthRate: PositiveReal, taxa: Taxa) -> Distribution<Tree>
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `birthRate` | `PositiveReal` | yes | `1` | Birth rate per lineage per unit time |
| `taxa` | `Taxa` | yes |  | Taxa for the tree |

Yule pure-birth process for trees conditioned on the root age

```
Yule(birthRate: PositiveReal, rootAge: NonNegativeReal, taxa: Taxa) -> Distribution<Tree>
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `birthRate` | `PositiveReal` | yes | `1` | Birth rate per lineage per unit time |
| `rootAge` | `NonNegativeReal` | yes |  | The age of the root |
| `taxa` | `Taxa` | yes |  | Taxa for the tree |

### BirthDeath

Birth-death process for trees of extant taxa. Conditioned on the root age if given, otherwise conditioned on the number of extant taxa

```
BirthDeath(birthRate: PositiveReal, deathRate: PositiveReal, samplingProbability?: Probability = 1, taxa: Taxa, rootAge?: NonNegativeReal) -> Distribution<Tree>
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `birthRate` | `PositiveReal` | yes |  | Birth rate per lineage per unit time |
| `deathRate` | `PositiveReal` | yes |  | Death rate per lineage per unit time |
| `samplingProbability` | `Probability` | no | `1` | The proportion of extant taxa sampled at the present |
| `taxa` | `Taxa` | yes |  | Taxa for the tree |
| `rootAge` | `NonNegativeReal` | no |  | The age of the root |

Birth-death process for trees of extant taxa. Conditioned on the root age if given, otherwise conditioned on the number of extant taxa

```
BirthDeath(diversificationRate: PositiveReal, turnover: PositiveReal, samplingProbability?: Probability = 1, rootAge?: NonNegativeReal, taxa: Taxa) -> Distribution<Tree>
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `diversificationRate` | `PositiveReal` | yes |  | Net diversification rate (birth rate minus death rate) |
| `turnover` | `PositiveReal` | yes |  | Death rate divided by birth rate |
| `samplingProbability` | `Probability` | no | `1` | The proportion of extant taxa sampled at the present |
| `rootAge` | `NonNegativeReal` | no |  | The age of the root |
| `taxa` | `Taxa` | yes |  | Taxa for the tree |

### Coalescent

Coalescent process for population genetics

```
Coalescent(populationSize: PositiveReal, taxa: Taxa) -> Distribution<Tree>
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `populationSize` | `PositiveReal` | yes |  | Effective population size |
| `taxa` | `Taxa` | yes |  | Taxa for the tree |

Coalescent process for population genetics

```
Coalescent(populationSize: PopulationFunction, taxa: Taxa) -> Distribution<Tree>
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `populationSize` | `PopulationFunction` | yes |  | Population size function |
| `taxa` | `Taxa` | yes |  | Taxa for the tree |

### SkylineCoalescent

Skyline coalescent process with piecewise-constant population sizes

```
SkylineCoalescent(populationSizes: Vector<PositiveReal>, changeTimes: Vector<PositiveReal>, groupSizes?: Vector<PositiveInteger>, taxa: Taxa) -> Distribution<Tree>
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `populationSizes` | `Vector<PositiveReal>` | yes |  | Effective population sizes for each epoch |
| `changeTimes` | `Vector<PositiveReal>` | yes |  | Times at which population size changes occur (ages backward in time) |
| `groupSizes` | `Vector<PositiveInteger>` | no |  | Number of coalescent events for each epoch |
| `taxa` | `Taxa` | yes |  | Taxa for the tree |

Constraints: `populationSizes.num == groupSizes.num`

Classic Bayesian skyline coalescent: piecewise-constant population sizes whose epochs end at coalescent events, grouped by groupSizes

```
SkylineCoalescent(populationSizes: Vector<PositiveReal>, groupSizes: Vector<PositiveInteger>, taxa: Taxa) -> Distribution<Tree>
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `populationSizes` | `Vector<PositiveReal>` | yes |  | Effective population size for each group of coalescent intervals |
| `groupSizes` | `Vector<PositiveInteger>` | yes |  | Number of coalescent events in each group (must sum to the number of taxa minus one) |
| `taxa` | `Taxa` | yes |  | Taxa for the tree |

Constraints: `populationSizes.num == groupSizes.num`

### FossilizedBirthDeath

Fossilized birth-death process for trees with fossil taxa, conditioned on the number of taxa and root age

```
FossilizedBirthDeath(speciationRate: PositiveReal, extinctionRate: PositiveReal, serialSamplingRate: PositiveReal, samplingProbability?: Probability = 1, rootAge?: NonNegativeReal, taxa: Taxa) -> Distribution<Tree>
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `speciationRate` | `PositiveReal` | yes |  | Speciation rate per lineage per unit time |
| `extinctionRate` | `PositiveReal` | yes |  | Extinction rate per lineage per unit time |
| `serialSamplingRate` | `PositiveReal` | yes |  | Fossil sampling rate per lineage per unit time |
| `samplingProbability` | `Probability` | no | `1` | Probability of sampling extant taxa at the present |
| `rootAge` | `NonNegativeReal` | no |  | The age of the root |
| `taxa` | `Taxa` | yes |  | Taxa for the tree (including fossils) |

Fossilized birth-death process for trees with fossil taxa, conditioned on the number of taxa and root age

```
FossilizedBirthDeath(diversificationRate: PositiveReal, turnover: PositiveReal, serialSamplingRate: PositiveReal, samplingProbability?: Probability = 1, rootAge?: NonNegativeReal, taxa: Taxa) -> Distribution<Tree>
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `diversificationRate` | `PositiveReal` | yes |  | Net diversification rate (speciation rate minus extinction rate) |
| `turnover` | `PositiveReal` | yes |  | Extinction rate divided by speciation rate |
| `serialSamplingRate` | `PositiveReal` | yes |  | Fossil sampling rate per lineage per unit time |
| `samplingProbability` | `Probability` | no | `1` | Probability of sampling extant taxa at the present |
| `rootAge` | `NonNegativeReal` | no |  | The age of the root |
| `taxa` | `Taxa` | yes |  | Taxa for the tree (including fossils) |

## `phylospec.distributions.sequence`

### PhyloCTMC

Phylogenetic continuous-time Markov chain

```
PhyloCTMC(tree: Tree, qMatrix: QMatrix, siteRates?: Vector<Real>, branchRates?: Vector<Real>, numSites?: PositiveInteger, rate?: NonNegativeReal = 1) -> Distribution<Alignment<Character>>
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `tree` | `Tree` | yes |  | Phylogenetic tree |
| `qMatrix` | `QMatrix` | yes |  | Q Matrix |
| `siteRates` | `Vector<Real>` | no |  | Rate heterogeneity across sites |
| `branchRates` | `Vector<Real>` | no |  | Rate heterogeneity across branches |
| `numSites` | `PositiveInteger` | no |  | Number of sites, needed to generate an alignment that is not observed and has no site rates |
| `rate` | `NonNegativeReal` | no | `1` | Relative substitution rate of this partition, multiplying every branch rate. For several partitions, rates of (N / n_i) * w_i for a simplex w keep the site-weighted mean rate at 1. Non-negative because a simplex element is a Probability, which may be 0. |

Constraints: `tree.numBranches == branchRates.num`, `siteRates.num == numSites.value`

Phylogenetic continuous-time Markov chain

```
PhyloCTMC(tree: Tree, siteQMatrices: Vector<QMatrix>, siteRates?: Vector<Real>, branchRates?: Vector<Real>, rate?: NonNegativeReal = 1) -> Distribution<Alignment<Character>>
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `tree` | `Tree` | yes |  | Phylogenetic tree |
| `siteQMatrices` | `Vector<QMatrix>` | yes |  | Q Matrix per site |
| `siteRates` | `Vector<Real>` | no |  | Rate heterogeneity across sites |
| `branchRates` | `Vector<Real>` | no |  | Rate heterogeneity across branches |
| `rate` | `NonNegativeReal` | no | `1` | Relative substitution rate of this partition, multiplying every branch rate. For several partitions, rates of (N / n_i) * w_i for a simplex w keep the site-weighted mean rate at 1. Non-negative because a simplex element is a Probability, which may be 0. |

Constraints: `tree.numBranches == branchRates.num`, `siteQMatrices.num == siteRates.num`

## `phylospec.distributions.continuous`

### PhyloBM

Phylogenetic Brownian motion for the evolution of continuous traits

```
PhyloBM(tree: Tree, branchRates: Vector<PositiveReal>, siteRates: Vector<PositiveReal>, rootValues?: Vector<Real>) -> Distribution<Alignment<Real>>
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `tree` | `Tree` | yes |  | Phylogenetic tree |
| `branchRates` | `Vector<PositiveReal>` | yes |  | Rate variation across branches |
| `siteRates` | `Vector<PositiveReal>` | yes |  | Rate variation across sites |
| `rootValues` | `Vector<Real>` | no |  | Trait values across sites |

Constraints: `tree.numBranches == branchRates.num`, `siteRates.num == rootValues.num`

### PhyloOU

Phylogenetic Ornstein-Uhlenbeck process for univariate traits with selection

```
PhyloOU(tree: Tree, siteVariances: Vector<PositiveReal>, selectionStrength: PositiveReal, siteOptima: Vector<Real>, rootValues?: Vector<Real>) -> Distribution<Alignment<Real>>
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `tree` | `Tree` | yes |  | Phylogenetic tree |
| `siteVariances` | `Vector<PositiveReal>` | yes |  | The rate of random evolution per site (sigma^2) |
| `selectionStrength` | `PositiveReal` | yes | `1` | Selection strength (alpha) |
| `siteOptima` | `Vector<Real>` | yes | `0` | Optimal trait values per site |
| `rootValues` | `Vector<Real>` | no |  | Trait values at the root per site |

Constraints: `siteVariances.num == siteOptima.num`, `siteVariances.num == rootValues.num`

## `phylospec.distributions.clock`

### StrictClock

Strict clock model for branch rates

```
StrictClock(clockRate?: PositiveReal = 1, tree: Tree) -> Distribution<Vector<PositiveReal>>
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `clockRate` | `PositiveReal` | no | `1` | Clock rate shared by all branches |
| `tree` | `Tree` | yes |  | Phylogenetic tree |

### RelaxedClock

Relaxed clock model for branch rates

```
RelaxedClock(base: Distribution<PositiveReal>, clockRate: PositiveReal, tree: Tree) -> Distribution<Vector<PositiveReal>>
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `base` | `Distribution<PositiveReal>` | yes |  | Base distribution for branch rates, with mean 1.0 |
| `clockRate` | `PositiveReal` | yes |  | Mean clock rate that scales the mean-one base distribution |
| `tree` | `Tree` | yes |  | Phylogenetic tree |

## `phylospec.distributions.siterates`

### DiscreteGammaInv

Discrete gamma site rates with a proportion of invariant sites

```
DiscreteGammaInv(shape: PositiveReal, numCategories: PositiveInteger, invariantProportion?: Probability = 0, numSites: NonNegativeInteger) -> Distribution<Vector<PositiveReal>>
```

| Argument | Type | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `shape` | `PositiveReal` | yes |  | The shape parameter of the gamma distribution |
| `numCategories` | `PositiveInteger` | yes |  | Number of discrete categories |
| `invariantProportion` | `Probability` | no | `0` | Proportion of invariant sites |
| `numSites` | `NonNegativeInteger` | yes |  | Number of sites |
