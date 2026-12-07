# Guiced TCK runtime replay

The [hosted replay](../../.github/workflows/tck-runtime-replay.yml) verifies the build and runtime inputs for [DevelopmentSuite #16](https://github.com/GuicedEE/DevelopmentSuite/issues/16). The DevelopmentSuite commit pins the product, parent, BOM, service wrappers and TCK harness through Git submodule commits. Services in turn pins Guice Core. The `tck-runtime` reactor assembles the Guiced dependencies used by the pinned TCK, and Maven Central supplies released third-party dependencies.

Run from a disposable checkout of the DevelopmentSuite revision, with Git, JDK 25 and Python 3.11 or newer.

```sh
python tools/tck-runtime/replay.py
```

The replay initializes the selected submodules at their recorded revisions and creates a fresh Maven repository under `tools/tck-runtime/target/tck-runtime-*/`. It builds the Maven flatten plugin, Guiced BOMs, parent and runtime from source. Maven is configured to use only Maven Central as a remote repository, and the replay checks that every SNAPSHOT artifact was installed locally. The existing TCK script installs the checksum-verified Jakarta Core Profile support artifacts into the same repository.

The replay installs and tests the harness, test-compiles every module in the pinned TCK reactor, validates the complete generated module paths for each existing JPMS lane, and runs the Config archive-isolation fixture and three Health HTTP checks. These are the acceptance checks for the reproducible runtime. The full compatibility run has its own acceptance criteria in [MicroProfile-TCK #18](https://github.com/GuicedEE/MicroProfile-TCK/issues/18).

The evidence directory includes the source commit map, toolchain and Maven logs, effective POMs, per-suite resolved dependency trees, repository artifact SHA-256 hashes, JPMS manifests and Surefire reports. The workflow uploads that directory for each run.
