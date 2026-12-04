# Guiced 2.7.0-SNAPSHOT native qualification

The qualified DevelopmentSuite candidate is `19e8c82b88f4b1e1ec654e213c666a918fc95710`. The verification used Linux x86-64, GraalVM CE JDK 25.0.5.1, Maven 4.0.0-rc-7 and GCC 16.2.1. The report records commands, toolchains, fixture images, artifact digests, assertions and cleanup. [Frozen source](https://github.com/GuicedEE/DevelopmentSuite/commit/19e8c82b88f4b1e1ec654e213c666a918fc95710) · [Verification report](../docs/native-image/verification/cross-product.json)

| Product | Qualified packaging and workloads |
| --- | --- |
| Guiced Examples | 67 native executables and 67 linked JVM launches. The 63 application-linked images contain the application in the module image. Four linked JDK distributions launch with external application modules. The Maven JVM regression build also passed. |
| JWebMP Examples | Seven workloads covered JVM and native launches. The core Vert.x example also passed on jlink. Browser checks covered the public examples and the entitled Enterprise and Pro variants. |
| Entity Assist Reactive 2.0.1-SNAPSHOT | Standalone native executable and JVM smoke tests for the leap-day converter and a Hibernate Reactive criteria query against disposable PostgreSQL. |
| Activity Master 3.0.0-SNAPSHOT | 11 JVM and native scenario pairs. The Linux `native-linux-x86_64` classifier passed executable and library comparison, clean extraction, PostgreSQL query and SMTP checks. |
| Guiced benchmarks and website backend | Ten benchmark variants passed across JVM, jlink and native. The website backend passed its API checks on JVM, native and jlink. |
| Guiced IntelliJ plugin | The Native image starter (SPI) selection generates the SPI bootstrap, reachability metadata and build instructions for single-module and multi-module Maven and Gradle projects. |

Native Guiced applications use SPI discovery. Use [the jlink packaging guide](../docs/native-image/jlink-packaging.md) for the linked JVM distribution modes. Activity Master qualification excludes Realtor, Tasks, ToDoMaster and FileMaster. Translations retained exact-locale lookup and passed a related-locale miss. [Activity Master classifier receipt](../docs/native-image/verification/d1a07ee182bb5d8eff3c0aae86535a68cde2163b/activity-master-package.json)

The product guides include the toolchains, launch commands and fixture requirements. [Guiced capabilities](https://guicedee.com/capabilities#find-native-examples-on-linux) · [JWebMP build and run](https://jwebmp.com/getting-started/build-and-run) · [Activity Master native deployment](https://activity-master.com/home#native-deployment) · [Entity Assist native persistence](https://entityassist.com/getting-started#native-persistence) · [IntelliJ wizard qualification](https://github.com/GuicedEE/GuicedEEIntelliJPlugin/issues/5)
