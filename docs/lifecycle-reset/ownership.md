# GuicedEE lifecycle ownership and reset coverage

Audit baseline: DevelopmentSuite `bfd618de7592fed35e67541a1a5aab3258e140d6`
(master). The original inventory was written against
`0a209985920412a3feda565efa81bf91d79aa7ec`. Since then the lifecycle fixes were
committed into the submodules, so 29 submodule pointers differ. This audit read
the source at the pinned revisions in [Audited revisions](#audited-revisions).
Two working trees differed from their pins when the audit ran:
`GuicedEE/config` is checked out at `a086e870` (pin `98ba4241`) and
`GuicedEE/client` has uncommitted edits to `CallScopeProperties` and its test.
Neither affects a hook described below.

The [packaged fixture](../../tools/lifecycle-reset/README.md) exercises the
injector and local Vert.x, and the `tools/lifecycle-reset/<owner>` fixtures
exercise the owner paths listed under [Executed evidence](#executed-evidence).
A hook in source records an owner; completion and resource isolation need an
executed result. Statements below marked **Source** come from reading the code
and have no executed counterpart.

## How to read this inventory

Classification of each directory under `GuicedEE/`:

- **Direct**: the module owns a runtime resource, a static registry or a hook
  that `destroy()` must release.
- **Integration**: no resource of its own. It contributes bindings, routes or
  metadata, and its lifecycle is verified through the module that owns the
  resource. The owning module is named.
- **N/A**: no runtime obligation, with the reason.

Evidence status: **Executed** (A, destroy, B ran, with the stated resource
checks), **Partial** (some configurations ran), **Outstanding** (no executed
reset) or **Source** (read only). All executed runs so far are local. Hosted CI
runs only the core packaged matrix (`.github/workflows/lifecycle-reset.yml`).
The evidence was gathered on working trees built on the `0a209985` baseline with
local changes. Those changes are now committed, but the executed trees were not
hashed against the pinned commits, so a rerun on the pinned revisions is still
needed to claim results at those revisions.

## Shutdown order

`GuiceContext.destroy()` runs `IGuicePreDestroy` providers loaded through
`ServiceLoader` (no injection), ordered by `shutdownSortOrder()` (default
`sortOrder()`), isolating each failure, then closes the scan result and clears
service caches, discovery registrations, scan roots and `GuiceConfig`. Observed
orders:

| Phase | Hooks |
| --- | --- |
| First | `JobService` (`MIN+8`), Service Registry (`MIN+100`), Consul deregistration (`MIN+700`), managed HTTP listeners (`MIN+800`) |
| Middle | CDI, health, fault tolerance, service discovery and other default-ordered hooks |
| Before Vert.x | Kotlin coroutines (`MAX-2000`), Kafka, RabbitMQ, IBM MQ, Mail, Cerial and Persistence (`MAX-1000`), Metrics (`MAX-250`) |
| Vert.x | `VertXPostStartup` closes Vert.x and its registries (`MAX-200`) |
| After Vert.x | Hazelcast (`MAX-100`), Config, RuntimeAutoconfigure and Vert.x auth (`MAX-50`), Telemetry (`MAX-25`), XML contexts (`MAX`) |

Destroy is exactly-once per generation. Concurrent callers await the owner, and
re-entry on the owning thread returns. A failure in startup calls `destroy()`
itself and completes `getLoadingFinished()` exceptionally. An implicit injector lookup after
destroy throws. An explicit `inject()` starts a new generation once the previous
one has stopped.

## Inventory

Hooks are the `provides` clauses in each `module-info.java` plus the classes
that implement them. "Owner issue" is where executed evidence is recorded.

### Core: inject, client, cdi, config, runtime-autoconfigure, vertx, kotlin, representations

| Module | Class | Hooks and owned state (source) | Async completion | Evidence |
| --- | --- | --- | --- | --- |
| `inject` | Direct | `GuiceContext` owns injector, scan result, service-loader caches and a `Lifecycle` (ready/stopped futures). One JVM shutdown hook is installed on first start and never removed (guarded by a flag). `JobService` is an `IGuicePreDestroy` that cancels Vert.x timers and clears its pool, cron and queue registries. It owns no executor: tasks run on Vert.x workers. | `getLoadingFinished()` per generation. Destroy awaits `stopped`. | **Executed**: [Inject #7](https://github.com/GuicedEE/GuicedInjection/issues/7) 25 tests, plus packaged JPMS scan, JPMS SPI and Linux native SPI ([#63](https://github.com/GuicedEE/DevelopmentSuite/issues/63)). Concurrency and stale-handle cases still **Outstanding**. |
| `client` | Direct (SPI and scope holder) | Defines the lifecycle SPIs. `GuicedEEClientStartup`, `GuicedEEClientPostStartup` and a module contribute bindings. `CallScoper` keeps scope maps in Vert.x `ContextLocal`, so state follows the Vert.x context. `Discovery` registrations and `JsonRepresentation` provider are cleared by destroy. Caller registrations persist (see F10). | Call-scope exit hooks run on context exit. | **Executed** in the core fixture (call scope reaches worker). Client tests 160 passed ([Services #172](https://github.com/GuicedEE/Services/issues/172#issuecomment-7459965451)). |
| `cdi` | Direct | `CdiPostStartup`, `CdiPreDestroy` (drains the application context, observers and lifecycle) and `CdiRequestContext.OnExit` (call-scope exit). No static registries; `ScopedValue` only. | Destroy is synchronous. | **Executed**: [CDI #7](https://github.com/GuicedEE/GuicedCDI/issues/7#issuecomment-7458469246) (9 tests plus SPI). TCK correlation and failure after an active request context **Outstanding**. |
| `config` | Direct | `MicroProfileConfigContext` is pre-startup and pre-destroy. It builds `SmallRyeConfig` on a Vert.x worker. Destroy clears the static reference and releases only a configuration GuicedEE registered. A caller-registered configuration is borrowed. `ScanConfig` and a binder contribute configuration. | Startup future from `executeBlocking`. | **Executed**: [Config #3](https://github.com/GuicedEE/microprofile-config/issues/3#issuecomment-7458469517) (A/B, removed property, rollback, caller-owned). Config listeners, custom resolvers and classloader reclamation **Outstanding**. |
| `runtime-autoconfigure` | Direct | `RuntimeAutoConfigurePreStartup` is pre-startup and pre-destroy. Destroy clears detected environment, provider id, resolved options and annotation defaults. It never calls `System.setProperty`. | Synchronous. | **Executed** (simulated Azure A, disabled, then B) in the Config comment above. Real-cloud detection **Outstanding** (unsupported in CI). |
| `vertx` | Direct | `VertXPreStartup` owns the Vert.x instance (`buildClustered()` when a cluster configurator is enabled) in static fields. `VertXPostStartup` is the pre-destroy that closes it. Closing is awaited (20 s), also covers a startup still in flight, then resets the event, verticle and codec registries. `VertxAuthPreDestroy` resets auth providers. Abstract `RedisModule`, `GrpcModule` and `ProxyModule` implement `IGuicePreDestroy` (see F8). | `closeVertx()` future. Refuses to run on an event loop. | **Executed**: [Vert.x #7](https://github.com/GuicedEE/Guiced-Vert.x/issues/7#issuecomment-7458469791) (event bus, timer, verticle, worker call scope, caller-owned runtime) in JPMS scan, SPI and native SPI; `VertxShutdownOwnershipTest`; loader reclamation ([Services #172](https://github.com/GuicedEE/Services/issues/172#issuecomment-7468179017)). **Outstanding**: clustered startup, Redis, gRPC, proxy and wider subscription coverage. |
| `kotlin` | Direct | `KotlinShutdown` closes `GuicedCoroutines` (rejects new work, cancels the `SupervisorJob`, completes after scope cleanup) before adapters and Vert.x. Reads only the `"default"` context. | Close completes after cancellation. | **Executed**: suspended call cancelled and runtime renewed, JVM SPI and scan plus native SPI ([Services #172](https://github.com/GuicedEE/Services/issues/172#issuecomment-7461040917)). Kotlin 10 and Mutiny 5 tests. |
| `representations/json` | Direct | `ObjectMapperBinder` is module, pre-startup and pre-destroy. It captures a caller mapper at start and restores it, then clears the cached Vert.x codec mapper. | Synchronous. | **Executed**: A/B serializer, caller mapper restored, native SPI ([Services #172](https://github.com/GuicedEE/Services/issues/172#issuecomment-7459965451)). |
| `representations/xml` | Direct | `XmlContextShutdown` clears the JAXB context cache (last in order). | Synchronous. | **Executed**: one JAXB context per generation, factory switch, native SPI. |
| `representations/excel` | N/A (no lifecycle provider) | A workbook is owned by each reader or its caller. `ExcelReader` releases input on open or sheet failure. | n/a | **Executed**: five tracked streams closed, caller workbook usable; JVM SPI and scan plus native SPI ([Services #172](https://github.com/GuicedEE/Services/issues/172#issuecomment-7460369906)). |

### HTTP, protocol and web hosts

All depend on `vertx`; HTTP servers they create from the shared Vert.x are
closed when it closes. Only the managed listener group has an explicit hook.

| Module | Class | Hooks and owned state (source) | Evidence |
| --- | --- | --- | --- |
| `web` | Direct | `ManagedHttpListenersLifecycle` (post-startup and pre-destroy) starts `ManagedHttpListenerGroup`, a single-use group with its own private one-thread Vert.x runtime, and closes it (10 s). `VertxWebServerPostStartup` builds the main router and servers on the shared Vert.x. Static `VertxWebRouterRegistry` holds dedicated sub-routers and is never cleared (F1). | **Executed**: [Web #4](https://github.com/GuicedEE/GuicedVertxWeb/issues/4#issuecomment-7458699076) (bind failure, release and rebind, route 404 in B, chunked response closed) via `WebResetTest` and `ManagedHttpListenerTest`. TLS and dedicated verticle routers **Outstanding**. |
| `rest` | Direct (static state) | Pre-startup `GuicedRestPreStartup`, `RestServiceScannerConfig`, `RestModule`. No destroy hook. Static `EventLoopHandler.workerExecutors` and `SecurityHandler` default handlers are never reset (F2). `RestUriInfo` uses a `ThreadLocal`. | **Outstanding**. `ParallelRestTest` only destroys at teardown. |
| `rest-client` | Direct (static state) | Pre-startup `RestClientPreStartup` triggers `RestClientRegistry.scanAndRegisterEndpoints()`. No destroy hook. Static endpoint registry with a `scanned` latch, static `webClientCache` and `OAuth2TokenManager.tokenCache` (F3). | **Outstanding**. |
| `websockets` | Direct (static state) | Post-startup `VertxSocketHttpWebSocketConfigurator`. Public static group, consumer and call-scope maps are cleaned per socket on close; no destroy hook (F5). | **Outstanding**. One test. |
| `webservices` | Direct (static state) | Post-startup `WebServicePostStartup` creates a CXF `Bus` and sets it as the default. Static `WSContext` holds the transport factory and endpoint set. No destroy hook (F4). | **Outstanding**. |
| `graphql` | Integration | `GraphQLModule` (eager `GraphQLOptions` singleton) and a router configurator. No static state. The remote gateway creates a `WebClient` per request and introspection and does not close it (F6). | **Outstanding**. |
| `openapi` | Integration | `OpenAPIModule` plus `OpenAPIRegistryPostStartup`, which merges remote specs through a `WebClient` it closes when the merge settles. It reaches Service Registry by reflection. Static state is constant (`ignored`, location loaders). | **Outstanding**. |
| `swagger-ui` | Integration | Scan exclusions and a `VertxRouterConfigurator` that mounts static files on the router. Reads system properties and environment per router. No static state. | **Outstanding** (follows the web router). |
| `mcp` | Direct | Pre-startup creates a static `RuntimeHolder` runtime from the environment. `McpRuntime` builds its own private `Vertx.vertx()`. Post-startup starts HTTP and stdio servers; `McpPreDestroy` stops them, closes that Vert.x (10 s) and clears the holder (F7). | **Outstanding**. 7 tests, none on reset. |
| `website-backend` | Integration | `Boot.main` calls `GuiceApplication.run` (process owns exit). The module is empty. Routes, health checks (`BackendLivenessCheck`, `ServiceRegistryReadinessCheck`) and the CORS configurator use shared services; telemetry disabled. No own resources. | **Outstanding** (host-level check). No tests. |

### Integrations with external systems

| Module | Class | Hooks and owned state (source) | Evidence |
| --- | --- | --- | --- |
| `kafka` | Direct | Pre, post and `KafkaPreDestroy`. Closes topic and package consumers, producers and admin clients (30 s, off the event loop) at `MAX-1000`, then clears maps and discovery. Caller clients are not tracked. | **Executed**, disposable Kafka 4.2.2: JVM SPI and scan, native SPI; A/B, zero members after destroy, invalid deserializer, disabled ([Integrations #2](https://github.com/GuicedEE/GuicedKafka/issues/2#issuecomment-7459925002), [native](https://github.com/GuicedEE/GuicedKafka/issues/2#issuecomment-7460806279), [scan](https://github.com/GuicedEE/GuicedKafka/issues/2#issuecomment-7468256503)). Broker TLS and SASL **Outstanding**. |
| `rabbitmq` | Direct | Pre, post and `RabbitMQPreDestroy` (stops owned clients, clears queues and discovery). The prior inventory listed no destroy hook. | **Executed**, RabbitMQ 4: JVM, scan, native SPI; one consumer per generation, zero after destroy, bad credentials, disabled ([JVM](https://github.com/GuicedEE/GuicedKafka/issues/2#issuecomment-7460199162), [native](https://github.com/GuicedEE/GuicedKafka/issues/2#issuecomment-7461035006)). TLS and SASL **Outstanding**. |
| `ibmmq` | Direct | Pre, post and `IBMMQPreDestroy` (stops pollers with a 30 s wait, closes consumers, contexts, publishers and factories). | **Executed**, IBM MQ 9.4: JVM, scan, native SPI; queue handles and depth zero after destroy, missing queue, durable topic offline replay (JVM scan and native). TLS and SASL **Outstanding**. |
| `mailclient` | Direct | Pre, post and `MailClientPreDestroy` (awaits pool close, clears definitions). | **Executed**, Mailpit: JVM, scan with authenticated STARTTLS and implicit TLS, native SPI ([Mail and Cerial](https://github.com/GuicedEE/GuicedKafka/issues/2#issuecomment-7460387194)). Trust-chain validation **Outstanding**. |
| `cerial` | Direct | `CerialPortsBindings` (module) and `CerialPreDestroy`, which destroys every connection in a static registry, stopping idle and retry timers. Ports open lazily. | **Executed** on two Linux PTYs: JVM SPI and scan, native SPI ([Cerial native](https://github.com/GuicedEE/GuicedKafka/issues/2#issuecomment-7460582326)). Physical hardware and Windows **Outstanding**. |
| `persistence` | Direct | `PersistenceShutdown` (pre-startup and pre-destroy) stops registered `PersistService`s and closes owned pools with 10 s bounds, then resets descriptors and modules. `PersistenceStartup` starts services. `MongoModule` and `CassandraModule` are abstract bases that close their client (F8). Static `HibernateEntityManagerProperties` mappings are caller-supplied. | **Executed**: PostgreSQL 17 (Testcontainers), JVM only: committed row, caller pool survives, B reads A's row, old factory rejected ([Persistence #4](https://github.com/GuicedEE/GuicedVertxPersistence/issues/4#issuecomment-7458699380)). MySQL, MSSQL, Oracle, DB2, Mongo, Cassandra and packaged runs **Outstanding**. |

### Registry, discovery and clustering

| Module | Class | Hooks and owned state (source) | Evidence |
| --- | --- | --- | --- |
| `service-registry` | Direct | Pre, post and `ServiceRegistryPreDestroy`: marks the self entry DOWN, stops the health timer and `WebClient`, withdraws entries the generation registered and restores displaced caller entries. Static maps hold services, aliases, instances and listeners. Caller listeners and entries are retained by design. | **Executed**: A-only advertisement removed, B endpoint rotated, caller entry preserved ([Registry #2](https://github.com/GuicedEE/ServiceRegistry/issues/2#issuecomment-7459015328)); 32 tests. |
| `service-discovery` | Direct | Pre-startup is also the pre-destroy. Clears discovered resolvers and options. Explicit `resolvers` registrations are caller-owned and kept. | **Executed**: Kubernetes resolver A to B, cached A resolver evicted, caller resolver survives ([Registry #2](https://github.com/GuicedEE/ServiceRegistry/issues/2#issuecomment-7458699792)). |
| `consul` | Direct | `ConsulPostStartup` is also the pre-destroy: deregisters each registration (10 s), closes its client and clears options. | **Executed**, Consul 1.21: external service retained, A and B registered and withdrawn. ACL token rotation **Outstanding**. |
| `consul-service-resolver` | Integration | `ConsulServiceResolverProvider` creates a `ConsulClient` on the shared Vert.x per resolution. The resolver comment says the Consul module owns the client, but this client is created here and `close()` is a no-op. No watch or timer. Lifecycle comes from `service-discovery`. | **Outstanding**. |
| `hazelcast` | Direct | Pre-startups for server and client, `HazelcastPreDestroy` shuts down the client and member, closes an owned JCache provider and clears configuration. Static `HazelcastProperties` (group name, address, start-local) are written at start and not reset (F11). | **Partial**: embedded members, clients, JCache manager closed and caller members survive ([Services #172](https://github.com/GuicedEE/Services/issues/172#issuecomment-7460228322)); JVM SPI, scan and native SPI. Hazelcast as Vert.x cluster manager and membership change **Outstanding**. |

### Observability and security

| Module | Class | Hooks and owned state (source) | Evidence |
| --- | --- | --- | --- |
| `telemetry` | Direct | `TelemetryPreStartup` (pre-startup and pre-destroy) calls `shutdownOwned()`: shuts the owned SDK, removes its JVM shutdown hook and resets the OpenTelemetry global only when it holds the owned instance. A caller global is kept. | **Executed**: [Telemetry #5](https://github.com/GuicedEE/GuicedTelemetry/issues/5#issuecomment-7459015590) (distinct exporters, caller global survives). Live OTLP **Outstanding**. |
| `metrics` | Direct | `MetricsPreStartup` closes the Graphite reporter and removes the owned shared registry. A caller registry is untouched. | **Executed** (same comment; fresh registry, Vert.x metrics disabled in B). Live Graphite **Outstanding**. |
| `health` | Direct | `HealthPreStartup` is configurator, pre-startup, post-startup and pre-destroy. Destroy clears the check classes and registries. | **Executed** (A then B check on a fresh registry). |
| `jwt` | Direct (no destroy hook) | Module and pre-startup rebuild the provider per injector. Only a `ThreadLocal` fallback is static. | **Executed** (B rejects A's token). Remote JWKS refresh **Outstanding**. |
| `fault-tolerance` | Direct | `FaultTolerancePreStartup` pre-destroy resets circuit and bulkhead caches. Two static virtual-thread executors (timeout, async) are not drained (F9). | **Executed** for circuit state (same comment). In-flight tasks **Outstanding**. |

### Services, build inputs and hosts

| Directory | Class | Reasoning | Evidence |
| --- | --- | --- | --- |
| `services` | Mixed | About 75 module POMs. Most repackage a third-party library as a named module with only a `module-info` (see [Services wrapper audit](#services-wrapper-audit-services-172)). GuicedEE-owned runtime code: `Google/guice-core`, `Hibernate/hibernate-core` and `hibernate-reactive`, `JCache/cache-api`, `cache-annotations-ri-guice` and `ri-common`, `Libraries/commercetools`, `keycloak`, `uadetector-*`, `MicroProfile/config-core`, `Vert.x/vertx-mutiny` and `JNI/nrjavaserial`. | **Executed (source audit complete)**: [Services #172](https://github.com/GuicedEE/Services/issues/172) executed JSON, XML, Kotlin, Excel, JCache with Hazelcast and Ehcache, Hibernate Validator, OpenPDF and loader reclamation, then unit-level A, destroy, B or reclamation tests for Guice (2 pins fixed), `Caching` (pin fixed), the JCache annotation module, the Hibernate scanner (open nested-jar handle fixed), `config-core`, uadetector and commercetools. Every other directory has a source-based applicability decision in the audit table. Live vendor Reactive and native-image runs of the services wrappers **Outstanding**. |
| `examples` | Integration (hosts) | 31 example groups. Each runs its own injector. The Redis, gRPC, proxy, Mongo and Cassandra example modules declare only `IGuiceModule` (F8). Kotlin examples declare their own pre-destroy providers. | **Outstanding** except the Kafka, RabbitMQ, IBM MQ, JCache and Excel fixtures that reuse them. |
| `microprofile-tck` | Direct (harness) | `ArchiveRuntime` starts one process per archive and destroys it forcibly on timeout. `ArchiveWorker` and `GuicedEEContainer` call `destroy()`. Reset is by process isolation. | **Outstanding**: [TCK #10](https://github.com/GuicedEE/MicroProfile-TCK/issues/10) has no evidence yet. |
| `website` | Direct (host) | It is a runnable JWebMP and GuicedEE application, not only content. `Boot.main` sets `HTTP_ENABLED` and `HTTP_PORT` system properties, calls `IGuiceContext.instance().inject()` and starts `ApplicationBuilderService` (static `AtomicReference`). Page `onDestroy` methods are Angular component hooks in the browser. | **Outstanding**: [Website #16](https://github.com/GuicedEE/Website/issues/16) documents the sequence but has no run. |
| `website-backend-jlink` | N/A | Packages `website-backend` as a jlink image and Dockerfile. The container process owns exit. | Covered by `website-backend`. |
| `native-image` | N/A (build time) | `GuiceNativeFeature`, substitutions and registration run at image build. No runtime server or teardown. Native SPI is required; runtime ClassGraph scanning is unsupported. | Native SPI runs in [#63](https://github.com/GuicedEE/DevelopmentSuite/issues/63) and owner fixtures. |
| `intellij-plugin` | N/A | IDE plugin (Gradle). References GuicedEE type names for wizards and code generation only. | None required. |
| `bom`, `parent`, `workflows`, `.mvn` | N/A | Dependency, build, CI or Maven wrapper configuration. | None required. |
| `target` | N/A | Git-ignored build and fixture output (`target/reset/*`). It is not an inventoried module. | None required. |

### Services wrapper audit (Services #172)

Every `pom.xml` under `GuicedEE/services` was classified from its source tree.
A directory is **pure repackaging** when `src/main` has no Java except a
`module-info` (built by moditect) or a one-class javadoc marker. Its runtime
state is the upstream library's and is created, owned and closed by the GuicedEE
integration that uses it, so a reset obligation is recorded against that
integration (named below), not the wrapper. A directory with GuicedEE or
modified upstream code was checked for static caches, threads and executors,
`ServiceLoader` or discovery caches, and class loader references.

| Directory | Class | Source finding | Decision and evidence |
| --- | --- | --- | --- |
| `Google/guice-core` | Direct | Static caches are weak keyed (`BytecodeGen`, `ChildClassDefiner`, `StackTraceElements`, `ClassValue` builders). `CycleDetectingLock` thread maps are cleared on unlock. Two held a retired generation's classes: `Annotations.cache` (value is a proxy that holds its own annotation type) and `InternalProvisionException.warnedDependencies` (strong `Dependency` keys). `lineNumbersCache` has soft values, released under memory pressure only. | **Fixed and executed**: weak values and weak identity keys. `AnnotationCacheLifecycleTest` and `ProvisionWarningLifecycleTest` collect a replacement loader and fail on the previous code (guice-core `73c8a78`). 18 tests. |
| `Google/aop` | N/A | `org.aopalliance` interfaces only (11 files, no fields). | None required. |
| `Google/guice-assistedinject`, `-grapher`, `-jmx`, `-jndi` | N/A | `module-info` only. Referenced from the BOM, not by any GuicedEE module. `guice-jmx` MBeans would be registered by an application-installed module, not by GuicedEE. | None required. |
| `Hibernate/hibernate-core` | Direct | Scanner and `ClassGraphScanner` hold no state; each call reads Guiced discovery or the context scan. `GuiceEntityProvider` resolves a provider once per instantiator (one session factory). Real defect: `ExplicitPersistenceScanner.resourceAt` used Hibernate's `NestedJarDescriptor`, which opens `jar:` URLs through the JVM-wide `JarFile` cache. The enclosing archive stayed open (locked on Windows) and a rewritten archive served stale entries. | **Fixed and executed**: uncached `JarInputStream` lookup. The Windows `@TempDir` failure was this leak, not the test. New `nestedJarLookupReleasesTheEnclosingArchiveForTheNextGeneration` rewrites the jar between generations and deletes it; red before, green after. 43 tests including `ScannerLifecycleResetTest` (A model absent in B, both discovery modes). Nested jars returned to Hibernate (`NestedJarDescriptor` in `resolveJarFileReference`) still use Hibernate's cached `openStream`, but only when Hibernate itself visits entries; the Guiced scanners do not. |
| `Hibernate/hibernate-reactive` | Integration | `ReactiveEntityManagerFactoryBuilder` is created per bootstrap and `ReactiveCollectionLoaderSingleKey` is a nested-class override. No static state, thread or cache. | N/A for reset. 2 builder tests pass (selected builder, options and failure boundary). The live Reactive session factory against PostgreSQL belongs to the persistence run ([Persistence #4](https://github.com/GuicedEE/GuicedVertxPersistence/issues/4)). |
| `Hibernate/hibernate-validator`, `hibernate-jcache` | N/A | Marker class plus repackaged upstream. `hibernate-jcache` keeps its `StrategyRegistrationProvider` under `META-INF/services_`, which is not a service descriptor path and is inactive. | Validator factory ownership executed in the providers fixture (A accepts, B rejects, caller factory usable). |
| `JCache/cache-api` | Direct | `Caching` keeps a static `WeakHashMap<ClassLoader, Map<String, CachingProvider>>`. A provider defined by its lookup loader refers back to that key, so the weak key was strongly reachable from its own value and a retired loader was never reclaimed (reproduced outside the repo: loader not collected after `close()` and GC). `setDefaultClassLoader` is caller state and is not reset. | **Fixed and executed**: registry values are weak, and each provider is anchored in a `ClassValue` on its own class (same instance per live loader). `CachingLifecycleResetTest`: two generations reclaimed, and live generations stay independent; red before the change. |
| `JCache/cache-annotations-ri-common` | Integration | `AbstractCacheLookupUtil.methodDetailsCache` is an instance map. `DefaultCacheResolverFactory` takes the provider's default `CacheManager`; caches it auto-creates belong to that manager and survive destroy by design (provider or caller owned, as for the Ehcache cycle in the executed JCache run). | Documented. Apps that need per-generation caches bind their own `CacheResolverFactory`. |
| `JCache/cache-annotations-ri-guice` | Direct | `CacheAnnotationsModule` (`IGuiceModule`) creates interceptors and the lazy context provider in `configure()`, one set per injector. `CacheLookupUtil` is an injector singleton. | **Executed**: `CacheAnnotationsLifecycleResetTest` (B has its own lookup util, resolver and store; A keeps its own; clearing A does not reach B). 7 tests. |
| `JCache/ehcache`, `JCache/hazelcast` | N/A | Marker or repackaged jar. Hazelcast members, clients and the JCache provider are closed by `HazelcastPreDestroy`. | Executed in the JCache run (JVM SPI and scan, native SPI). |
| `JCache/hazelcast-hibernate` | N/A | Repackaged upstream plus `Dummy`. Upstream `PhoneHomeService` has a static zero-core daemon executor and cancels its daily task in the region factory's `stop()`. | Released with the session factory ([Persistence #4](https://github.com/GuicedEE/GuicedVertxPersistence/issues/4)). It pings `phonehome.hazelcast.com` unless `hazelcast.phone.home.enabled=false`; a deployment decision, not a reset obligation. |
| `Apache/CXF/*`, `Apache/Commons/*`, `Apache/POI/*`, `Apache/httpclient`, `httpcore` | N/A | `module-info` only, except `cxf.version.Version` (immutable build metadata, read once) and `commons-collections4.FastHashMap` (collection, no static state). The CXF `Bus` lifecycle is owned by `webservices` (`WebServicePreDestroy`, finding F4). | None required here. |
| `Database/*` | N/A | JDBC and MSAL repackaging with native-image properties only. Driver registration is classloader scoped. | Exercised through persistence. |
| `JNI/jna-platform`, `jna-platform-bridge` | N/A | `module-info` and empty resources. JNA native library extraction is process scoped. | None required. |
| `JNI/nrjavaserial` | N/A (native) | `RXTXCommDriver.ports` is a static set but `getPortIdentifiers()` replaces it on every call. The native library loads once per JVM and cannot unload. The legacy `IGuiceModule` descriptor is empty. | Port open and close is owned by `cerial` (executed on PTYs). |
| `Jakarta/jakarta-security-jacc` | N/A | One javadoc-only class. | None required. |
| `Libraries/commercetools` | Direct | `ModelDiscovery` scopes the Reflections scan to one mapper build in a `ThreadLocal` that is removed in `finally`; nothing crosses threads, context loaders or generations. `JsonUtils.getConfiguredObjectMapper()` is the upstream per-class-loader default mapper, not a GuicedEE hook. | **Executed**: `ModelDiscoveryTest` (loader counts prove no retained index, nested scopes, failure cleanup) and `MapperDiscoveryParityTest`. 4 tests. |
| `Libraries/keycloak` | N/A | Eight Jackson 3 serializer, deserializer and `JsonSerialization` overrides. The static mappers are immutable and built once per class loader. No thread, executor or `GuicedEE` configuration. | None required. |
| `Libraries/json`, `kafka-client`, `mapstruct`, `swagger`, `openpdf`, `testcontainers`, `firebase-admin`, `graphql-java`, `mongodb-*`, `reactor-core`, `reactive-streams`, `resteasy-core`, `cloudevents`, `bcrypt`, `bson*`, `jandex`, `javassist`, `junit-jupiter`, `okio`, `oauth2-oidc-sdk`, `rabbitmq-client`, `scram`, `zstd-jni`, `java-dataloader` | N/A | Repackaged upstream (`module-info`, native-image metadata, service descriptors or a javadoc marker). `openpdf` ships an empty legacy `IGuiceModule` descriptor. `ibm-mq` is a POM aggregate. | Owners: broker and database integrations; OpenPDF and Validator ownership executed in the providers fixture. |
| `Libraries/uadetector-core`, `uadetector-resources` | Direct | `UADetectorServiceFactory` returned the first generation's parser forever. The update executor is created per `AbstractUpdateOperation` and shut down by the caller. | **Fixed and executed** earlier (`UADetectorLifecycleResetTest`, 2 tests, rerun). |
| `Maven/flatten-maven-plugin` | N/A | Build-time Maven plugin; runs in the build JVM. | None required. |
| `MicroProfile/config-core` | Direct | `AbstractLocationConfigSourceLoader` reads discovery per load. | **Executed**: `LocationLoaderLifecycleResetTest`, 2 tests (rerun). |
| `MicroProfile/telemetry-core`, `health-core`, `metrics-core`, `fault-tolerance-core`, `jwt-auth-api` | N/A | Marker class or `module-info` only. State is owned by the GuicedEE `telemetry`, `health`, `metrics`, `fault-tolerance` and `jwt` modules. | See those rows. |
| `Vert.x/vertx-mutiny` | N/A | `Vertx` and `HttpServer` wrap a supplied delegate; the only static is a type-argument constant. A Vert.x created through `Vertx.vertx()` is caller owned. | None required. |
| `Vert.x/vertx-hazelcast`, `vertx-kafka`, `vertx-rabbitmq`, `vertx-cassandra` | N/A | `module-info` only (`vertx-hazelcast` adds `default-cluster.xml`). Clients are closed by the integration that creates them. | Clustered Hazelcast is **Outstanding** under `hazelcast`. |
| `verification/native-consumers`, `untitled` | N/A | Native-image consumer fixtures and a scratch POM; not part of the runtime. | None required. |

Reproduce a unit result from `GuicedEE/services/<directory>` with
`mvn -o -B -ntp -Dmaven.repo.local=<scratch> -Dmaven.repo.local.tail=%USERPROFILE%/.m2/repository test`
(a scratch local repository keeps the shared `~/.m2` untouched).

## Configuration coverage

| Module | Default | Optional or custom | Disabled | Vendor-backed |
| --- | --- | --- | --- | --- |
| Core packaged fixture | Executed | Executed (caller-owned Vert.x) | Not covered (an injected startup failure cycle is) | n/a |
| `config`, `runtime-autoconfigure` | Executed | Executed (profile, property source, caller config) | Executed (detection off) | Simulated Azure only |
| `kafka`, `rabbitmq`, `ibmmq`, `mailclient` | Executed | Executed (SPI and scan, durable topic, STARTTLS and implicit TLS) | Executed (no fixture binding) | Executed on disposable brokers; TLS and SASL for brokers outstanding |
| `cerial` | Executed | Executed (caller-owned port) | Executed (unused binding) | PTY only |
| `persistence` | Executed (PostgreSQL) | Executed (caller pool) | Outstanding | Only PostgreSQL |
| `web` | Executed | Outstanding (TLS, per-verticle routers) | Outstanding | n/a |
| `service-registry`, `service-discovery`, `consul` | Executed | Executed (caller entries) | Outstanding | Consul and Kubernetes resolver (local) |
| `hazelcast` and JCache | Executed | Executed (client, member, Ehcache) | Executed (Ehcache selected) | Embedded only |
| `telemetry`, `metrics`, `health`, `jwt`, `fault-tolerance` | Executed | Executed (caller global, caller registry) | Executed for metrics and telemetry facade | Live OTLP, Graphite, JWKS outstanding |
| `rest`, `rest-client`, `websockets`, `webservices`, `graphql`, `openapi`, `swagger-ui`, `mcp`, `website-backend`, `consul-service-resolver` | Outstanding | Outstanding | Outstanding | n/a |

## Source findings that need an owner decision

These were found by reading the pinned source. Each needs either a fix or a
fixture to prove it harmless. None has an executed counterpart.

| Id | Module | Finding |
| --- | --- | --- |
| F1 | `web` | `VertxWebRouterRegistry.subRouters` is a static list with no clear. Dedicated per-verticle routers from A are mounted onto B's main router. |
| F2 | `rest` | `EventLoopHandler.workerExecutors` is static and keyed by pool name. B can receive A's `WorkerExecutor`, created on the closed Vert.x, for resources in a `@Verticle` worker pool. `SecurityHandler` default handler and provider statics are never reset. |
| F3 | `rest-client` | Nothing outside tests calls `RestClientRegistry.reset()`, so `scanned` stays true and B reuses A's endpoint definitions and resolved URLs. The static `webClientCache` keeps `WebClient`s created on A's Vert.x. The static `OAuth2TokenManager.tokenCache` keeps A's tokens. |
| F4 | `webservices` | The CXF `Bus` is created per startup, installed as the default bus and never shut down. `WSContext.transportFactory` and `registeredEndpoints` are static and not cleared. |
| F5 | `websockets` | Public static maps of consumers, sockets and call-scope properties are emptied only by socket close handlers. A close handler that fires after Vert.x is closed can leave consumers on the old event bus. |
| F6 | `graphql` | The gateway data fetcher and schema introspection create a `WebClient` per call and never close it. They are reclaimed only when Vert.x closes. |
| F7 | `mcp` | `McpRuntime` creates its Vert.x in the constructor. `stop()` returns early when `start()` never ran, so a failure between `McpPreStartup` and `McpPostStartup` leaks that Vert.x. `McpPreDestroy` throws if the runtime was never created. The stdio listener blocks on `System.in`, which an interrupt may not release. |
| F8 | `vertx`, `persistence`, examples | Abstract `RedisModule`, `GrpcModule`, `ProxyModule`, `MongoModule` and `CassandraModule` implement `IGuicePreDestroy`. Destroy loads hooks through `ServiceLoader<IGuicePreDestroy>`. The shipped example descriptors provide only `IGuiceModule`, and the closing lists are per-instance fields, so a loader-created hook instance would not see the module's clients. Closure then relies on Vert.x closing. |
| F9 | `fault-tolerance` | Static virtual-thread executors for timeout and asynchronous calls are not drained or cancelled at destroy. |
| F10 | `inject`, `client` | `registerModule(String)`, `scanModules` and Guice `Module` instances added through `IGuiceContext.registerModule(Module)` live in static interface fields that destroy does not clear. Scan roots and class registrations are cleared. B therefore reuses A's module instances unless the application resets them. |
| F11 | `hazelcast` | `HazelcastProperties` statics are written from A's options and not reset. A B generation without options falls back to A's start-local, group and address. |

## Corrections to the prior inventory

1. `JobService` does not own an executor. It cancels Vert.x timers and clears
   registries.
2. RabbitMQ has a pre-destroy provider. Hooks also exist in Config,
   RuntimeAutoconfigure, Consul, Metrics, Telemetry, Fault tolerance, Service
   Discovery, Hazelcast, JSON, XML and CDI. The row listed Health only.
3. MCP owns a private Vert.x. `website` is a runnable host, not content only.
   `website-backend` has an empty module and no routes of its own.
4. The "45 directories" count included `.mvn` and omitted the git-ignored
   `target`. There are 42 submodules plus the in-tree `native-image` and
   `website-backend-jlink`.
5. The web row now separates the one explicit hook (managed listeners) from the
   modules that depend on Vert.x closing and carry static state.

## Unsupported and out-of-scope targets

| Target | Status |
| --- | --- |
| Native image with ClassGraph scan | Unsupported. The closed world has no runtime scanning |
| Native image on Windows or macOS | Not tested. Evidence is Linux x86-64 GraalVM CE `25.6.5.1+2.1` |
| Browser-only Wasm or JavaScript | No server injector or event loop to reset |
| Physical serial hardware | Not exercised. PTYs only |
| Native runs for Web, REST, persistence, registry, telemetry | None. Only core, Cerial, Excel, Mail, Kafka, RabbitMQ, IBM MQ, JCache, Kotlin and XML have native SPI runs |
| Classloader reclamation under native image | Not applicable (closed world). JVM reclamation proven for JSON and XML providers |

## Executed evidence

| Owner issue | Result links |
| --- | --- |
| [Inject #7](https://github.com/GuicedEE/GuicedInjection/issues/7) | [25 tests](https://github.com/GuicedEE/GuicedInjection/issues/7#issuecomment-7458328759) |
| [CDI #7](https://github.com/GuicedEE/GuicedCDI/issues/7) | [A/B fixture](https://github.com/GuicedEE/GuicedCDI/issues/7#issuecomment-7458469246) |
| [Config #3](https://github.com/GuicedEE/microprofile-config/issues/3) | [A/B and autoconfigure](https://github.com/GuicedEE/microprofile-config/issues/3#issuecomment-7458469517) |
| [Vert.x #7](https://github.com/GuicedEE/Guiced-Vert.x/issues/7) | [Packaged and native](https://github.com/GuicedEE/Guiced-Vert.x/issues/7#issuecomment-7458469791) |
| [Web #4](https://github.com/GuicedEE/GuicedVertxWeb/issues/4) | [Loopback listeners](https://github.com/GuicedEE/GuicedVertxWeb/issues/4#issuecomment-7458699076) |
| [Persistence #4](https://github.com/GuicedEE/GuicedVertxPersistence/issues/4) | [PostgreSQL 17](https://github.com/GuicedEE/GuicedVertxPersistence/issues/4#issuecomment-7458699380) |
| [Registry #2](https://github.com/GuicedEE/ServiceRegistry/issues/2) | [Registry fix](https://github.com/GuicedEE/ServiceRegistry/issues/2#issuecomment-7459015328), [Discovery and Consul](https://github.com/GuicedEE/ServiceRegistry/issues/2#issuecomment-7458699792) |
| [Telemetry #5](https://github.com/GuicedEE/GuicedTelemetry/issues/5) | [Five modules](https://github.com/GuicedEE/GuicedTelemetry/issues/5#issuecomment-7459015590) |
| [Integrations #2](https://github.com/GuicedEE/GuicedKafka/issues/2) | Kafka, RabbitMQ, IBM MQ, Mail, Cerial, native and scan runs: comments [7459925002](https://github.com/GuicedEE/GuicedKafka/issues/2#issuecomment-7459925002), [7460199162](https://github.com/GuicedEE/GuicedKafka/issues/2#issuecomment-7460199162), [7460387194](https://github.com/GuicedEE/GuicedKafka/issues/2#issuecomment-7460387194), [7460582326](https://github.com/GuicedEE/GuicedKafka/issues/2#issuecomment-7460582326), [7460806279](https://github.com/GuicedEE/GuicedKafka/issues/2#issuecomment-7460806279), [7461035006](https://github.com/GuicedEE/GuicedKafka/issues/2#issuecomment-7461035006), [7468256503](https://github.com/GuicedEE/GuicedKafka/issues/2#issuecomment-7468256503) |
| [Services #172](https://github.com/GuicedEE/Services/issues/172) | JSON, XML, Kotlin, JCache, Excel, validator, PDF and reclamation: comments [7459965451](https://github.com/GuicedEE/Services/issues/172#issuecomment-7459965451), [7460228322](https://github.com/GuicedEE/Services/issues/172#issuecomment-7460228322), [7460369906](https://github.com/GuicedEE/Services/issues/172#issuecomment-7460369906), [7460582701](https://github.com/GuicedEE/Services/issues/172#issuecomment-7460582701), [7460854444](https://github.com/GuicedEE/Services/issues/172#issuecomment-7460854444), [7461040917](https://github.com/GuicedEE/Services/issues/172#issuecomment-7461040917), [7468179017](https://github.com/GuicedEE/Services/issues/172#issuecomment-7468179017) |
| [DevelopmentSuite #63](https://github.com/GuicedEE/DevelopmentSuite/issues/63) | [Core matrix](https://github.com/GuicedEE/DevelopmentSuite/issues/63#issuecomment-7458294681), [rerun](https://github.com/GuicedEE/DevelopmentSuite/issues/63#issuecomment-7460586987) |
| [TCK #10](https://github.com/GuicedEE/MicroProfile-TCK/issues/10), [Website #16](https://github.com/GuicedEE/Website/issues/16) | No executed result yet |

The [closeout issue](https://github.com/GuicedEE/DevelopmentSuite/issues/64)
requires this owner-level evidence as well as the packaged acceptance matrix.
Remaining work, in priority order: decide or fix F1 to F11; add reset runs for
`rest`, `rest-client`, `websockets`, `webservices`, `graphql`, `openapi`,
`swagger-ui`, `mcp` and `website-backend`; run Hazelcast as a Vert.x cluster
manager; run the SQL vendors and Mongo or Cassandra; repeat the executed runs on
the pinned submodule revisions and hosted CI.

## Audited revisions

DevelopmentSuite `bfd618de7592fed35e67541a1a5aab3258e140d6`. Submodule pointers
under `GuicedEE/` at that revision:

| Module | Revision |
| --- | --- |
| `bom` | `79cdd4cd24172141da48e17fade3e026e5aac369` |
| `cdi` | `e5f03b97945309959ba477dab564a1c23f0e6ba2` |
| `cerial` | `29cb60b8fd6d300da53383de65145c84acac98be` |
| `client` | `3d8b5e94d881f048be0f4245cd74d68e970c328c` |
| `config` | `98ba424161a36442f128f110381901195d189bc4` |
| `consul` | `16fc379402417a991e355bea8cad2f535f52bfad` |
| `consul-service-resolver` | `f8de5d1ca845cd9140d9c8b34e2cb5130d4891ca` |
| `examples` | `bbf8dbbc4382d8159b2f9090d4716bcf8f9f1a1a` |
| `fault-tolerance` | `eaea69ad3c38df4e3afeff295ffc39b8c4f7a626` |
| `graphql` | `54089da820da55f72ad628489a6aebae72c389bd` |
| `hazelcast` | `01c64f4ae86f268d964804065e2246e9ecf33d9b` |
| `health` | `9c86a9c31a448344083ba583b89ad2b480c63705` |
| `ibmmq` | `5dc8fd583e8c36e97eff88bcefb8f5fcb7cb4127` |
| `inject` | `89eef6d44b480765093da3e36e0b83270fb13cfe` |
| `intellij-plugin` | `4ac682454362011dc516ca6c6387eb3bf8550087` |
| `jwt` | `98e5d71bab78199f4624e28367c7272b979320ef` |
| `kafka` | `d1cefe83d64d0646b1f38a4b35429e5d07e33967` |
| `kotlin` | `93e1db7b4a1456646cbacdc2aa76a88f25b5e257` |
| `mailclient` | `f4a61f55dfea576f1918652f7df7669f75ce8ab3` |
| `mcp` | `1bbb5cf2876c4fd46d187b88d549497db9042bec` |
| `metrics` | `567fbce0b6c2f50ab53eea02271c4b8be24fb41b` |
| `microprofile-tck` | `74dc747c1f8426229deb2a6a3e9395d027aab05c` |
| `openapi` | `96af83c9e828dbff93ca36c60b9aa50b522e0359` |
| `parent` | `bd201106496264edbe388a3f9b1f4f292f56a868` |
| `persistence` | `a6816576367a0673a5047e35328c1ec6331a32dc` |
| `rabbitmq` | `44d8bf1ea65339e37f59e6f6d0eeb26f04f1e60a` |
| `representations` | `8966681b29d0a202152840540471b759d7b13784` |
| `rest` | `0275035d7793faf8f89c8d35bdd1b93a649ca2cd` |
| `rest-client` | `a30c65f8fc391ab33dc6254d80953d4c975d2241` |
| `runtime-autoconfigure` | `43695dc9f7f590c3d23e29db6800ecdbcc5cb9eb` |
| `service-discovery` | `231fe40140f05a89471b0f6c7449e1656587d16a` |
| `service-registry` | `61e6b5449962dc849b53cdc84cb9a2c43867f03d` |
| `services` | `25bea0fc00bca549a30d6667f2be96198633634e` |
| `swagger-ui` | `47df73779de4b876715de239fde5bdcfe037cc54` |
| `telemetry` | `dc0cb2f545d9be292f0095b228133af9df7a8edc` |
| `vertx` | `1b73f3a0f41fcbc37331440d8dd40bed6a357212` |
| `web` | `64e0d5da54ec2303a05177aa05f66cdb9c47ed7f` |
| `webservices` | `4203973ea895761c4ff82235d79a644a75eb7aef` |
| `website` | `51abf28c7e2adc2a56dacb1664245b0b454d2b16` |
| `website-backend` | `dd208bd9f1b6f0795b178484cd9dc05c2ec8bbf8` |
| `websockets` | `3be004efc9eb76704fac8a8685f78610e052bed8` |
| `workflows` | `4317f5aed8e8c1fb3640317e7bc40b5fb6987428` |

In-tree directories (no submodule): `native-image`, `website-backend-jlink`,
`.mvn`, and the ignored `target`.

## Resolution status of source findings F1–F11

Updated after the owner-module verification pass (2026-12-10). Evidence is in each owner issue and in the `*Reset*`/`*Restart*` tests of the owning modules.

| Finding | Status |
|---|---|
| F1 web sub-routers | Confirmed and fixed (`VertxWebRouterRegistry.clear()` at destroy); `WebConfigurationResetTest` |
| F2 rest worker executors | Fixed and executed (`RestResetTest`, 93/93 in rest; mutation-checked). The executor cache is only reachable through the exported `EventLoopHandler` API (requests run on the event loop), so only embedders of that API are affected |
| F3 rest-client registry/token cache | Confirmed and fixed (`RestClientPreDestroy`); `RestClientResetTest` |
| F4 webservices CXF bus | Confirmed and fixed (`WebServicePreDestroy`); `WebServicesResetTest` |
| F5 websockets group maps | Refuted; `WebSocketsResetTest` |
| F6 graphql WebClient | Confirmed (minor) and fixed; not integration-tested |
| F7 mcp Vert.x leak | Confirmed and fixed; `McpLifecycleResetTest` (runtime/hook level only) |
| F8 optional Vert.x client modules | Open |
| F9 fault-tolerance executors | Confirmed and fixed (`OwnedExecutor`); `FaultToleranceLifecycleResetTest` |
| F10 caller-registered modules survive destroy | Documented as supported behaviour in the `GuiceContext` javadoc |
| F11 hazelcast properties | Confirmed and fixed; `HazelcastResetTest` |

Still open: vendor-backed persistence and broker fixtures (no Docker), live OTLP/Graphite/JWKS, Kubernetes resolver, clustered Vert.x with Hazelcast, native-image runs, `client` `.env` caching, hosted CI.
