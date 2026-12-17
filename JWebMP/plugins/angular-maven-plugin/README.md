# JWebMP Angular Maven Plugin

A Maven plugin that drives the JWebMP Angular TypeScript compiler and build pipeline directly from your Maven build.  
It discovers `@NgApp` implementations on the project classpath, generates TypeScript sources, and can optionally install npm dependencies, provision the Node/Angular CLI toolchain, and execute the full Angular production build — all without leaving Maven.

## Coordinates

```xml
<groupId>com.jwebmp.plugins</groupId>
<artifactId>angular-maven-plugin</artifactId>
<version>2.0.3-SNAPSHOT</version>
<packaging>maven-plugin</packaging>
```

## Goals

| Goal | Default Phase | Description |
|---|---|---|
| `jwebmp-angular:build` | `install` | Compiles TypeScript sources for every discovered `@NgApp`, optionally installs dependencies, runs the Angular build and builds a Docker image. |
| `jwebmp-angular:watch` | — (never bound) | Development loop: regenerates the TypeScript when Java sources or compiled classes change and runs `npm run watch`. Blocks until interrupted. See [Watch goal](#watch-goal). |
| `jwebmp-angular:help` | — | Displays help information about the plugin and its parameters. |

The `build` goal is bound to the `install` phase by default: it needs the compiled classes of the project and, with `classpathScope=packaged`, the packaged artifact, and it is also the phase in which the Angular production build and the Docker image make sense. To run it earlier (for example every time classes are compiled) give the execution a phase of its own:

```xml
<execution>
  <phase>process-classes</phase>
  <goals><goal>build</goal></goals>
</execution>
```

## Requirements

* **Java 25+** (source and release level configured in the plugin POM)
* **Maven 3.9.6+** (aligned with the `maven-plugin-api` version used)
* The project must have the `com.jwebmp.plugins:angular` library on its classpath so that `@NgApp` implementations and the `TypeScriptCompiler` are available.
* **The project must be a named JPMS module** (a `module-info.java` that `requires com.jwebmp.core.angular`). GuicedEE 2.7 only scans named modules and the compiler cannot discover the `@NgApp` and its components otherwise. See [JPMS Module-Layer Support](#jpms-module-layer-support).

## Quick Start

Add the plugin to your project's `<build>` section:

```xml
<plugin>
  <groupId>com.jwebmp.plugins</groupId>
  <artifactId>angular-maven-plugin</artifactId>
  <version>2.0.3-SNAPSHOT</version>
  <executions>
    <execution>
      <goals>
        <goal>build</goal>
      </goals>
    </execution>
  </executions>
</plugin>
```

This is the minimal configuration. With defaults the plugin will:

1. Run during the `install` phase (the default phase of the goal; bind it to another phase in the execution if you need it earlier).
2. Assemble the project classpath from the **runtime** classpath scope.
3. Resolve the project module and the framework jars into a JPMS `ModuleLayer` and run the compiler inside it.
4. Discover all `@NgApp` implementations by scanning that layer.
5. Invoke `TypeScriptCompiler.compileApp()` for each app (generates TypeScript sources, config files, `package.json`, `angular.json`, etc.).

Dependency installation, toolchain provisioning, and the Angular production build are **disabled by default** and must be enabled explicitly.

## Full Configuration Reference

```xml
<plugin>
  <groupId>com.jwebmp.plugins</groupId>
  <artifactId>angular-maven-plugin</artifactId>
  <version>2.0.3-SNAPSHOT</version>
  <executions>
    <execution>
      <goals>
        <goal>build</goal>
      </goals>
    </execution>
  </executions>
  <configuration>
    <!-- Skip the plugin entirely (default: false) -->
    <skip>false</skip>

    <!-- Base output directory for generated TypeScript sources.
         Defaults to ${project.build.directory} when not set.
         Sets the system property jwebmp.outputDirectory at runtime. -->
    <outputDirectory>${project.build.directory}</outputDirectory>

    <!-- Which classpath elements to use when building the project classloader.
         Values: runtime (default) | compile | test | packaged | package | artifact -->
    <classpathScope>runtime</classpathScope>

    <!-- Run npm install after TypeScript compilation (default: false) -->
    <installDependencies>false</installDependencies>

    <!-- Pass --force to npm install (default: false, only applies when installDependencies is true) -->
    <installForce>false</installForce>

    <!-- Ensure Node/npm and @angular/cli are available before building (default: false) -->
    <ensureToolchain>false</ensureToolchain>

    <!-- Download Node/npm automatically when missing (default: false, only applies when ensureToolchain is true) -->
    <downloadNpm>false</downloadNpm>

    <!-- Node.js version to download when downloadNpm is enabled (default: 20.18.1) -->
    <nodeVersion>20.18.1</nodeVersion>

    <!-- Override the @angular/cli major version.
         When omitted, the version from package.json or a built-in default is used. -->
    <!-- <angularCliVersion>20</angularCliVersion> -->

    <!-- Run the full Angular production build via ng build (default: false) -->
    <buildAngular>false</buildAngular>

    <!-- Build a Docker image containing the Angular production build served by nginx (default: false).
         Requires buildAngular=true or a pre-existing dist/jwebmp/browser/ directory. -->
    <buildDockerImage>false</buildDockerImage>

    <!-- Docker image name (repository[:tag]).
         Defaults to ${project.artifactId}:${project.version} when not set. -->
    <!-- <dockerImageName>my-app:1.0.0</dockerImageName> -->

    <!-- Base Docker image for the generated Dockerfile (default: nginx:alpine) -->
    <dockerBaseImage>nginx:alpine</dockerBaseImage>

    <!-- Path to a custom Dockerfile. When set the plugin uses this file instead of
         generating one. Resolved relative to the project base directory. -->
    <!-- <dockerfilePath>src/main/docker/Dockerfile</dockerfilePath> -->

    <!-- Additional arguments passed to 'docker build'.
         For example: - -no-cache, - -build-arg FOO=bar -->
    <!--
    <dockerBuildArgs>
      <arg>--no-cache</arg>
    </dockerBuildArgs>
    -->

    <!-- ── Nginx Configuration ── -->

    <!-- Enable HTTPS in the generated nginx.conf (default: false).
         When true, an SSL server block on port 443 is generated and
         HTTP (port 80) redirects to HTTPS by default. -->
    <nginxHttps>false</nginxHttps>

    <!-- SSL certificate path inside the container (default: /etc/nginx/ssl/server.crt).
         Only used when nginxHttps is true. -->
    <!-- <nginxSslCertificate>/etc/nginx/ssl/server.crt</nginxSslCertificate> -->

    <!-- SSL private key path inside the container (default: /etc/nginx/ssl/server.key).
         Only used when nginxHttps is true. -->
    <!-- <nginxSslCertificateKey>/etc/nginx/ssl/server.key</nginxSslCertificateKey> -->

    <!-- Redirect HTTP to HTTPS when nginxHttps is true (default: true).
         Set to false to serve the app over both HTTP and HTTPS. -->
    <!-- <nginxHttpRedirect>true</nginxHttpRedirect> -->

    <!-- The server_name directive in the generated nginx.conf (default: localhost).
         Set to your domain or _ for a catch-all. -->
    <!-- <nginxServerName>example.com</nginxServerName> -->

    <!-- Enable Let's Encrypt support (default: false).
         Implies HTTPS, installs certbot in the generated image, and uses
         /etc/letsencrypt/live/<domain>/fullchain.pem + privkey.pem. -->
    <!-- <nginxLetsEncrypt>true</nginxLetsEncrypt> -->

    <!-- Optional explicit Let's Encrypt domains. When omitted, nginxServerName is used. -->
    <!--
    <nginxLetsEncryptDomains>
      <domain>example.com</domain>
      <domain>www.example.com</domain>
    </nginxLetsEncryptDomains>
    -->

    <!-- Optional Let's Encrypt registration email. -->
    <!-- <nginxLetsEncryptEmail>admin@example.com</nginxLetsEncryptEmail> -->

    <!-- Use Let's Encrypt staging for test deployments (default: false). -->
    <!-- <nginxLetsEncryptStaging>false</nginxLetsEncryptStaging> -->

    <!-- Additional raw nginx directives injected into the server block.
         Each entry is written as-is with full nginx syntax. -->
    <!--
    <nginxCustomEntries>
      <entry>client_max_body_size 50m;</entry>
      <entry>proxy_read_timeout 300s;</entry>
    </nginxCustomEntries>
    -->

    <!-- Path to an existing nginx.conf file to use verbatim instead of generating one.
         Resolved relative to the project base directory. -->
    <!-- <nginxConfigFile>src/main/docker/nginx.conf</nginxConfigFile> -->

    <!-- Restrict compilation to specific @NgApp implementation classes.
         When omitted, all @NgApp implementations are discovered automatically. -->
    <!--
    <appClasses>
      <appClass>com.example.MyNgApp</appClass>
    </appClasses>
    -->
  </configuration>
</plugin>
```

The XML element names are the Java field names (`installDependencies`, `buildAngular`, `buildDockerImage`, ...); the command-line properties of the next table use the `jwebmp.angular.*` names.

## Configuration Parameters

| Parameter | Property | Type | Default | Description |
|---|---|---|---|---|
| `skip` | `jwebmp.angular.skip` | `boolean` | `false` | Skip plugin execution entirely. |
| `outputDirectory` | `jwebmp.angular.outputDirectory` | `String` | `${project.build.directory}` | Base directory for generated output. Relative paths are resolved against the project base directory. |
| `classpathScope` | `jwebmp.angular.classpathScope` | `String` | `runtime` | Classpath scope for classloader construction. Accepted values: `runtime`, `compile`, `test`, `packaged` / `package` / `artifact`. |
| `installDependencies` | `jwebmp.angular.install` | `boolean` | `false` | Run `npm install` after TypeScript compilation. |
| `installForce` | `jwebmp.angular.install.force` | `boolean` | `false` | Pass `--force` to `npm install`. Only effective when `installDependencies` is `true`. |
| `ensureToolchain` | `jwebmp.angular.ensureToolchain` | `boolean` | `false` | Verify and optionally install Node/npm and `@angular/cli`. |
| `downloadNpm` | `jwebmp.angular.downloadNpm` | `boolean` | `false` | Download Node/npm when not found locally. Only effective when `ensureToolchain` is `true`. |
| `nodeVersion` | `jwebmp.angular.nodeVersion` | `String` | `20.18.1` | Node.js version to download (used only when `downloadNpm` is `true`). |
| `angularCliVersion` | `jwebmp.angular.angularCliVersion` | `String` | *(none)* | Override the `@angular/cli` version. When unset, the existing `package.json` value or built-in default is used. |
| `buildAngular` | `jwebmp.angular.build` | `boolean` | `false` | Run the Angular production build (`ng build`) after compilation. |
| `buildDockerImage` | `jwebmp.angular.docker` | `boolean` | `false` | Build a Docker image containing the Angular production build served by nginx. Requires the Angular build output to exist. |
| `dockerImageName` | `jwebmp.angular.docker.imageName` | `String` | `${artifactId}:${version}` | Docker image name (repository[:tag]). Derived from Maven project coordinates when not set. |
| `dockerBaseImage` | `jwebmp.angular.docker.baseImage` | `String` | `nginx:alpine` | Base image for the generated Dockerfile. |
| `dockerfilePath` | `jwebmp.angular.docker.dockerfile` | `String` | *(none)* | Path to a custom Dockerfile. When set, the plugin uses this file instead of generating one. Relative paths are resolved against the project base directory. |
| `dockerBuildArgs` | `jwebmp.angular.docker.args` | `List<String>` | *(none)* | Additional arguments passed to `docker build` (e.g. `--no-cache`, `--build-arg KEY=VAL`). |
| `nginxHttps` | `jwebmp.angular.nginx.https` | `boolean` | `false` | Enable HTTPS in the generated nginx configuration. Adds an SSL server block on port 443. |
| `nginxHttpPort` | `jwebmp.angular.nginx.httpPort` | `int` | `80` | HTTP port exposed by the generated Docker image and used by the generated nginx HTTP server block. |
| `nginxSslCertificate` | `jwebmp.angular.nginx.sslCertificate` | `String` | `/etc/nginx/ssl/server.crt` | Path to the SSL certificate *inside the container*. Only used when `nginxHttps` is `true`. |
| `nginxSslCertificateKey` | `jwebmp.angular.nginx.sslCertificateKey` | `String` | `/etc/nginx/ssl/server.key` | Path to the SSL private key *inside the container*. Only used when `nginxHttps` is `true`. |
| `nginxHttpRedirect` | `jwebmp.angular.nginx.httpRedirect` | `boolean` | `true` | When `nginxHttps` is enabled, redirect HTTP to HTTPS with a 301. Let's Encrypt always redirects application traffic to HTTPS while keeping ACME challenge paths available. |
| `nginxServerName` | `jwebmp.angular.nginx.serverName` | `String` | `localhost` | The `server_name` directive in the generated nginx configuration. Use a domain name or `_` for a catch-all. |
| `nginxLetsEncrypt` | `jwebmp.angular.nginx.letsencrypt` | `boolean` | `false` | Enable Let's Encrypt support. Implies HTTPS and uses certbot in the generated image. |
| `nginxLetsEncryptDomains` | `jwebmp.angular.nginx.letsencrypt.domains` | `List<String>` | `nginxServerName` | Domain names requested from Let's Encrypt. |
| `nginxLetsEncryptEmail` | `jwebmp.angular.nginx.letsencrypt.email` | `String` | *(none)* | Email address for Let's Encrypt registration and expiry notices. |
| `nginxLetsEncryptStaging` | `jwebmp.angular.nginx.letsencrypt.staging` | `boolean` | `false` | Use the Let's Encrypt staging endpoint for testing. |
| `nginxCustomEntries` | `jwebmp.angular.nginx.customEntries` | `List<String>` | *(none)* | Additional raw nginx directives injected into the primary server block. Each entry is written as-is. |
| `nginxConfigFile` | `jwebmp.angular.nginx.configFile` | `String` | *(none)* | Path to an existing nginx configuration file used verbatim instead of generating one. Relative paths are resolved against the project base directory. |
| `appClasses` | `jwebmp.angular.apps` | `List<String>` | *(auto-discover)* | Fully qualified class names of `@NgApp` implementations to compile. When empty, all `@NgApp` classes are discovered via classpath scanning. |

## System / Command-Line Properties

Every configuration parameter can be set via `-D` on the command line:

```shell
mvn install \
  -Djwebmp.angular.skip=false \
  -Djwebmp.angular.install=true \
  -Djwebmp.angular.install.force=true \
  -Djwebmp.angular.ensureToolchain=true \
  -Djwebmp.angular.downloadNpm=true \
  -Djwebmp.angular.nodeVersion=20.18.1 \
  -Djwebmp.angular.angularCliVersion=20 \
  -Djwebmp.angular.build=true \
  -Djwebmp.angular.docker=true \
  -Djwebmp.angular.docker.imageName=my-app:1.0.0 \
  -Djwebmp.angular.docker.baseImage=nginx:alpine \
  -Djwebmp.angular.docker.dockerfile=src/main/docker/Dockerfile \
  -Djwebmp.angular.nginx.https=true \
  -Djwebmp.angular.nginx.sslCertificate=/etc/nginx/ssl/server.crt \
  -Djwebmp.angular.nginx.sslCertificateKey=/etc/nginx/ssl/server.key \
  -Djwebmp.angular.nginx.httpRedirect=true \
  -Djwebmp.angular.nginx.serverName=example.com \
  -Djwebmp.angular.nginx.letsencrypt=true \
  -Djwebmp.angular.nginx.letsencrypt.email=admin@example.com \
  -Djwebmp.angular.nginx.letsencrypt.staging=false \
  -Djwebmp.angular.nginx.configFile=src/main/docker/nginx.conf \
  -Djwebmp.angular.apps=com.example.App1,com.example.App2 \
  -Djwebmp.angular.outputDirectory=/path/to/output \
  -Djwebmp.angular.classpathScope=compile
```

## Execution Lifecycle

For each discovered (or configured) `@NgApp` implementation the plugin executes these steps **in order**:

```
1. compileApp()          — always runs (generates TypeScript, config files, angular.json, package.json, etc.)
2. ensureToolchain()     — only when ensureToolchain=true
3. installDependencies() — only when installDependencies=true
4. buildAngularApp()     — only when buildAngular=true
5. buildDockerImage()    — only when buildDockerImage=true
```

A typical CI pipeline might enable all five steps:

```xml
<configuration>
  <ensureToolchain>true</ensureToolchain>
  <downloadNpm>true</downloadNpm>
  <installDependencies>true</installDependencies>
  <buildAngular>true</buildAngular>
  <buildDockerImage>true</buildDockerImage>
</configuration>
```

While local development usually only needs the default (step 1) to regenerate TypeScript sources.

## Output Directory Resolution

The plugin resolves the output directory using the following precedence chain (first match wins):

| Priority | Source | Description |
|---|---|---|
| 1 | `<outputDirectory>` | Plugin configuration value (resolved against project basedir if relative). |
| 2 | `-Djwebmp.outputDirectory` | JVM system property. |
| 3 | `jwebmp.outputDirectory` env var | Environment variable. |
| 4 | `-Djwebmp` | JVM system property (base directory). |
| 5 | `jwebmp` env var | Environment variable (base directory). |
| 6 | `${project.build.directory}` | Maven build directory (typically `target/`). |

Once resolved, the value is published as the `jwebmp.outputDirectory` system property so downstream code (including `AppUtils`) can locate it.

The final on-disk layout for each app is:

```
<outputDirectory>/webroot/<appName>/
├── angular.json
├── package.json
├── tsconfig.json
├── tsconfig.app.json
├── .npmrc
├── .gitignore
├── src/
│   ├── main.ts
│   └── app/
│       └── ... (generated components, modules, services)
├── public/
│   └── ... (static assets)
└── dist/
    └── jwebmp/
        └── browser/
            └── ... (production build output)
```

## Classpath Scope Details

The plugin requires **test-scoped** dependency resolution (`requiresDependencyResolution = TEST`) so it can assemble the full classpath regardless of which scope you select:

| Scope | Classpath Elements Used | Notes |
|---|---|---|
| `runtime` *(default)* | Project output directory + runtime classpath | Standard for most use cases. |
| `compile` | Project output directory + compile classpath | Useful when runtime deps are not yet available. |
| `test` | Project output + test output + test classpath | Superset — includes all scopes. |
| `packaged` | Packaged artifact JAR/WAR + runtime classpath | Requires the `package` phase to have completed first. Also accepted as `package` or `artifact`. |

## JPMS Module-Layer Support

GuicedEE 2.7 discovers `@NgApp` classes, components and services by scanning **named JPMS modules** (`ScanScope`); a flat classpath class loader has none, and the scan then fails with `No scan sources matched module names [...]`. Maven loads the plugin's own dependencies through a plain class realm, so the goals build the modules themselves:

1. The project's output directory (or packaged jar, with `classpathScope=packaged`) must be a named module (`module-info.class`). Its dependencies come from the selected classpath scope; the jars the plugin brings along (the framework) fill in what the project does not depend on. For a module name that is found more than once, the project wins over its dependencies and those win over the plugin.
2. A `Configuration` is resolved against the boot layer (`requires` and service bindings, exactly like the module path of a normal launch) and a single-loader `ModuleLayer` is defined on top of it.
3. The project module is registered with `IGuiceContext.registerModule(Module)`, which is how GuicedEE selects the modules it scans.
4. The `TypeScriptCompiler` and the apps run **inside that layer**. They are different classes from the ones in the plugin's own class realm, so the plugin reaches them reflectively and never through a compile-time reference.

Two JVM wide system properties are adjusted while the layer is in use and put back afterwards: Maven's own `guice_custom_class_loading=CHILD` is cleared (otherwise the framework's Guice cannot define its classes in modules that merely *open* a package to it), and `log4j2.shutdownHookEnabled` is set to `false` unless you set it yourself (otherwise Log4j closes its appenders before GuicedEE has finished logging when Maven exits).

When the project is **not** a named module there is nothing GuicedEE could scan. The plugin warns (`Project output ... has no module-info.class`), falls back to a flat `URLClassLoader` on top of the plugin class loader and fails with an explanation (`GuicedEE only scans named JPMS modules ...`) as soon as the compiler asks for the scan. Add a `module-info.java` to fix it:

```java
open module com.example.app {
    requires com.jwebmp.core.angular;
    exports com.example.app;
}
```

There is no switch to turn the layer off. (An earlier version of this README documented a `jpmsEnabled` / `jwebmp.angular.jpms.enabled` parameter; it was removed from the goal together with the classpath-only loader that it fell back to, and it never applied to GuicedEE 2.7.)

The GuicedEE context that the compiler starts also starts the web server of the application (default port 8080) for the time of the build unless the app disables it (`HTTP_ENABLED=false` through `@EnvironmentProperty` or the environment), and the framework writes `logs/system.log` relative to the directory Maven runs in.

## Watch goal

`mvn jwebmp-angular:watch` runs the development loop and blocks until it is interrupted (Ctrl+C):

1. Regenerates the TypeScript once (the same module-layer run as `build`).
2. Starts `npm run watch` in the generated app directory of every app.
3. Watches the source roots and resource directories; a change triggers `mvn compile` (see below), then the TypeScript is regenerated in a fresh module layer.
4. Watches the output directory for new `.class` files, which regenerates the TypeScript as well.

| Parameter | Property | Default | Description |
|---|---|---|---|
| `skip` | `jwebmp.angular.skip` | `false` | Skip the goal. |
| `outputDirectory`, `classpathScope`, `appClasses` | `jwebmp.angular.outputDirectory`, `.classpathScope`, `.apps` | as `build` | Same meaning as for the `build` goal (`packaged` is not supported by the watch goal: it uses the runtime scope). |
| `pollIntervalMs` | `jwebmp.angular.watch.pollInterval` | `2000` | Poll interval of the file watchers (ms). |
| `npmWatchScript` | `jwebmp.angular.watch.npmScript` | `watch` | The npm script to run in the app directory. |
| `debounceMs` | `jwebmp.angular.watch.debounce` | `500` | Time to let an IDE finish writing several files (ms). |
| `cooldownMs` | `jwebmp.angular.watch.cooldown` | `5000` | Class changes are ignored for this long after a generation (prevents generate / rebuild loops). |
| `compileCooldownMs` | `jwebmp.angular.watch.compileCooldown` | `3000` | Source changes are ignored for this long after a compile. |
| `watchSources` | `jwebmp.angular.watch.sources` | `true` | Watch the source roots and trigger a compile. |
| `additionalSourceDirectories` | `jwebmp.angular.watch.sourceDirectories` | *(none)* | More directories to watch (relative to the project base directory). |
| `sourceExtensions` | `jwebmp.angular.watch.sourceExtensions` | `java` | Extensions in source roots that trigger a compile; any file in a resource directory does. |
| `compileGoals` | `jwebmp.angular.watch.compileGoals` | `compile` | Goals of the Maven run that recompiles. |
| `compileArgs` | `jwebmp.angular.watch.compileArgs` | *(none)* | Extra arguments for that Maven run. |

The recompile uses the **Maven wrapper of the project** when there is one (`mvnw`, or `mvnw.cmd` on Windows, in the project directory or the closest parent directory; on a POSIX system the script has to be executable). Without a wrapper it uses a `mvn` launcher (`mvn.cmd` on Windows) found the same way in an enclosing directory, and finally `mvn` from the `PATH`. The child run is pointed at the module's `pom.xml` (`-f`), gets `-Djwebmp.angular.skip=true` (no recursion) and is stopped after five minutes.

## Docker Image Generation

When `buildDockerImage` is `true`, the plugin produces an OCI container image for each compiled app after the Angular build completes. The image serves the production build output via nginx.

### How it works

1. **Dockerfile resolution** — If `dockerfilePath` points to an existing file, that file is used. Otherwise the plugin auto-generates a `Dockerfile` and `nginx.conf` inside the app output directory. A file you wrote yourself is never overwritten: only files whose first line carries the `Generated by jwebmp-angular:build` marker are regenerated.
2. **Build output validation** — The plugin looks for the Angular browser output (the `outputPath` of `angular.json`, then `dist/jwebmp/browser/` and a few conventional locations) under the app directory. If there is no `index.html` to be found, the build fails with a clear error.
3. **Image build** — `docker build` is executed with the app directory as the build context. The image is tagged with the resolved `dockerImageName`.

### Generated Dockerfile

When no custom Dockerfile is provided, the plugin generates:

```dockerfile
FROM nginx:alpine

# Remove default nginx website
RUN rm -rf /usr/share/nginx/html/*

# Copy custom nginx configuration
COPY nginx.conf /etc/nginx/conf.d/default.conf

# Copy Angular production build output
COPY dist/jwebmp/browser/ /usr/share/nginx/html/

EXPOSE 80

CMD ["nginx", "-g", "daemon off;"]
```

When `nginxHttps` is enabled, the `EXPOSE` line becomes `EXPOSE <nginxHttpPort> 443`.
When `nginxLetsEncrypt` is enabled, the generated image remains Alpine-based but also installs `certbot` and `openssl`, copies a generated `docker-entrypoint.sh`, exposes `<nginxHttpPort>` and 443, and starts through that entrypoint so certificates can be requested before nginx starts.

The base image can be changed with `<dockerBaseImage>`.

### Generated nginx.conf

The generated nginx configuration supports Angular client-side routing (all unknown routes fall back to `index.html`) and includes aggressive caching for hashed static assets plus basic security headers.

#### HTTP-only (default)

```nginx
server {
    listen 80;
    server_name localhost;
    root /usr/share/nginx/html;
    index index.html;

    location / {
        try_files $uri $uri/ /index.html;
        add_header Cache-Control "no-store, no-cache, must-revalidate, max-age=0" always;
        add_header Pragma "no-cache" always;
        add_header Expires "0" always;
    }

    location = /index.html {
        add_header Cache-Control "no-store, no-cache, must-revalidate, max-age=0" always;
        add_header Pragma "no-cache" always;
        add_header Expires "0" always;
    }

    location ~* \.(js|mjs|css|map|json|txt|xml|png|jpg|jpeg|gif|webp|avif|ico|svg|woff|woff2|ttf|eot|otf)$ {
        expires 1y;
        add_header Cache-Control "public, max-age=31536000, immutable" always;
    }

    add_header X-Frame-Options "SAMEORIGIN" always;
    add_header X-Content-Type-Options "nosniff" always;
    add_header Referrer-Policy "strict-origin-when-cross-origin" always;
}
```

#### HTTPS enabled (`nginxHttps=true`)

When HTTPS is enabled, the primary server block listens on 443 with TLS and a secondary block on `nginxHttpPort` performs a 301 redirect (unless `nginxHttpRedirect` is set to `false`). When Let's Encrypt is enabled, HTTP application traffic always redirects to HTTPS while ACME challenge paths remain available:

```nginx
server {
    listen 443 ssl;
    server_name localhost;

    ssl_certificate     /etc/nginx/ssl/server.crt;
    ssl_certificate_key /etc/nginx/ssl/server.key;
    ssl_protocols       TLSv1.2 TLSv1.3;
    ssl_ciphers         HIGH:!aNULL:!MD5;

    root /usr/share/nginx/html;
    index index.html;
    # ... (same location blocks, caching, and security headers)
}

server {
    listen 80;
    server_name localhost;

    location / {
        return 301 https://$host$request_uri;
    }
}
```

Mount your certificates into the container at runtime:

```shell
docker run -p 443:443 -p 80:80 \
  -v /path/to/certs/server.crt:/etc/nginx/ssl/server.crt:ro \
  -v /path/to/certs/server.key:/etc/nginx/ssl/server.key:ro \
  my-app:1.0.0
```

Or use custom paths via plugin configuration:

```xml
<configuration>
  <buildDockerImage>true</buildDockerImage>
  <nginxHttps>true</nginxHttps>
  <nginxSslCertificate>/certs/tls.crt</nginxSslCertificate>
  <nginxSslCertificateKey>/certs/tls.key</nginxSslCertificateKey>
  <nginxServerName>app.example.com</nginxServerName>
</configuration>
```

#### Let's Encrypt enabled (`nginxLetsEncrypt=true`)

When Let's Encrypt is enabled, HTTPS is implied and the generated nginx configuration points to the standard certbot paths:

```nginx
ssl_certificate     /etc/letsencrypt/live/example.com/fullchain.pem;
ssl_certificate_key /etc/letsencrypt/live/example.com/privkey.pem;
```

The generated HTTP server keeps `/.well-known/acme-challenge/` available for renewals and redirects other traffic to HTTPS when `nginxHttpRedirect` is `true`.

```xml
<configuration>
  <buildAngular>true</buildAngular>
  <buildDockerImage>true</buildDockerImage>
  <dockerBaseImage>nginx:alpine</dockerBaseImage>
  <nginxServerName>example.com www.example.com</nginxServerName>
  <nginxLetsEncrypt>true</nginxLetsEncrypt>
  <nginxLetsEncryptEmail>admin@example.com</nginxLetsEncryptEmail>
</configuration>
```

Run the container with ports 80 and 443 reachable from the public internet. Persist `/etc/letsencrypt` so certificates survive image upgrades and container restarts:

```shell
docker run -p 80:80 -p 443:443 \
  -v letsencrypt:/etc/letsencrypt \
  my-app:1.0.0
```

Use `<nginxLetsEncryptStaging>true</nginxLetsEncryptStaging>` for test deployments before requesting production certificates.

### Custom nginx entries

Inject arbitrary nginx directives into the primary server block:

```xml
<nginxCustomEntries>
  <entry>client_max_body_size 50m;</entry>
  <entry>proxy_read_timeout 300s;</entry>
  <entry>add_header Strict-Transport-Security "max-age=31536000; includeSubDomains" always;</entry>
</nginxCustomEntries>
```

These entries are appended after the standard location blocks and security headers.

### Custom nginx.conf file

Supply your own nginx configuration file when the generated one is not sufficient:

```xml
<configuration>
  <buildDockerImage>true</buildDockerImage>
  <nginxConfigFile>src/main/docker/nginx.conf</nginxConfigFile>
</configuration>
```

When `nginxConfigFile` is set and the file exists, the plugin copies it verbatim — all `nginxHttps`, `nginxServerName`, and `nginxCustomEntries` settings are ignored.

### Custom Dockerfile

Point to your own Dockerfile when you need a different server, multi-stage build, or additional layers:

```xml
<configuration>
  <buildAngular>true</buildAngular>
  <buildDockerImage>true</buildDockerImage>
  <dockerfilePath>src/main/docker/Dockerfile</dockerfilePath>
  <dockerImageName>registry.example.com/my-app:${project.version}</dockerImageName>
</configuration>
```

### Docker build arguments

Pass additional flags to `docker build`:

```xml
<dockerBuildArgs>
  <arg>--no-cache</arg>
  <arg>--build-arg</arg>
  <arg>API_URL=https://api.example.com</arg>
</dockerBuildArgs>
```

## App Discovery

The plugin resolves which `@NgApp` implementations to compile using this strategy:

1. **Explicit configuration** — If `<appClasses>` is provided in the plugin configuration, only those classes are compiled.
2. **System property** — If `-Djwebmp.angular.apps=com.example.App1,com.example.App2` is set, those classes are used (comma-separated).
3. **Auto-discovery** — If neither is specified, the plugin scans the classpath for all classes annotated with `@NgApp` and compiles each one.

Each resolved class must implement `INgApp<?>`. Classes that do not are logged as warnings and skipped.

## Dependencies

The plugin itself depends on:

| Dependency | Scope | Purpose |
|---|---|---|
| `com.jwebmp.plugins:angular` | compile | TypeScript compiler, code generators, and Angular setup logic. |
| `org.apache.maven:maven-plugin-api` | provided | Maven plugin API. |
| `org.apache.maven:maven-core` | provided | Maven project model and lifecycle. |
| `org.apache.maven.plugin-tools:maven-plugin-annotations` | provided | `@Mojo`, `@Parameter` annotations. |
| `com.guicedee:inject` | compile | Guice dependency injection context (`IGuiceContext`). |
| `com.guicedee:vertx` | compile | Vert.x integration (used by the compiler). |
| `com.guicedee:web` | compile | Web infrastructure support. |

All transitive versions are managed by the `com.guicedee:bom` (imported in `<dependencyManagement>`).

## Examples

### Minimal — TypeScript generation only

```xml
<plugin>
  <groupId>com.jwebmp.plugins</groupId>
  <artifactId>angular-maven-plugin</artifactId>
  <version>2.0.3-SNAPSHOT</version>
  <executions>
    <execution>
      <goals><goal>build</goal></goals>
    </execution>
  </executions>
</plugin>
```

### Full CI build — toolchain + install + build

```xml
<plugin>
  <groupId>com.jwebmp.plugins</groupId>
  <artifactId>angular-maven-plugin</artifactId>
  <version>2.0.3-SNAPSHOT</version>
  <executions>
    <execution>
      <goals><goal>build</goal></goals>
    </execution>
  </executions>
  <configuration>
    <ensureToolchain>true</ensureToolchain>
    <downloadNpm>true</downloadNpm>
    <nodeVersion>20.18.1</nodeVersion>
    <installDependencies>true</installDependencies>
    <buildAngular>true</buildAngular>
    <classpathScope>compile</classpathScope>
  </configuration>
</plugin>
```

### Full CI build + Docker image

```xml
<plugin>
  <groupId>com.jwebmp.plugins</groupId>
  <artifactId>angular-maven-plugin</artifactId>
  <version>2.0.3-SNAPSHOT</version>
  <executions>
    <execution>
      <goals><goal>build</goal></goals>
    </execution>
  </executions>
  <configuration>
    <ensureToolchain>true</ensureToolchain>
    <downloadNpm>true</downloadNpm>
    <installDependencies>true</installDependencies>
    <buildAngular>true</buildAngular>
    <buildDockerImage>true</buildDockerImage>
    <dockerImageName>registry.example.com/my-app:${project.version}</dockerImageName>
  </configuration>
</plugin>
```

### Docker image with HTTPS and custom nginx

```xml
<plugin>
  <groupId>com.jwebmp.plugins</groupId>
  <artifactId>angular-maven-plugin</artifactId>
  <version>2.0.3-SNAPSHOT</version>
  <executions>
    <execution>
      <goals><goal>build</goal></goals>
    </execution>
  </executions>
  <configuration>
    <buildAngular>true</buildAngular>
    <buildDockerImage>true</buildDockerImage>
    <nginxHttps>true</nginxHttps>
    <nginxServerName>app.example.com</nginxServerName>
    <nginxCustomEntries>
      <entry>client_max_body_size 100m;</entry>
      <entry>add_header Strict-Transport-Security "max-age=31536000; includeSubDomains" always;</entry>
    </nginxCustomEntries>
  </configuration>
</plugin>
```

### Specific apps with custom output

```xml
<plugin>
  <groupId>com.jwebmp.plugins</groupId>
  <artifactId>angular-maven-plugin</artifactId>
  <version>2.0.3-SNAPSHOT</version>
  <executions>
    <execution>
      <goals><goal>build</goal></goals>
    </execution>
  </executions>
  <configuration>
    <outputDirectory>${project.basedir}/frontend</outputDirectory>
    <appClasses>
      <appClass>com.example.AdminApp</appClass>
      <appClass>com.example.PublicApp</appClass>
    </appClasses>
    <installDependencies>true</installDependencies>
    <buildAngular>true</buildAngular>
  </configuration>
</plugin>
```

### Skip via command line

```shell
mvn install -Djwebmp.angular.skip=true
```

## Verifying the plugin end to end by hand

There is deliberately no `maven-invoker-plugin` integration test: the invoker plugin and its dependencies are not available from an offline local repository, so such a test cannot be deterministic in an offline build. The unit tests (`mvn test`) cover the module layer (`AngularRuntimeTest`, which builds real JPMS modules and runs the real `TypeScriptCompiler`) and the goals' helpers. To check a real Maven run, use a throw-away project:

1. `mvn install` this plugin (and have `com.jwebmp.plugins:angular` and the GuicedEE snapshot installed).
2. Create a project with `module-info.java` (`open module demo.it { requires com.jwebmp.core.angular; exports demo; }`), one `@NgApp` class with a `bootComponent`, and a `@NgComponent` class; depend on `com.jwebmp.plugins:angular` and `com.guicedee:inject`, import the GuicedEE and JWebMP BOMs, and add this plugin without configuration.
3. Run `mvn -DHTTP_ENABLED=false install` (or `process-classes`). Expect `Using JPMS module layer for the Angular TypeScript build (project module 'demo.it', ...)` and the framework line `Serving Angular TS for defined @NgApp ...`, then the generated TypeScript below `target/webroot/<app>`.
4. Add `-Djwebmp.angular.install=true` / `-Djwebmp.angular.build=true` / `-Djwebmp.angular.docker=true` (and `-Djwebmp.angular.ensureToolchain=true`) to exercise npm, the Angular CLI and Docker; each of these needs the tool on the machine (network for npm, a running daemon for Docker) and fails with its own message when it is missing.

## Troubleshooting

| Symptom | Cause | Fix |
|---|---|---|
| `No @NgApp implementations found; skipping TypeScript build.` | No `@NgApp`-annotated classes on the resolved classpath. | Ensure your app module is a dependency and the correct `classpathScope` is set. |
| `Packaged artifact not found.` | `classpathScope=packaged` but the `package` phase has not run. | Bind the goal to the `package` phase or later, or switch to `runtime`/`compile` scope. |
| `Unable to resolve the JPMS module layer for project module '...'` | The project module `requires` a module that is not on the resolved classpath, or two modules contain the same package. | Read the module named in the message; add the dependency to the project (or fix the module descriptors). |
| `Project output ... has no module-info.class` / `GuicedEE only scans named JPMS modules ...` / `No scan sources matched module names [...]` | The project is not a named module, so GuicedEE 2.7 has nothing it can scan. | Add a `module-info.java` that `requires com.jwebmp.core.angular`, and make sure the classes are compiled before the goal runs (the default `install` phase is late enough; for an earlier phase use `process-classes`). |
| `IllegalAccessError ... FastClassByGuice ...` in the log | `guice_custom_class_loading=CHILD` reached the framework's Guice from the Maven JVM. | The plugin clears it itself; if you still see it, check `MAVEN_OPTS` / `.mvn/jvm.config` for the property. |
| `Configured app class does not implement INgApp` | The class listed in `<appClasses>` exists but does not implement `INgApp<?>`. | Verify the class implements `INgApp` and is annotated with `@NgApp`. |
| Dependency installation fails on the current OS | `DependencyManager.isOsSupported()` returned `false`. | Check the log for the unsupported OS name; run npm manually or on a supported platform. |
| `Angular build output not found under …` | `buildDockerImage=true` but no Angular browser output with an `index.html` exists under the app directory. | Enable `buildAngular=true` so the Angular build runs before the Docker step, or verify a previous build populated the dist directory. |
| `Docker build failed with exit code …` | The `docker build` command returned a non-zero exit code. | Check the build output above the error. Common causes: Docker daemon not running, Dockerfile syntax error, or network issues pulling the base image. |
| `Could not resolve or generate a Dockerfile` | The plugin could not write a Dockerfile to the app output directory. | Verify the output directory is writable and disk space is available. |
