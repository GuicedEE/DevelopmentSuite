# GuicedEE lifecycle ownership and reset coverage

Baseline: DevelopmentSuite `0a209985920412a3feda565efa81bf91d79aa7ec`, the
`GuicedEE` tree at that revision and the corresponding Maven reactor profiles.
The [packaged fixture](../../tools/lifecycle-reset/README.md) exercises the
injector and local Vert.x. Each owner below should record the exact fixture,
revisions and resource counts for its remaining configurations. A declaration
of a lifecycle hook records a source-level owner. Completion and resource
isolation require an executed test.

| Modules under `GuicedEE/` | Lifecycle ownership and remaining evidence | Owner issue |
| --- | --- | --- |
| `inject`, `client` | Injector startup owns scan results, service caches and readiness. `JobService` owns executor shutdown. Client SPIs and call scopes participate through pre/post hooks. The packaged fixture exercises new injector identity and readiness on explicit retry. Verify active-job teardown, call-scope isolation and application-supplied registrations. | [Inject #7](https://github.com/GuicedEE/GuicedInjection/issues/7) |
| `cdi` | `GuiceCDIModule` configures the bridge. `CdiPreDestroy` owns CDI context teardown. Verify observers, scoped instances and cached metadata across cycles, including a failed start. | [CDI #7](https://github.com/GuicedEE/GuicedCDI/issues/7) |
| `config`, `runtime-autoconfigure` | `ScanConfig` and `MicroProfileConfigContext` prepare configuration. `RuntimeAutoConfigurePreStartup` contributes environment preparation. Trace provider and cache lifetime with conflicting A/B sources and disabled optional features. Preserve caller-owned system properties. | [Config #3](https://github.com/GuicedEE/microprofile-config/issues/3) |
| `vertx`, `kotlin` | Vert.x pre/post startup owns the event loop, deployments, event and codec registries, and auth state. Destroy awaits Vert.x closure. `KotlinShutdown` owns coroutine runtime teardown. The packaged fixture verifies local Vert.x; clustered startup, optional connections, borrowed resources and coroutine jobs need owner evidence. | [Vert.x #7](https://github.com/GuicedEE/Guiced-Vert.x/issues/7) |
| `web`, `rest`, `rest-client`, `websockets`, `webservices`, `graphql`, `openapi`, `swagger-ui` | `ManagedHttpListenersLifecycle` owns listeners. The REST and client pre-startup hooks, WebSocket and SOAP post-startup hooks, and GraphQL Guice module contribute protocol state. `OpenAPIRegistryPostStartup` publishes documentation state. Swagger UI integrates through the server. Exercise listener release/rebind, client handle ownership and stale registries/routes with each protocol enabled and disabled. | [Web #4](https://github.com/GuicedEE/GuicedVertxWeb/issues/4) |
| `mcp`, `website-backend` | MCP has pre/post-startup and pre-destroy providers for server state. Website backend contributes application bindings and routes. Both need host-level fixture evidence. | [Web #4](https://github.com/GuicedEE/GuicedVertxWeb/issues/4), [Website #16](https://github.com/GuicedEE/Website/issues/16) |
| `kafka`, `rabbitmq`, `ibmmq`, `cerial`, `mailclient` | Kafka, IBM MQ and Mail expose pre/post/destroy adapters. RabbitMQ contributes pre/post hooks; verify ownership of its connection close path. Cerial binds ports and provides `CerialPreDestroy`. Use disposable brokers, serial relays and SMTP; verify async disconnect, tracked consumer counts and that borrowed clients or broker-side data survive. | [Integrations #2](https://github.com/GuicedEE/GuicedKafka/issues/2) |
| `persistence` | `PersistenceStartup` and `PersistenceShutdown` own application factories and pools. Verify factory/pool counts and persistent rows after destroy and failed startup using a disposable database. Caller-supplied data sources need an explicit borrowed-resource check. | [Persistence #4](https://github.com/GuicedEE/GuicedVertxPersistence/issues/4) |
| `consul`, `consul-service-resolver`, `hazelcast`, `service-discovery`, `service-registry` | Consul and registry providers register and deregister service state. Resolver plugins run inside discovery. Hazelcast provides startup and destroy hooks for clients and members. Verify watch/timer cancellation, re-registration, stale resolver cache eviction and the distinction between owned and externally supplied clusters. | [Registry #2](https://github.com/GuicedEE/ServiceRegistry/issues/2) |
| `telemetry`, `health`, `metrics`, `jwt`, `fault-tolerance` | These modules install instrumentation, endpoints, registries or interceptors during startup. Health also declares a destroy hook. Verify per-generation registrations and caches, exporter and timer completion, and global or externally supplied instances. Cover disabled and default configurations. | [Telemetry #5](https://github.com/GuicedEE/GuicedTelemetry/issues/5) |
| `services`, `representations` | Services contains reactor wrapper modules and their provider metadata. Representations contains JSON, Excel and XML modules. Wrappers and serializers exercised through runtime integrations inherit those resources' owners. Review wrapper-level providers and shared serialization caches independently before classifying individual artifacts as build-only. | [Services #172](https://github.com/GuicedEE/Services/issues/172) |
| `native-image` | Build-time feature and runtime substitutions affect packaged startup and discovery. No separate server to tear down. Native SPI runs are required; runtime ClassGraph scanning is unsupported. | [DevelopmentSuite #63](https://github.com/GuicedEE/DevelopmentSuite/issues/63) |
| `examples`, `microprofile-tck` | Executable fixture hosts. Example-specific resources belong to their examples. TCK tests have a separate teardown owner and can contribute related evidence. | [DevelopmentSuite #63](https://github.com/GuicedEE/DevelopmentSuite/issues/63), [TCK #10](https://github.com/GuicedEE/MicroProfile-TCK/issues/10) |
| `bom`, `parent`, `workflows`, `.mvn`, `website-backend-jlink` | Build, dependency, CI or packaging inputs. No running injector or independent teardown obligation. | [DevelopmentSuite #62](https://github.com/GuicedEE/DevelopmentSuite/issues/62) |
| `website`, `intellij-plugin` | Site content and IDE tooling have their own host lifecycle. Browser-only targets do not exercise framework server reset. Application runtime inside the backend is tracked in the web row. | [Website #16](https://github.com/GuicedEE/Website/issues/16) |

The [closeout issue](https://github.com/GuicedEE/DevelopmentSuite/issues/64)
requires the owner-level evidence as well as the packaged acceptance matrix.
In particular, passing the event-bus fixture leaves vendor connections,
cluster membership, HTTP endpoints and durable storage unverified.

## Owner fixture results

| Module | Verified locally | Remaining scope |
| --- | --- | --- |
| CDI | The packaged SPI fixture uses different injected implementations in A and B, retries after injector failure, and verifies disposal, observer delivery and rejection of the old application proxy. [CDI evidence](https://github.com/GuicedEE/GuicedCDI/issues/7#issuecomment-7458469246) | CDI TCK correlation and a failure after a request context is active |
| Config and RuntimeAutoconfigure | Packaged JPMS Config scan and SPI exercise changed profile and property sources, a removed property, rollback and a caller-owned configuration. A simulated Azure run resets detection, starts disabled and then detects the B settings. [Configuration evidence](https://github.com/GuicedEE/microprofile-config/issues/3#issuecomment-7458469517) | Listener lifecycle, custom resolver scenarios and classloader reclamation |
| Vert.x | JPMS scan, JPMS SPI and Linux native SPI exercise event-bus replacement, timer cancellation, verticle stop, worker call-scope propagation and an independent caller-owned runtime. [Vert.x evidence](https://github.com/GuicedEE/Guiced-Vert.x/issues/7#issuecomment-7458469791) | Clustered reset and wider subscription coverage |
