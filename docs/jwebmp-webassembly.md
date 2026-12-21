# Verify the JWebMP WebAssembly plugin

DevelopmentSuite pins [JWebMP/WebAssembly at ded2ed1](https://github.com/JWebMP/WebAssembly/tree/ded2ed1c92173d2f47adc4af9e8d5cc7776f6405) as an optional source checkout. Its standalone host runs two Java plugins without Angular. See the [consumer guide](https://github.com/JWebMP/WebAssembly/blob/ded2ed1c92173d2f47adc4af9e8d5cc7776f6405/docs/standalone.md) for the host contract, package loading, replacement and disposal.

## Reproduce the check

Start at the root of a fresh DevelopmentSuite checkout containing this pin. Use JDK 25, Node 24, npm and the plugin's Maven 4 wrapper. Allow access to the pinned Maven inputs, npm packages and Playwright browser downloads on first use. Initialize only the named submodule. Avoid --remote because it follows a branch tip.

```powershell
$path = 'JWebMP/plugins/webassembly'
$pin = 'ded2ed1c92173d2f47adc4af9e8d5cc7776f6405'
git submodule update --init --checkout -- $path
if ($LASTEXITCODE -ne 0) { throw 'Submodule checkout failed' }
if ((git rev-parse "HEAD:$path") -ne $pin -or (git -C $path rev-parse HEAD) -ne $pin) {
    throw 'Unexpected WebAssembly revision'
}
Set-Location $path
npm ci --ignore-scripts --no-audit --no-fund
if ($LASTEXITCODE -ne 0) { throw 'Dependency setup failed' }
npx --no-install playwright install chromium firefox webkit
if ($LASTEXITCODE -ne 0) { throw 'Browser setup failed' }
.\mvnw.cmd -B -ntp verify
if ($LASTEXITCODE -ne 0) { throw 'Plugin verification failed' }
```

On Unix run the same Git, npm and Playwright commands with the path and pin above, then use ./mvnw -B -ntp verify. With populated caches, npm ci accepts --offline and the wrapper accepts -o.

## Read the results

The wrapper runs JVM tests, compiles the editor and tally separately with TeaVM and starts a loopback HTTP server for browser tests. Check for BUILD SUCCESS and a PASS standalone result for each of Chromium, Firefox and WebKit. Inspect compiler/target/chromium.json, firefox.json and webkit.json under the plugin for module hashes, sizes, timings, requests and worker counts.

The standalone test opens two slots, drives Java handlers, replaces one plugin and repeats with a same-ID upgrade. Both cycles must finish with empty slots and zero tracked workers. Missing Wasm GC support, an offline package load, altered bytes and incompatible ABI must each leave the slot empty with a visible error. Additional editor and visual checks run in Chromium and Firefox. All approvals and application data are synthetic. These checks cover the renderer and host only.

If verification fails, check the Git revision, tool versions and availability of the pinned dependencies and browsers. Restore missing inputs and rerun verify in a fresh checkout. Keep generated packages, browser reports and worker output under target out of Git. Never bypass an import or integrity rejection.

## Relationship to the existing build

The [suite POM](../pom.xml) selects JWebMP/bom through jwebmp-boms and the Angular Maven plugin and Angular through jwebmp. The [source inventory](jwebmp-plugin-pins.md) is broader than the reactor. This gitlink leaves both profiles and the Angular and BOM pins unchanged.

The browser plugin builds renderer, guest and compiler in its own reactor. It imports the timestamped guiced.net BOM 2.7.0-20261210.083930-6 and verifies selected JWebMP classes and compiler inputs against its lock. Its local snapshot modules stay within that reactor. The existing Angular build requires no WebAssembly package, TeaVM dependency or browser runtime from this pin. No suite BOM entry or release job is added.
