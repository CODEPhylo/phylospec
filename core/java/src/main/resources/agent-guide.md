# Writing PhyloSpec Models as an Agent

## Workflow

1. Look up the components you need instead of guessing their names or arguments:
   - `find --kind distribution --returns Tree` lists everything that produces a tree. `find clock rate` searches for words. At most 20 matches are printed, `omitted` says how many are left out, and `--limit` raises the number.
   - `describe Yule` prints the arguments of every version of a component.
2. Write the model to a `.phylospec` file.
3. Run `validate --json model.phylospec` and fix the reported errors, starting with the first one. Repeat until `valid` is `true`. Pass `-` instead of a file to read the model from stdin.
4. If the model will be run in a specific engine, add `--engine beast2` or `--engine beastX`. Warnings then show what this engine does not support.
5. Run `format model.phylospec` to print the model in the canonical layout. The file itself is not changed, so write the output back, for example with `format model.phylospec > model.tmp && mv model.tmp model.phylospec`. Formatting keeps the comments and does not change the meaning of the model.

All commands exit with 0 on success, 1 if the model has errors or a component does not exist, and 2 if the command is used incorrectly.

## Example

```phylospec
Alignment data = fromNexus("alignment.nex")

PositiveReal birthRate ~ LogNormal(logMean=1.0, logSd=0.5)
Tree tree ~ Yule(birthRate, taxa=taxa(data))

QMatrix qMatrix = hky(
    kappa~LogNormal(logMean=1.0, logSd=0.5),
    baseFrequencies~Dirichlet(concentration=[1.0, 1.0, 1.0, 1.0])
)

Alignment alignment ~ PhyloCTMC(tree, qMatrix) observed as data
```

## Common Mistakes

- Use `~` to draw from a distribution and `=` for everything else.
- Name every argument: `Normal(mean=0.0, sd=1.0)`. As soon as a call passes two or more arguments, every one of them needs a name, including the first, as in `fromFasta(file="sequences.fasta", date=...)`.
- A name can be left out only for a variable which has the same name as its argument, like `tree` above, or for a single value passed to a function with a single required argument, like `log(2.0)`.
- Every variable needs a type, and its name can only be used once.
- Connect the model to the data using `observed as`. Otherwise, the data has no influence on the result.
- There are no loops. Use indexed statements like `Real y[i] = log(x[i]) for i in 1:num(x)`.
- A variable may have the same name as a function, so `Taxa taxa = taxa(data)` is allowed.

The full language reference follows.

