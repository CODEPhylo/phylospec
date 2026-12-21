# Extension packages

An extension package adds components that are not in the core component library,
together with their BEAST 3 implementation. A script can then use the models of
another BEAST package. This repository contains two extension packages:

| Package | Adds | Guide |
| --- | --- | --- |
| PopFunc | Population functions for the coalescent, such as Gompertz and logistic growth | [PopFunc walkthrough](../integrations/beast3/popfunc/examples/README.md) |
| Phylonco | Single-cell read-count models and the GT10 genotype model | [Phylonco README](../integrations/beast3/phylonco/README.md) |

This page gives the overview. The two guides have the details and the commands.

## What works today

- Extension packages only work with BEAST 3. BEAST X uses its base library only.
- The command line loads an extension from a local directory. It does not download
  or install packages.
- An extension has to be built for the same PhyloSpec and BEAST versions as the
  command line that loads it.
- The two packages are not part of the default build. Each one is behind a Maven
  profile (`popfunc`, `phylonco`) and needs its native BEAST package to be built
  first. The pull request checks do not build them.

## Use an extension

Three things are needed. The first two are command line options, the third is a
line in the script:

| What | Example | Purpose |
| --- | --- | --- |
| `--adapter-path <directory>` | `--adapter-path /path/to/phylospec-adapter` | Makes the JARs in the unpacked bundle available. |
| `--library <id>` | `--library popfunc` | Selects the mappings of the extension. |
| `use <namespace>` | `use popfunc.functions.coalescent` | Lets the script use the short names of the components. |

```sh
phylospec check model.phylospec --adapter-path /path/to/phylospec-adapter --library popfunc
phylospec run model.phylospec --adapter-path /path/to/phylospec-adapter --library popfunc --out results/run-01
```

See [Use a local extension](beast3-cli.md#use-a-local-extension) in the CLI guide
for the rules on paths, several bundles and the run record.

## What an extension consists of

The paths are those of the PopFunc package, relative to `integrations/beast3/popfunc/`.
Phylonco has the same layout.

| Part | File | Purpose |
| --- | --- | --- |
| Component library | `src/main/resources/popfunc-components.json` | Declares the new types and generators in the package's own namespace. It follows the [component library schema](../schema/component-library.schema.json) and declares this with a top-level `"schemaVersion"` (currently `5`). |
| Tiles | `src/main/java/mappings/` or `src/main/java/tiles/` | Build the BEAST object for each generator. |
| Tile library | `src/main/java/tiles/popfunc/PopFuncTileLibrary.java` | Gives the library its ID, names the component library and lists the tiles. |
| Registration | `src/main/resources/META-INF/services/org.phylospec.tiling.TileLibrary` and `module-info.java` | Lets the command line find the tile library. |
| Engine specification | `src/main/java/utils/popfunc/PopFuncEngineSpec.java` | Generates the list of generators that the package implements during the build. |
| Build file | `pom.xml` | Declares the native BEAST package and turns on the packaging of the bundle. |
| Example and tests | `examples/`, `src/test/` | A script that runs, and tests of the mappings. |

There are two ways to write the tiles:

- **Declare a mapping.** An annotation names the generator, the BEAST class and the
  input for each argument. The tile is generated when the module is compiled.
  PopFunc does this. It is enough when the arguments map directly to the inputs of
  one BEAST class.
- **Write the tile by hand.** Phylonco does this, because its models need their own
  checks and combine several statements of the script into one likelihood.

A tile library can also add operators for its models in `configureState`. Both
packages use this.

## Add a new package

1. Write the component library JSON with the name, namespace, arguments and return
   type of each generator. Reuse the core types where they fit.
2. Add the tiles, either as mappings or by hand.
3. Add the tile library class and register it.
4. Add the engine specification generator and the build file. Copy them from an
   existing package and change the IDs, names and dependencies.
5. Add a Maven profile for the module to the root `pom.xml`.
6. Add an example script with its data, and tests that compare the model with
   BEAST objects that are built directly.
7. Build the bundle:

   ```sh
   mvn -P <profile> -pl integrations/beast3/<package> -am package
   ```

   The bundle is the directory `target/phylospec-adapter` of the module. It is also
   packaged as a ZIP in `target/`.

The [PopFunc walkthrough](../integrations/beast3/popfunc/examples/README.md) follows
these steps with one model, from the JSON to the packaged example.
