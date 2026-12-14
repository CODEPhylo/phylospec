# PhyloSpec BEAST X Integration

PhyloSpec parser and runner for [BEAST X](https://github.com/beast-dev/beast-mcmc).

## Setup

BEAST X is not published to a public Maven repository, so its jar must be
installed into your local Maven repository before you can build this module.

From the repository root:

```sh
./integrations/beastx/install-beast-mcmc.sh
```

The script downloads the official BEAST X release tgz from GitHub, extracts the
bundled fat jar (`beast.jar`, ~12 MB, includes JEBL, JAM, JDOM, commons-math,
colt, BEAGLE, EJML, MTJ), and runs `mvn install:install-file` to register it as
`dr:beast-mcmc:<version>` in `~/.m2/repository`.

The pinned version lives at the top of the script (`BEAST_MCMC_VERSION`). When
it bumps, every developer reruns the script.

### Requirements

- `bash`, `curl`, `tar` (Mac/Linux: built in; Windows: WSL or Git Bash)
- `mvn` on `PATH`

## Build

Once BEAST X is installed locally:

```sh
mvn -pl integrations/beastx/java -am compile
```

## BEAGLE

BEAST X computes sequence likelihoods with the native
[BEAGLE](https://github.com/beagle-dev/beagle-lib) library. The BEAST X jar only
contains BEAGLE's Java wrapper, and unlike BEAST 3, BEAST X has no Java fallback.
Without the native library:

- `check --engine beastx` still works,
- `export --engine beastx` and `run --engine beastx` fail with
  `No acceptable BEAGLE library plugins found`,
- tests that build a likelihood fail or are skipped.

### Install

Install BEAGLE 4:

| Platform | Command | Library directory |
| --- | --- | --- |
| macOS (Homebrew) | `brew install beagle` | `$(brew --prefix)/lib` |
| Ubuntu 26.04 | `sudo apt-get install libhmsbeagle1v5` | `/usr/lib/x86_64-linux-gnu/jni` |

Ubuntu 24.04 and older only package BEAGLE 3, which has not been tested with this
module. Windows has not been tested either.

Java does not search these directories by default, so pass the library directory
with `-Djava.library.path`, as shown below.

### Check that BEAGLE loads

```sh
java --enable-native-access=ALL-UNNAMED \
    -cp ~/.m2/repository/dr/beast-mcmc/10.5.0/beast-mcmc-10.5.0.jar \
    -Djava.library.path="$(brew --prefix)/lib" beagle.BeagleFactory
```

When the library is found, the output lists `0 : CPU (...)` under
`BEAGLE resources available:`. An empty list means it was not found.

### Run the tests

```sh
mvn -pl integrations/beastx/java -am test \
    "-DargLine=--enable-native-access=ALL-UNNAMED -Djava.library.path=$(brew --prefix)/lib -Dbeagle.resource.order=0"
```

`-Dbeagle.resource.order=0` selects the CPU resource, so the tests do not depend
on a GPU. On Linux, replace `$(brew --prefix)/lib` with the library directory from
the table above. In an IDE, add the same three options to the VM options of the
run configuration.

The macOS Apple Silicon CLI ZIP includes its own BEAGLE build, so its users do not
need to install BEAGLE (see the [CLI guide](../../docs/beast3-cli.md)).
