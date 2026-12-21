# Guiced 2.8.0

Status: **Published to Maven Central on 22 December 2026 and verified.** All 130 release components (112 JPMS modules plus BOMs, parents and Versioner) reached state `PUBLISHED` in four deployments, and the publish script re-read the bytes from Central. The same artifacts are on `maven.guiced.net/releases`. The development line continues as `2.9.0-SNAPSHOT`.

## Highlights

Share CORS policies across a package, configure persistence in Java, sort and page query results, cache selected entities, portable service discovery, two WebAssembly walkthroughs, reactive persistence, networking and JSON updates, metrics and tracing, and service integrations. The website [releases page](https://guicedee.com) carries the full cards. From 2.8.0 applications start with the no-argument `run()` overload.

## Maven Central publication

| Batch | Components | Files | Size | Deployment ID |
|---|---:|---:|---|---|
| versioner | 1 | 1 | 0.0 MiB | `404828aa-4a2f-46f8-bce8-c62ab15666c6` |
| boms | 17 | 17 | 0.1 MiB | `02a80fd1-d04e-4db5-ade2-987684152bb9` |
| services | 76 | 304 | 835.8 MiB | `7f949501-829a-444e-b7cb-d872ca272f09` |
| modules | 36 | 144 | 16.6 MiB | `d326ef0b-64c1-46a3-80bf-c897b3d58c95` |

Receipts and per-component verification files are in `target/release-2.8.0/production/` (build output, not committed). Unlike 2.6.0, no organization quota blocked the upload.

The path, in order:

1. Publish `2.8.0-SNAPSHOT` to guiced.net, then bump every `2.8.0-SNAPSHOT` reference to `2.8.0` and publish the release to guiced.net (see [Guiced Maven publishing](../GUICEDNET-PUBLISHING.md)).
2. `python publish-guicedee-release.py audit` — 130 components and 112 JPMS JARs audited locally.
3. Stage the exact built artifacts (`flatter.pom` as `.pom`, jar, sources, javadoc) into the `~/.m2` layout the script reads. The guiced.net release skipped the install step, so staging keeps the Central bytes identical to guiced.net.
4. `python publish-guicedee-release.py prepare` — signs with the release GPG key and builds the four bundles. Run from PowerShell with `MAVEN_GPG_PASSPHRASE` set.
5. `python publish-guicedee-release.py run` — uploads each bundle to the Central Publisher API with `publishingType=AUTOMATIC`.
6. `python publish-guicedee-release.py verify` — downloads the published files from Central and checks them.

Central artifacts carry `.asc` signatures; the guiced.net copies do not.

## Build workarounds on Windows

- Pass `-Dmaven.install.skip=true` when other Java processes hold `~/.m2` SNAPSHOT jars open.
- Use `-Daether.connector.basic.parallelPut=false` for the guiced.net upload. Parallel uploads of large javadoc jars were reset and retries then returned HTTP 409.
- Quote `-D...` arguments in PowerShell, which otherwise splits them at the dot.
- Run `deploy-guicednet.py` and signing from PowerShell, not Git Bash.

## Dependency resolution in CI

The shared workflows (`GuicedEE/Workflows`: `projects.yml`, `bom.yml`, `bom-submodules.yml`) now list the guiced.net releases and snapshots repositories as plugin repositories as well as dependency repositories, so builds can resolve Guiced Maven plugins. `mcp` and `website-backend` carry a project `.mvn/settings.xml` and run Maven 4 in CI.

## Known issues

- `TelemetryJackson3IT.configurationConversionAcceptsJackson3ObjectMapper` fails with `ClassNotFoundException` for `io.opentelemetry.api.incubator.config.DeclarativeConfigProperties`: the telemetry-core POM relocates and excludes that class while the test loads it by its original name. It is in the immutable 2.8.0 release and will be fixed in 2.9.0-SNAPSHOT.
- Tests that bind fixed ports or read a live kubeconfig fail on a developer machine that already uses those resources. These were environment failures, not release regressions.

## Website

The Guiced website now presents 2.8.0 as the release and 2.9.0-SNAPSHOT as the snapshot channel.
