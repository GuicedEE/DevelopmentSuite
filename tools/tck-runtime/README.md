# Guiced TCK runtime replay

The [hosted replay](../../.github/workflows/tck-runtime-replay.yml) verifies the build and runtime inputs for [DevelopmentSuite #16](https://github.com/GuicedEE/DevelopmentSuite/issues/16). The DevelopmentSuite commit pins the product, parent, BOM, service wrappers and TCK harness through Git submodule commits. Services in turn pins Guice Core. The `tck-runtime` reactor assembles the Guiced dependencies used by the pinned TCK, and Maven Central supplies released third-party dependencies.

Run from a disposable checkout of the DevelopmentSuite revision, with Git, JDK 25 and Python 3.11 or newer.

```sh
python tools/tck-runtime/replay.py
```

The replay initializes the selected submodules at their recorded revisions and creates a fresh Maven repository under `tools/tck-runtime/target/tck-runtime-*/`. It builds the Maven flatten plugin, Guiced BOMs, parent and runtime from source. Maven is configured to use only Maven Central as a remote repository, and the replay checks that every SNAPSHOT artifact was installed locally. The existing TCK script installs the checksum-verified Jakarta Core Profile support artifacts into the same repository.

The replay installs and tests the harness, test-compiles every module in the pinned TCK reactor, validates the complete generated module paths for each existing JPMS lane, and runs the Config archive-isolation fixture without the CDI bridge and three Health HTTP checks with the explicit add-on. The named startup probe also checks plain injection, CDI provider discovery, and both modes of Config, Health and standalone REST on separate complete module paths. These are the acceptance checks for the reproducible runtime. The full compatibility run has its own acceptance criteria in [MicroProfile-TCK #18](https://github.com/GuicedEE/MicroProfile-TCK/issues/18).

The evidence directory includes the source commit map, toolchain and Maven logs, effective POMs, per-suite resolved dependency trees, repository artifact SHA-256 hashes, JPMS manifests and Surefire reports. The workflow uploads that directory for each run.

The [Core Profile 10 assembly](core-profile-10/pom.xml) imports the profile BOM before the general Guiced BOM. The replay resolves the runtime dependencies without test scopes, validates the complete module path, checks the API versions and package owners, and starts the Guiced runtime with a named probe. The probe exercises CDI lookup, the Guiced REST delegate and the Health HTTP endpoint.

The assembly carries no Jakarta REST client implementation: the Guiced products use Vert.x and the Guiced `rest-client`, and RESTEasy may only ever be an opt-in extra tied to the CDI add-on, never part of this graph. A deployment that calls `ClientBuilder` therefore finds no provider, and the one Jakarta REST TCK method that does (`spec.context.server.JAXRSClientIT#applicationInjectionTest`) fails with `Provider for jakarta.ws.rs.client.ClientBuilder cannot be found`. That is recorded as an open required-case gap, not an exclusion: the open decision is whether Guiced ships its own CDI-free Vert.x-based `ClientBuilder` or the method is accepted as a gap for the submission. An earlier revision of this graph carried the RESTEasy client with the Guiced `resteasy-core` and `httpclient` wrappers (commit `002cbed`), and the 2515 passed result of the Jakarta REST lane with it is superseded.

The [Core Profile TCK reference guide](https://jakarta.ee/specifications/coreprofile/10/) defines signature testing at the component level. The replay runs five checks with the shipped APIs and checksum-pinned TCK inputs. It uses SigTest for Annotations and CDI/Interceptors, and launches the unmodified JSON-P, JSON-B and REST signature tests with the complete product module path. The signature tools and test classes sit on a separate runner classpath.

The CDI/Interceptors check selects every package in the official CDI 4.0.13 signature map under `jakarta.decorator`, `jakarta.enterprise` and `jakarta.interceptor`. SigTest 1.5 uses exact package names, so the runner expands those namespaces to the 16 packages and 209 classes in the map. A control omits `BeanContainer` from a separate staging directory and requires SigTest to detect the removal. The Annotations 3.0 control requires SigTest to detect the removal of `jakarta.annotation.ManagedBean`.

The output includes the full module path and SHA-256 hashes, dependency tree, module resolution, and all signature reports. `core-profile-10-signatures/inputs.json` identifies the exact TCK distributions, signature maps, runner JARs and shipped API inputs. It also records the static and reflection package checks from the three JUnit runners.
