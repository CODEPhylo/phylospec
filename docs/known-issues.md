# Known issues and limitations

This page lists what does not work yet in the PhyloSpec command line and its two
engines, BEAST 3 and BEAST X. It describes the `0.0.1-SNAPSHOT` state of the `main`
branch. To report something that is not listed here, open a
[GitHub issue](https://github.com/CODEPhylo/phylospec/issues).

## Both engines

- **The `mcmc` block is going to change.** Its syntax is being revised in
  [#155](https://github.com/CODEPhylo/phylospec/pull/155). Scripts that set the chain
  length, the seed or the loggers will need to be updated once that is merged.
- **`check` does not find every problem.** It checks the syntax, the types and
  whether the engine has a mapping for each part of the model. It does not build the
  native model, so some unsupported cases are only reported by `export` and `run`.
  One example is `DiscreteGammaInv` with `invariantProportion` on BEAST X (see below).
- **A violated constraint is a warning, not an error.** For example, `hky` with
  three base frequencies passes `check` with the note
  `The inputs for 'hky' might be invalid.` Read the notes that `check` prints.
- **Some defaults are not applied.** The component library gives a default for a few
  arguments that it also marks as required: `birthRate` of `Yule`, and
  `selectionStrength` and `siteOptima` of `PhyloOU`. These arguments have to be
  passed.
- **A run cannot be resumed.** The BEAST 3 run saves the final MCMC state, but the
  command line has no resume command.
- **There is no list of the supported components per engine yet.** `check` reports
  `Your engine does not support this operation` for a component that the selected
  engine does not implement. The sections below give examples only.

## BEAST X

- **BEAST X needs the native BEAGLE library to export and to run a model with a
  sequence likelihood.** The macOS Apple Silicon ZIP includes it. With the generic
  ZIP, install BEAGLE 4 and pass its library directory as described in the
  [BEAST X README](../integrations/beastx/README.md#beagle). Without it, `export`
  and `run` fail with `No acceptable BEAGLE library plugins found`.
- **`DiscreteGammaInv` with a non-zero or sampled `invariantProportion` is rejected.**
  BEAST X 10.5.0 computes the site-rate weights and the mean rate of this model
  incorrectly ([#152](https://github.com/CODEPhylo/phylospec/issues/152)). Use
  BEAST 3 for models with invariant sites. `check` passes for such a script; the
  error is reported by `export` and `run`.
- **Not supported:** `FossilizedBirthDeath`, `WeightedDirichlet`, `Mixture` and
  `RandomComposition`, among others.
- **Local adapter bundles are not loaded.** `--adapter-path` only works with BEAST 3.

## BEAST 3

- **The integration uses a pre-release of BEAST**, version 2.8.0 beta 7.
- **Not supported:** the `lg` substitution model and `FossilizedBirthDeath`, among
  others.

## Platforms and installation

- **There is no published download yet.** Build the ZIP from source as described in
  the [CLI guide](beast3-cli.md#build-the-distribution-from-source).
- **The packaged command line has only been tested on macOS on Apple Silicon.** The
  generic ZIP contains launchers for Linux and Windows, but the ZIP has not been
  tested on those systems.
- **BEAGLE is only bundled for macOS on Apple Silicon**, and only its CPU
  implementation. On Linux, Ubuntu 26.04 packages BEAGLE 4; older releases package
  BEAGLE 3, which has not been tested.
