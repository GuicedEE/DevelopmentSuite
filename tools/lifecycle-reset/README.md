# Packaged GuicedEE lifecycle reset

The probe starts GuicedEE with setting A, awaits readiness, and reads A through
an owned Vert.x event-bus consumer. It destroys that generation, checks that
repeated destruction is idempotent, then injects a deliberate asynchronous
startup failure after registering another consumer. It explicitly destroys the
failed generation and starts with setting B in the same process. It checks that
the injector and Vert.x instances differ, that the event bus returns B at the
same address, and that event-loop thread counts return to baseline after each
destroy. Each successful generation deploys a verticle with a periodic timer
and sends scoped work to a Vert.x worker. The fixture checks that both verticles
stop once, A's timer remains stopped during B, and an independent caller-owned
Vert.x runtime still processes callbacks. The baseline includes that caller's
event loop. The test uses local Vert.x and has no external services or durable data.

| Packaging | Discovery | Applicability |
| --- | --- | --- |
| Modular JVM JAR with the complete staged module path | ClassGraph scan | Supported |
| Modular JVM JAR with the complete staged module path | SPI | Supported |
| Linux x86-64 GraalVM native executable | SPI | Supported test target |
| GraalVM native executable | ClassGraph scan | Runtime scanning is unavailable in the closed-world image |
| Browser-only Wasm/JavaScript | Both server discovery modes | No server injector, Vert.x event loop, or server lifecycle in this fixture |

## Run from DevelopmentSuite

Use Java 25, Maven 4 and a recursive checkout. Install the pinned runtime and
BOM artifacts into an isolated Maven repository before compiling the fixture.
The workflow uses the repository's pinned GraalVM installer for the native row.

```bash
reset_repo=$(mktemp -d)
settings=tools/native-toolchain/central-settings.xml
maven=(./mvnw -B -ntp -s "$settings" -is "$settings" "-Dmaven.repo.local=$reset_repo")
build=(-Dmaven.test.skip=true -Dmaven.javadoc.skip=true -Dgpg.skip=true)
"${maven[@]}" "${build[@]}" -f GuicedEE/services/Maven/flatten-maven-plugin/pom.xml clean install
"${maven[@]}" "${build[@]}" -Pguicedee-boms install
"${maven[@]}" "${build[@]}" '-P?guicedee-boms,?guicedee,?services' -pl GuicedEE/native-image,GuicedEE/inject -am clean install
"${maven[@]}" -f tools/lifecycle-reset/pom.xml clean package
bash tools/lifecycle-reset/run.sh jpms scan target/reset/jpms-scan
bash tools/lifecycle-reset/run.sh jpms spi target/reset/jpms-spi
# With JAVA_HOME and PATH pointing to the pinned GraalVM JDK:
"${maven[@]}" -f tools/lifecycle-reset/pom.xml -Pnative clean package
bash tools/lifecycle-reset/run.sh native spi target/reset/native-spi
```

Each row retains the launch command, output, and SHA-256 for the fixture and all
staged runtime JARs. The native row also hashes the executable. The CI artifact
includes the checkout and submodule revisions, toolchain versions and build logs.
See the [workflow](../../.github/workflows/lifecycle-reset.yml) and the
[ownership inventory](../../docs/lifecycle-reset/ownership.md).

## Native Cerial and Excel probes

Use the pinned GraalVM on Linux x86-64. With the candidate Cerial, Excel, and
JSON artifacts installed in the same Maven repository as the injector, stage
the fixture JARs and dependency directories.

```bash
"${maven[@]}" -f tools/lifecycle-reset/cerial/pom.xml clean package
"${maven[@]}" -f tools/lifecycle-reset/excel/pom.xml clean package
export NATIVE_IMAGE_OPTIONS='--parallelism=4 -J-Xmx5g'
bash tools/lifecycle-reset/run-native-owner.sh core target/reset/native-core
bash tools/lifecycle-reset/run-native-owner.sh cerial target/reset/native-cerial
bash tools/lifecycle-reset/run-native-owner.sh excel target/reset/native-excel
```

The runner lists every staged JAR on the native-image module path so Native
Image sees the embedded reachability metadata. Cerial uses two disposable PTYs
and carries the Linux x86-64 jSerialComm JNI and library metadata in its fixture.
Excel uses the POI and XMLBeans metadata from the Formats example and enables
the legacy charsets used by POI. Each evidence directory retains the executable,
commands, hashes, and logs. These probes launch in SPI mode.

## Native broker, JCache, Kotlin and XML probes

Stage the fixture POMs under `tools/lifecycle-reset` with the candidate broker
adapters, Hazelcast and JCache wrappers, Kotlin runtime, and representations.
The shared native runner uses the same pinned toolchain and staged module path.

```bash
for owner in mail kafka rabbit ibmmq jcache representations; do
  "${maven[@]}" -f "tools/lifecycle-reset/$owner/pom.xml" clean package
  bash tools/lifecycle-reset/run-native-owner.sh "$owner" "target/reset/native-$owner"
done
```

The JCache probe starts its own loopback members and clients. The representations
probe selects two bundled JAXB providers and cancels and restarts the Kotlin
coroutine runtime in a single native process. The broker lanes build executables
for the broker runner. Use the same workspace from PowerShell with a Linux
Docker engine. Add `-DockerEndpoint` when the default Docker context is unsuitable.

```powershell
pwsh -File tools/lifecycle-reset/run-native-brokers.ps1 -Lane mail -Evidence target/reset/native-mail
pwsh -File tools/lifecycle-reset/run-native-brokers.ps1 -Lane kafka -Evidence target/reset/native-kafka
pwsh -File tools/lifecycle-reset/run-native-brokers.ps1 -Lane rabbit -Evidence target/reset/native-rabbit
pwsh -File tools/lifecycle-reset/run-native-brokers.ps1 -Lane ibmmq -Evidence target/reset/native-ibmmq
```

The broker runner creates a private network, verifies readiness, records the
native output and removes the disposable containers and network. The IBM MQ
runner records queue handles and depth from the live queue manager at each
checkpoint.

Pass `-Jvm -DiscoveryMode scan` to run the same staged broker probes with
ClassGraph. The Mail lane's `-SmtpTls` profile uses authenticated STARTTLS in
A and authenticated implicit TLS in B, with temporary self-signed fixture
certificates. The IBM MQ lane's `-DurableTopic` profile checks that a
publication sent while A was offline survives the switch to B and is delivered
once when A resumes.

## Packaged Services providers and classloader reclamation

Package the `providers` and `representations` fixture POMs against the
candidate artifacts. Run both entry points on their staged module paths in
`spi` and `scan` modes.

- `com.guicedee.acceptance.providers/com.guicedee.acceptance.providers.ProviderResetProbe <mode>`
  verifies Hibernate Validator clock changes and OpenPDF document text in two
  generations and checks that caller-owned resources remain usable.
- `com.guicedee.acceptance.representations/com.guicedee.acceptance.representations.RepresentationResetProbe <mode> <loader-dir> reclaim`
  verifies provider changes and waits for the JVM to collect both retired
  provider classloaders. Use a fresh directory for each run.

## Application sequencing

Quiesce callers and finish or cancel their in-flight work before calling
`destroy()` from an application-owned thread. Await its return before changing
settings or calling `inject()` again. Reapply application-owned discovery
registrations and settings before explicit injection, then await
`getLoadingFinished()` before serving requests. Reacquire bindings and handles
from the new injector. Keep borrowed resources and durable data under their
caller's ownership.

An asynchronous startup failure is observable through `getLoadingFinished()`.
Destroy the failed generation before an explicit retry. The runner gives each
probe process a deadline, since an unbounded custom teardown hook can delay
`destroy()`. Executable `GuiceApplication.run` owns process exit on startup
failure. Use the lower-level context API for an application-controlled retry.
