# JWebMP plugin maintenance audit: Browser assets batch

Audit date: 2026-12-09. Parent: DevelopmentSuite #327 (Project 12, "JWebMP Plugin Porting to Vert.x"). Scope: #142, #144, #145, #146, #147, #149, #150, #158.
Method: read-only. Local checkouts under `JWebMP/plugins/`, `pom.xml` (`jwebmp` profile), `JWebMP/bom/pom.xml`, `docs/jwebmp-plugin-pins.md`, plus `gh api` and npm registry queries (no personal data sent). Nothing was built, posted, closed, moved, archived or committed.

## Summary

| Issue | Plugin | Disposition | Reason | Recommended next action |
| --- | --- | --- | --- | --- |
| #142 | FastClick | Retired | Wraps AngularJS-only `ng-fastclick` (last commit 2015) around `ftlabs/fastclick`, whose own README says modern mobile browsers no longer have the 300 ms delay; upstream archived; wrapper cannot compile | Close as not planned; no replacement needed (native browser behaviour plus `touch-action: manipulation`); move pin to the retired table |
| #144 | Ionicons | Unverified (upstream Maintained, wrapper stale) | `ionic-team/ionicons` is healthy (8.1.1, 2026-11-19) but the wrapper bundles 4.5.10-1 (2019), references a CSS path that is not in the jar, and uses removed GuicedEE APIs | Keep in triage; needs an owner who will re-bundle 8.x and port the module, then re-gate. Do not admit now |
| #145 | Linear Gradients | Retired | Wraps `brandonaaron/jquery-gradient` (archived, last commit 2010); native CSS `linear-gradient()` replaces it; wrapper cannot compile | Close as not planned; use CSS gradients through the core background CSS API |
| #146 | Pace | Unverified (upstream Maintained, wrapper stale and behind a security fix) | `CodeByZach/pace` released 1.3.0/1.3.1 in Nov 2026 incl. a security fix; wrapper bundles pace.js 1.2.4 and cannot compile | Keep in triage; port plus bump to 1.3.1 is the only path to admission; needs a named owner |
| #147 | Particles.js | Retired | Upstream `VincentGarreau/particles.js` has no release since 2015-05-09 and no commit since 2017-03-25; tsParticles is the maintained successor with a migration guide; wrapper cannot compile | Close as not planned; open a separate candidate for a new tsParticles wrapper under `JWebMP` if wanted (none exists today) |
| #149 | Soft History Change | Retired | AngularJS 1.x directive (`JW_APP_NAME.directive`), no upstream library; Angular router and `Location` cover the use case; wrapper cannot compile | Close as not planned; use the Angular plugin router |
| #150 | Text Input Effects | Retired | Codrops 2015 demo code (last commit 2017) with a non-OSI "do not redistribute as-is" licence bundled in a GPL-3.0 jar; no maintained upstream | Close as not planned; use Angular Material form fields or Web Awesome inputs, both already in the profile |
| #158 | Web Log Appender | Retired | The "Blocked" status has no written reason; the code is a 294-line skeleton with no appender or push logic, built on Atmosphere, LogMaster and `javax.validation`; there is nothing to port | Close as not planned; move off Blocked; any log-tailing feature is a new design on Log4j2 plus the Guiced Vert.x WebSocket module, with authorisation |

Counts: 6 Retired, 2 Unverified (both have a maintained upstream library, neither wrapper is admissible today), 0 Maintained.

Reactor status: none of the eight artifacts appears in the `jwebmp` profile of `pom.xml` (the profile lists no `fastclick`, `ionicons`, `gradient`, `pace`, `particles`, `soft-history`, `text-input` or `web-log` module) or in `JWebMP/bom/pom.xml` (grep for all eight artifact names returned nothing, 52 `artifactId` entries). No other pom in the checkout depends on them except the untracked `blur-admin-theme` plugin, which depends on `web-log-appender` (see #158).

## Findings common to all eight wrappers

- Every wrapper checkout's last commit is `Updates for version 2` by Marc Magon dated 2024-02-04 (SHAs in the sections below), except `web-log-appender` whose last commit is `module-info removal of import statements`, 2019-01-27. GitHub `pushedAt` equals those dates. None is archived. All are owned by `GedMarc` (the personal account), none has a release. Licence is GPL-3.0 on seven; `GedMarc/JWebMP-Fastclick` has no licence file at all (GitHub reports none, no `LICENSE` in the checkout).
- No equivalent repository exists in the `JWebMP` organization (`gh repo list JWebMP`: 63 repos; none for these eight; the `JWebMP/Plugins` catalogue repo lists no matching directory). Nothing to reuse under the "reuse an existing canonical JWebMP repository" clause.
- Build wiring is from an older generation and does not resolve in the current reactor. All except `web-log-appender` use parent `com.guicedee:dev-kit:2.0.0-SNAPSHOT` with `relativePath ../../../../../../`; `web-log-appender` uses `com.jwebmp:jwebmp-builder:0.0.0_0-SNAPSHOT`. Neither `dev-kit` nor `jwebmp-builder` is defined by any pom in `GuicedEE/parent`, `GuicedEE/bom`, `JWebMP/bom`, `JWebMP/core` or `JWebMP/client`. Maintained plugins such as `JWebMP/plugins/easing` use `com.jwebmp:parent:2.0.3-SNAPSHOT` and a `modelVersion` 4.1.0 pom.
- Source targets are `src/jre11` and `src/jre8` split layouts, not the single-source layout used by maintained plugins.
- Module descriptors use `com.guicedee.guicedinjection.interfaces.IGuiceScanModuleInclusions` / `IGuiceScanModuleExclusions` and `com.jwebmp.guicedinjection...`. Those interfaces now live in `GuicedEE/client` as `com.guicedee.client.services.config.IGuiceScanModuleInclusions` / `...Exclusions` / `...IGuiceScanJarExclusions`, and maintained plugins (for example `easing`) use `tools.jackson.databind`, `com.jwebmp.client` and `com.jwebmp.core.base.angular.client`. The old imports will not compile. `JWebMP/core/src/main/java/module-info.java` itself provides `com.guicedee.client.services.config.IGuiceScanModuleInclusions`.
- Supported runtime: the task brief states Java 25 and Vert.x; the wrappers declare no JDK floor beyond Java 11 module layouts, have never been built on a JDK 25 / Vert.x toolchain, and carry no Vert.x code (`web-log-appender` is the only one that claims push, via Atmosphere).
- Precedent: `docs/jwebmp-plugin-pins.md` already excludes AngularJS-only wrappers ("AngularJS-only, confirmed by Maven dependency or upstream README; excluded"). #142 and #149 fall under that rule.

---

## #142 FastClick

- Pin: `JWebMP/plugins/fastclick` = `GedMarc/JWebMP-Fastclick@0e9a1334c4d03ea019a922de50ea30c3bdddfcb4` (2024-02-04, "Updates for version 2"; before that 2022-06-07, 2022-04-10). Artifact `com.jwebmp.plugins.javascript:jwebmp-fastclick:2.0.0-SNAPSHOT`, module `com.jwebmp.plugins.angularfastclick`.
- Canonical owner today: `GedMarc` (personal). No `JWebMP` org repo. Repo has no licence file; 1 open issue (a Snyk "upgrade gulp 3.9.1 to 4.0.0" PR notice from 2020-10-20).
- What it actually wraps: not `fastclick` directly but `ng-fastclick` 1.0.2 (bower, `8bitDesigner/ng-fastclick`), an AngularJS module requiring `angular >1.3.0`. `AngularFastClickModule extends AngularModuleBase` registers the AngularJS module name `"ng-fastclick"`. The wrapper README states the reason for existing is AngularJS 1.5's deprecation of its own 300 ms `ngClick` handling.
- Upstream chain:
  - `ftlabs/fastclick` (Financial Times Labs): archived, MIT, latest release v1.0.6 (2015-01-26), last commit `f77afc87a` 2021-02-12 (an automated CODEOWNERS commit; last human change `7e400d112` 2019-02-14, a terminology rename), 275 open issues. Its README states: "As of late 2015 most mobile browsers - notably Chrome and Safari - no longer have a 300ms touch delay, so fastclick offers no benefit on newer browsers, and risks introducing bugs into your application." It also documents that Chrome 32+ on Android with `width=device-width` has no delay and that `touch-action: manipulation` removes it elsewhere.
  - `8bitDesigner/ng-fastclick`: last commit `e48f110c6` 2015-08-05 ("1.0.2"), last push 2016-10-25, no releases.
  - npm `angular-fastclick` (cited by the wrapper) is a separate `streamsure` fork at 1.0.9 (2024-09-02) that still depends on `fastclick ^1.0.6`; it is a gulp-build refresh, not a behavioural change.
- Why the wrapper cannot be admitted:
  - AngularJS reached end of life on 2021-12-31; the Angular plugin in this reactor is Angular 2+/TypeScript. `AngularModuleBase` and `IAngularModule` (imported from `com.jwebmp.core.base.angular.modules` / `...angular.services`) are not defined anywhere in `JWebMP/core`, `JWebMP/plugins/angular` or `JWebMP/plugins/tsclient`.
  - The POM depends on `com.jwebmp.plugins.angular:angularts`, which no reactor module produces (the current `JWebMP/plugins/angular` is `com.jwebmp.plugins:angular`).
  - The functional purpose is gone: the problem FastClick solved was removed from the browsers it targeted, and its own README warns against using it.
- In `pom.xml` jwebmp profile / BOM: no / no.
- Disposition: Retired. Reason: obsolete browser workaround on an AngularJS-only wrapper. Supported replacement: none required (browser default behaviour; `<meta name="viewport" content="width=device-width">` and CSS `touch-action: manipulation` if a legacy target needs it).
- Next action: close #142 as not planned; move `fastclick` to the retired section of `docs/jwebmp-plugin-pins.md`; leave `GedMarc/JWebMP-Fastclick` for its owner to archive.

Proposed ticket comment (#142):

> Maintenance audit result for #327: **Retired** (not admitted to the supported set).
> - Wrapper: `GedMarc/JWebMP-Fastclick@0e9a1334c4d0` (last commit 2024-02-04, no licence file, no `JWebMP` org repo). It wraps AngularJS-only `ng-fastclick` 1.0.2 (requires `angular >1.3.0`; upstream last commit 2015-08-05). `AngularModuleBase`/`IAngularModule` and `com.jwebmp.plugins.angular:angularts` no longer exist in the reactor, so it cannot compile; AngularJS has been end-of-life since 2021-12-31. `docs/jwebmp-plugin-pins.md` already excludes AngularJS-only wrappers.
> - Library: `ftlabs/fastclick` is archived (last release v1.0.6, 2015-01-26; last commit 2021-02-12). Its README says that since late 2015 mainstream mobile browsers no longer have the 300 ms tap delay and that FastClick "risks introducing bugs".
> - Replacement: none needed; use the viewport meta tag and `touch-action: manipulation`.
> - Not in the `jwebmp` profile or `JWebMP/bom`. Recommend closing as not planned and moving the pin to the retired table. No upstream repository was archived or modified by this audit.

---

## #144 Ionicons

- Pin: `JWebMP/plugins/ionicons-plugin` = `GedMarc/JWebMP-IoniconsPlugin@267a573c193950491c6a55d650b78b6bea556342` (2024-02-04). Artifact `com.jwebmp.plugins.ion:jwebmp-ion-icons:2.0.0-SNAPSHOT`, module `com.jwebmp.plugins.ionic.ionicons`. GPL-3.0, no releases, 0 open issues, 8 Java files, one test class.
- Canonical owner today: `GedMarc`. No `JWebMP` org repo.
- Upstream: `ionic-team/ionicons` (MIT, owner `ionic-team`), npm `ionicons`.
  - Latest release v8.1.1, 2026-11-19; previous 8.1.0 2026-07-28; 8.0.0 2025-05-02. Last commits 2026-11-19 (`89cba595a` 8.1.1; `02456263e` "Merge commit from fork"; `d1e2c4864` 2026-07-28 "add font icon support to ion-icon"). 92 open issues.
  - The 8.1.1 release note is a security fix: "harden svg sanitization for data urls and parsing, see GHSA-xg58-2j88-q7f7". The advisory is not yet published in the global advisory database (404 from `advisories/GHSA-xg58-2j88-q7f7`), so affected version ranges could not be confirmed; I have not assumed the 4.x bundle is or is not affected.
  - Ionicons 4.5.10-1 was published 2019-06-19; 4.6.3 2019-08-21; 5.0.0 2020-02-06; 6.0.0 2021-11-08; 7.0.0 2023-03-07.
- Wrapper bundle vs upstream:
  - Bundled `jar-resources/bower_components/Ionicons/docs/css/ionicons.min.css` header: "Ionicons, v4.5.10-1" (2019). Upstream current is 8.1.1, four major versions ahead. `bower.json` pulls `ionic-team/ionicons.git` unpinned; the jar contains only a `docs/` tree and `stencil.config.min.js`.
  - `@PluginInformation` claims `pluginVersion = "5.2.3"`, `IonIconsJSReference` declares 4.2 with a CDN fallback to 4.2.0. Three different versions in one module; the bundle matches none.
  - Defect: `IonIconsPageConfigurator` adds `bower_components/Ionicons/css/ionicons.min.css`, but the file in the jar is under `bower_components/Ionicons/docs/css/`. The CSS reference would 404. The JS reference (`docs/ionicons.min.js`) does exist.
  - The `IonIcons` enum and the iOS auto-switch logic use the v4 `ios-`/`md-` naming scheme and `net.sf.uadetector.OperatingSystemFamily` for OS sniffing (`requires net.sf.uadetector.core`); upgrading to 5+ renames icons, so the enum cannot be reused as is.
  - Does not compile: legacy GuicedEE imports (`com.guicedee.guicedinjection.GuiceContext`, `...interfaces.IGuiceScanModuleInclusions`) and the dead `dev-kit` parent.
- In `pom.xml` jwebmp profile / BOM: no / no.
- Maintenance evidence summary: library, Maintained (releases and commits within the last month, security fix handling, named org owner). Wrapper, not maintained by any recorded process (single bulk commit 2024-02-04, stale bundle, broken resource path).
- Disposition: Unverified. Upstream is Maintained but the wrapper fails the gate (no canonical JWebMP owner, bundle four majors behind, does not build). A missing recent commit on the wrapper is not the reason; the reasons are the concrete defects above. Candidate to re-gate if an owner commits to: transfer or recreate under `JWebMP`, re-bundle `ionicons` 8.1.1 from npm, rewrite the icon enum for v5+ names, drop UADetector, port the module descriptor, and test missing-icon handling.
- Next action: keep #144 in triage. Ask for a named maintainer; do not add to the reactor or BOM until then. Check whether Font Awesome / Material icons already in the profile cover the actual consumer need before investing.

Proposed ticket comment (#144):

> Maintenance audit result for #327: **Unverified** (stays in triage; not admitted).
> - Library: `ionic-team/ionicons` (MIT) is actively maintained: v8.1.1 released 2026-11-19, v8.1.0 2026-07-28, v8.0.0 2025-05-02; 8.1.1 contains a security fix ("harden svg sanitization", GHSA-xg58-2j88-q7f7).
> - Wrapper: `GedMarc/JWebMP-IoniconsPlugin@267a573c1939` (last commit 2024-02-04, GPL-3.0, no `JWebMP` org repo) bundles Ionicons 4.5.10-1 (2019), declares 5.2.3 in `@PluginInformation` and 4.2 in `IonIconsJSReference`, and `IonIconsPageConfigurator` points at `bower_components/Ionicons/css/ionicons.min.css` while the jar only contains `.../docs/css/ionicons.min.css`. It uses removed GuicedEE APIs and the nonexistent `dev-kit` parent, so it does not build in the current reactor. Not in the `jwebmp` profile or `JWebMP/bom`.
> - Needed to re-gate: a named maintainer, canonical `JWebMP` repo, bundle re-based on `ionicons` 8.x with the v5+ icon names, UADetector OS sniffing removed, module ported, and the missing-icon behaviour tested on JDK 25.
> - No upstream repository was archived or modified by this audit.

---

## #145 Linear Gradients

- Pin: `JWebMP/plugins/jqgradient-linear-plugin` = `GedMarc/JWebMP-JQGradientLinearPlugin@1a6ef01e43182b6ee491891114a6a19b42ffd648` (2024-02-04). Artifact `com.jwebmp.plugins.jquery:jwebmp-linear-gradients:2.0.0-SNAPSHOT`, module `com.jwebmp.plugins.jqgradientlinear`. GPL-3.0, 0 issues, 6 Java classes, one test.
- Upstream: `brandonaaron/jquery-gradient` (`pluginSourceUrl`). Archived, last commit `1a063bf9d` 2010-02-12, no releases, 28 stars, 1 open issue. Bundled `jquery.gradient.js` is "Version 1.0.1-pre", copyright 2008, dual MIT/GPL, and its colour maths is credited to a 2000s slayeroffice script. The plugin generates gradient stripes through DOM/JS rather than CSS. `@PluginInformation` last updated 2017/03/04.
- Why the wrapper cannot be admitted: no maintained upstream and the underlying problem (gradients in browsers without CSS gradients) is solved by the platform. CSS `linear-gradient()` is universally supported; the core module has a `BackgroundCSSImpl` (`JWebMP/core/.../htmlbuilder/css/backgrounds/`) so a gradient can be set as a `background-image` value. I did not find a typed gradient helper in `client` or `core` (grep for "gradient" returned nothing), so a typed API would be new work, not a port. The wrapper also does not compile (legacy GuicedEE imports, dead parent) and its jQuery dependency is only declared via `pluginDependancyUniqueIDs = "jquery"`.
- In `pom.xml` jwebmp profile / BOM: no / no.
- Disposition: Retired. Supported replacement: native CSS `linear-gradient()`.
- Next action: close #145 as not planned; move the pin to the retired table. If typed gradient stops are wanted, raise it as a core CSS feature request, not a plugin.

Proposed ticket comment (#145):

> Maintenance audit result for #327: **Retired** (not admitted).
> - Wrapper `GedMarc/JWebMP-JQGradientLinearPlugin@1a6ef01e4318` (last commit 2024-02-04) bundles `jquery.gradient.js` 1.0.1-pre (copyright 2008). Upstream `brandonaaron/jquery-gradient` is archived with its last commit on 2010-02-12 and no releases.
> - The browser capability it emulates is native CSS `linear-gradient()`; `JWebMP/core` already exposes `BackgroundCSSImpl` for the `background-image` property. No jQuery plugin is required.
> - The wrapper does not build in the current reactor (`com.guicedee:dev-kit` parent and `com.guicedee.guicedinjection.interfaces.*` no longer exist). Not in the `jwebmp` profile or `JWebMP/bom`.
> - Recommend closing as not planned and moving the pin to the retired table. Typed gradient-stop support, if wanted, belongs in `JWebMP/core` as a new issue.

---

## #146 Pace

- Pin: `JWebMP/plugins/pace-plugin` = `GedMarc/JWebMP-PacePlugin@06846f5a1184119122375d2487e8f0b5b5b45981` (2024-02-04). Artifact `com.jwebmp.plugins.javascript:jwebmp-pace-loader:2.0.0-SNAPSHOT`, module `com.jwebmp.plugins.pace`. GPL-3.0, 0 issues, 9 Java files; includes a `PaceThemeTest`.
- Upstream: `CodeByZach/pace` (MIT), npm `pace-js`. `HubSpot/pace` now redirects to it, so the canonical owner is Zachary Miller (`CodeByZach`).
  - Releases: v1.3.1 2026-11-05, v1.3.0 2026-11-02, v1.2.4 2021-03-03, v1.2.3 2020-11-15. Last commits `eb7d40c54` / `9c65463b4` / `53840694a` / `02f79f227` 2026-11-08 to 2026-11-10 (CI work). 54 open issues.
  - v1.3.0 release notes: "Security: Fixes GHSA-5fmc-v4p3-pqpg: on pages that show user-supplied HTML, a `data-pace-options` attribute in that HTML could pollute `Object.prototype` or inject HTML through the `className` option"; also adds Trusted Types support. v1.3.1 fixes `eventLag: false` never finishing. The advisory is not yet in the global database (404), so affected ranges are taken from the release note only.
- Wrapper bundle: `jar-resources/bower_components/PACE/pace.js` header is "pace.js v1.2.4", while `bower.json` metadata still says 1.0.2 from `HubSpot/pace`. `@PluginInformation` says `pluginVersion = "1.2.3"`, source `CodeByZach/pace` (correct), last updated 2020/12/14. So the bundle is 2 releases behind and pre-dates the security fix. Theme references use `bower_components/PACE/themes/xxXXxx/...` placeholders resolved by colour (black, blue, green, orange, pink, purple, red, silver, white, yellow directories exist).
- Does not compile: `com.guicedee.guicedinjection.interfaces.IGuiceScanModuleInclusions`, dead `dev-kit` parent.
- In `pom.xml` jwebmp profile / BOM: no / no.
- Maintenance evidence summary: library Maintained (releases and security fix within the last five weeks, named owner). Wrapper not maintained.
- Disposition: Unverified. Pace is a plain-JS, framework-free library and a feasible port, but the wrapper has no canonical owner, bundles a version before a security fix, and cannot be built. Admit only after: canonical `JWebMP` repo, rebundle of pace 1.3.1 (preferably from npm `pace-js`), module ported, and the "progress display and completion for a controlled local request" test from the issue passing. Because the bundled `pace.js` wraps `XMLHttpRequest`, `WebSocket` and history `pushState`/`replaceState` globally, check it against Angular router navigation and the Vert.x WebSocket traffic, and decide `data-pace-options` usage (now only read from the pace `<script>` tag).
- Next action: keep #146 in triage; do not ship the current bundle in any artifact.

Proposed ticket comment (#146):

> Maintenance audit result for #327: **Unverified** (stays in triage; not admitted).
> - Library: `CodeByZach/pace` (MIT; `HubSpot/pace` redirects there) is maintained: v1.3.1 2026-11-05 and v1.3.0 2026-11-02, commits through 2026-11-10. v1.3.0 fixes GHSA-5fmc-v4p3-pqpg (`data-pace-options` prototype pollution / `className` HTML injection) and adds Trusted Types support.
> - Wrapper: `GedMarc/JWebMP-PacePlugin@06846f5a1184` (last commit 2024-02-04, GPL-3.0, no `JWebMP` org repo) bundles `pace.js` v1.2.4, so it lacks that fix. It uses `com.guicedee:dev-kit` and `com.guicedee.guicedinjection.*`, which no longer exist, so it does not build. Not in the `jwebmp` profile or `JWebMP/bom`.
> - To re-gate: named maintainer, canonical `JWebMP` repo, re-bundle 1.3.1, port the module descriptor and Guiced scan hooks, and test progress start/finish on a local Vert.x request on JDK 25. Do not publish the current bundle.
> - No upstream repository was archived or modified by this audit.

---

## #147 Particles.js

- Pin: `JWebMP/plugins/particles-js` = `GedMarc/JWebMP-ParticlesJS@68019a277d43e7bb5967f7a478afa90af4d80d22` (2024-02-04). Artifact `com.jwebmp.plugins.javascript:jwebmp-particlesjs:2.0.0-SNAPSHOT`, module `com.jwebmp.plugins.particlejs`. GPL-3.0, 0 issues, 49 Java files (typed options and themes), three tests.
- Upstream: `VincentGarreau/particles.js` (MIT), npm `particles.js`. Bundled 2.0.0, which is also the latest: tag 2.0.0 published 2015-05-09 (npm 2.0.0 published 2015-05-09, npm record last touched 2022-06-23 with no new version). Last commit on `master` `d01286d6d` 2017-03-25 ("Update README.md"); last on `dev` `c18c1b448` 2015-09-27. 363 open issues. Not archived and no deprecation notice in its README, so it is not formally declared abandoned; this audit does not use the old timestamp alone, but the combination of no release in 11 years, an issue backlog without maintainer activity and a maintained successor.
- Maintained successor: `tsparticles/tsparticles` (MIT, owner `matteobruni` / org `tsparticles`). GitHub release v4.4.0 2026-08-31 (v4.3.1 2026-07-01, v4.1.x May-June 2026); npm `@tsparticles/engine` latest 4.6.0 (modified 2026-11-13); last commit `814efd3b6` 2026-11-18; 33 open issues; v5 branch being prepared. Its README has a "Migrating from Particles.js" section and `markdown/pjsMigration.md` (migration guide),. No JWebMP wrapper for tsParticles exists (nothing in the `JWebMP` org, `GedMarc` repo search, or the local tree: grep for "tsparticles" over `JWebMP/` is empty).
- Wrapper does not compile: legacy GuicedEE imports (`com.guicedee.guicedinjection.GuiceContext`, `IGuiceScanModule*`), dead parent. `requires com.fasterxml.jackson.databind` (reactor now on `tools.jackson`). The issue's initialization and teardown behaviours have not been exercised.
- In `pom.xml` jwebmp profile / BOM: no / no.
- Disposition: Retired (wrapper over an unreleased-since-2015 library, superseded). Supported replacement: tsParticles. Caveat for the ticket text: do not describe upstream as "deprecated" or "abandoned"; state release dates and the successor.
- Next action: close #147 as not planned. If particle effects are wanted, open a new candidate "tsParticles wrapper" under the `JWebMP` org, scoped to `@tsparticles/engine` (>= 4.x), Angular component and `JWebMP` typed options reusing the 49-class option model where it matches the `particles.js` schema; gate it separately.

Proposed ticket comment (#147):

> Maintenance audit result for #327: **Retired** (not admitted); supported replacement exists upstream but has no JWebMP wrapper yet.
> - Wrapper: `GedMarc/JWebMP-ParticlesJS@68019a277d43` (last commit 2024-02-04, GPL-3.0, no `JWebMP` org repo) bundles particles.js 2.0.0. It uses legacy `com.guicedee.guicedinjection.*` and the `dev-kit` parent, so it does not build in the current reactor. Not in the `jwebmp` profile or `JWebMP/bom`.
> - Library: `VincentGarreau/particles.js` has had no release since 2.0.0 (2015-05-09) and no `master` commit since 2017-03-25; 363 issues open. It is not archived and has no deprecation notice, so this is a supersession decision, not a claim about the author.
> - Successor: `tsparticles/tsparticles` (MIT) is maintained: v4.4.0 2026-08-31, npm `@tsparticles/engine` 4.6.0, last commit 2026-11-18, with a documented particles.js migration guide. No JWebMP wrapper for it exists today.
> - Recommend closing as not planned and, if wanted, raising a new "tsParticles wrapper" candidate under `JWebMP` to be gated on its own evidence.

---

## #149 Soft History Change

- Pin: `JWebMP/plugins/soft-history-change` = `GedMarc/JWebMP-SoftHistoryChange@ca420f3901ec4760517a5fd473eb7ff06c985a7d` (2024-02-04). Artifact `com.jwebmp.plugins.javascript:jwebmp-soft-history-change:2.0.0-SNAPSHOT`, module `com.jwebmp.plugins.softhistorychange`. GPL-3.0, 0 issues, one test; no `jar-resources` bundle.
- Upstream: none. The plugin is the author's own code: `SoftHistoryChange.js` is a 15-line AngularJS directive `JW_APP_NAME.directive('soft-history-change', function ($parse) {...})` using `$parse`, `scope.changeHistory` and `element.on('click')` to call `window.history.pushState(...)`. A second Java class (`SoftHistoryChangeFeature`) emits a `pushState` call directly. The underlying capability is the browser History API (a living standard; no library to track).
- Why it cannot be admitted: the directive is AngularJS-only (`JW_APP_NAME`, `$parse`, `scope`); `SoftHistoryChangeDirective extends AngularDirectiveBase` and `IAngularDirective` do not exist in `JWebMP/plugins/angular` (the only directive class there is `OnClickListenerDirective`); POM depends on the nonexistent `com.jwebmp.plugins.angular:angularts`. It builds query-string URLs from `location.pathname + "?" + path`, parses `includedParams` but never uses it, and there is no `popstate` handler anywhere in the wrapper (grep returned nothing), so Back-button state restoration, which the issue requires, is not implemented. The current Angular plugin ships the router (`RouterOutlet`, `DefinedRoute`) which owns URL and history state.
- In `pom.xml` jwebmp profile / BOM: no / no.
- Disposition: Retired (AngularJS-only, no upstream). Supported replacement: Angular Router (`Router.navigate`, `Location.go`/`replaceState`) through the JWebMP Angular plugin.
- Next action: close #149 as not planned; move the pin to the retired table.

Proposed ticket comment (#149):

> Maintenance audit result for #327: **Retired** (not admitted).
> - `GedMarc/JWebMP-SoftHistoryChange@ca420f3901ec` (last commit 2024-02-04, GPL-3.0, no `JWebMP` org repo) is a single AngularJS 1.x directive (`JW_APP_NAME.directive('soft-history-change', ...)` with `$parse` and `scope`) wrapping `window.history.pushState`. There is no upstream library behind it.
> - It extends `AngularDirectiveBase`/`IAngularDirective` and depends on `com.jwebmp.plugins.angular:angularts`, none of which exist in the reactor, so it cannot compile. It has no `popstate`/Back handling, which this issue's acceptance requires. `docs/jwebmp-plugin-pins.md` already excludes AngularJS-only wrappers. Not in the `jwebmp` profile or `JWebMP/bom`.
> - Replacement: the Angular Router and `Location` service from the maintained `JWebMP/plugins/angular` module.
> - Recommend closing as not planned and moving the pin to the retired table.

---

## #150 Text Input Effects

- Pin: `JWebMP/plugins/text-input-effects` = `GedMarc/JWebMP-TextInputEffects@cbee2fc713cb2e312e6348edc9f2a4d65d30125f` (2024-02-04). Artifact `com.jwebmp.plugins.forms:jwebmp-text-input-effects:2.0.0-SNAPSHOT`, module `com.jwebmp.plugins.textinputeffects`. GPL-3.0, 0 issues, 60 Java files (typed input components in `inputs/set1`, `inputs/set2`), several input tests.
- Upstream: `codrops/TextInputEffects` (Codrops tutorial demo from January 2015, `pluginSourceUrl = https://tympanus.net/Development/TextInputEffects/`). Not archived; last commit `b37c4936b` 2017-03-19 (a README PR merge), no releases, 951 stars, 3 open issues, no licence file. Its README grants: "Integrate or build upon it for free in your personal or commercial projects. Don't republish, redistribute or sell 'as-is'", linking the Codrops licensing page. The same text is shipped inside the wrapper jar (`jar-resources/textinputeffects/README.md`).
- Bundled payload: `set1.css`/`set2.css`, `classie.js` (a 2012-era class helper from bonzo, superseded by `Element.classList`), `codropsicons` font, demo pages and screenshot images, plus the custom `textinputeffects.js` focus/blur handler.
- Gate findings:
  - No maintained upstream and no maintenance policy; code is a one-off demo.
  - Licence: the bundled assets are under the Codrops licence, which is not an open-source licence and restricts redistribution "as-is", while the wrapper repo and jar are GPL-3.0 and distributed through Maven. This is my reading of the licence text, not legal advice; it needs a decision from the owner and, if the plugin were ever kept, written permission from Codrops.
  - Does not compile: legacy GuicedEE imports and dead `dev-kit` parent; `jackson` module names are old.
- In `pom.xml` jwebmp profile / BOM: no / no.
- Disposition: Retired. Supported replacement: Angular Material form fields (`MatFormField`, via `JWebMP/plugins/angular-material`) or Web Awesome inputs (`JWebMP/plugins/webawesome`), both already in the `jwebmp` profile; or plain CSS (`:focus-within`, `:placeholder-shown`) for the floating-label effect.
- Next action: close #150 as not planned; move the pin to the retired table.

Proposed ticket comment (#150):

> Maintenance audit result for #327: **Retired** (not admitted).
> - Wrapper `GedMarc/JWebMP-TextInputEffects@cbee2fc713cb` (last commit 2024-02-04, GPL-3.0, no `JWebMP` org repo) packages the Codrops "Text Input Effects" demo (`codrops/TextInputEffects`; last commit 2017-03-19, no releases, no licence file). The Codrops README only permits building on it and states "Don't republish, redistribute or sell 'as-is'", and the same notice ships inside the jar next to the GPL-3.0 wrapper. That is a licensing risk for a supported artifact (my reading; the owner should confirm). It also bundles `classie.js`, a 2012-era helper replaced by `classList`.
> - It does not build in the current reactor (`dev-kit` parent and `com.guicedee.guicedinjection.*` removed). Not in the `jwebmp` profile or `JWebMP/bom`.
> - Replacement: Angular Material form fields or Web Awesome inputs (both already in the `jwebmp` profile), or CSS `:focus-within` / `:placeholder-shown` for floating labels.
> - Recommend closing as not planned and moving the pin to the retired table.

---

## #158 Web Log Appender

- Pin: `JWebMP/plugins/web-log-appender` = `GedMarc/JWebMP-WebLogAppender@d8f14f2adb825cda1f1d23a5b5119898acd71eba` (2019-01-27, "module-info removal of import statements"; earlier 2019-01-17 "GPG Update", 2019-01-12 "No more need for separate JDK 11 builds", 2018-12-10, 2018-11-06). Artifact `jwebmp-web-log-appender` (parent `com.jwebmp:jwebmp-builder:0.0.0_0-SNAPSHOT`), module `com.jwebmp.plugins.weblogappender`. GPL-3.0, 0 issues, no tests (empty `src/test`). It is the oldest of the eight pins by five years.
- Why "Blocked": there is no written reason. #158 has no comments, one label (`jwebmp-vertx-porting`), no linked PR, and its board status is Blocked (issue last updated 2026-12-07T23:31:10Z); the sibling issue #142 is Backlog. The cause is therefore inferred from the code and the logging stack, as below.
- What the code actually is (294 lines of Java in total):
  - `WebLogAppenderPageConfigurator.configure(Page page)` just `return page;`. There is no `java.util.logging.Handler`, no Log4j appender, no JS, no subscription or push implementation. It holds a few static settings (div ids, `InsertAtTop`).
  - `WebLogAppenderDiv` is an empty `Div` wrapper; `WebLogMessage` is an abstract `Div` with `renderMessage(LogRecord)`; there are eight level-specific annotation classes under `annotations/`.
  - `README.md` is leftover template text ("A JWebMP Netbeans Template..."); `pluginGitUrl`/`pluginSourceUrl`/`pluginWikiUrl` all point at `GedMarc/JWebMP-ProjectTemplate`; `pluginVersion = "0.1"`; `pluginDependancyUniqueIDs = "atmosphere"`, i.e. it was designed to push through Atmosphere, which this stack no longer uses.
  - The only working appender in the tree is `JWebMP/plugins/blur-admin-theme/.../console/WebLogAppender.java` (`extends java.util.logging.Handler`, writes AJAX component updates and depends on `com.jwebmp.logger.LogFactory`, `com.jwebmp.guicedinjection.GuiceContext` and this stub's annotations). `blur-admin-theme` is an untracked directory in the current checkout (`?? JWebMP/plugins/blur-admin-theme/` in `git status`) and out of this batch's scope, but it is the only consumer and it also uses removed APIs.
- Dependencies that no longer exist: `com.jwebmp.logmaster` (`GedMarc/LogMaster`, "JWebMP Log Factory", last push 2024-02-04; no pom in `GuicedEE` or `JWebMP` depends on it), `java.validation` / `javax.validation` (reactor is on `jakarta.validation`), `com.jwebmp.guicedinjection` (now `com.guicedee.guicedinjection` / `com.guicedee.client`), `IGuiceScanJarExclusions` from `com.jwebmp.guicedinjection.interfaces`, the Atmosphere push channel, and the parent `jwebmp-builder`. The JDK-level split sources are `src/jre10` and `src/jre11` plus `build.xml`/`nbactions.xml` (NetBeans Ant leftovers).
- Fit with the current logging and Vert.x stack: Guiced logs through Log4j 2 (`GuicedEE/client/src/main/java/module-info.java` requires `org.apache.logging.log4j`, `.core`, `.jul`, `.layout.template.json`, `.slf4j2.impl`; `GuicedEE/inject` requires `log4j.core` and `log4j.jul`). A `java.util.logging` `LogRecord` abstraction is therefore the wrong integration point; a replacement would be a Log4j 2 appender. Delivery would use `GuicedEE/websockets` (module `com.guicedee.vertx.sockets`, with `GuicedWebSocketOnPublish`, `IWebSocketMessageReceiver`, group add/remove callbacks, last commit 2026-11-29) or the JWebMP Vert.x bridges (`JWebMPWebSocket`, `VertXEventBusBridgeIWebSocket`). The issue's own acceptance ("log delivery and subscriber cleanup through a local Vert.x WebSocket fixture") cannot be met by qualifying this plugin because no delivery code exists to qualify.
- Security note for any new design: streaming server log records to browser subscribers is an information-disclosure surface (stack traces, SQL, tokens, personal data). A new feature needs authenticated and authorised subscription, level/field filtering and redaction, rate limiting and subscriber cleanup on disconnect; none of that is in this plugin.
- In `pom.xml` jwebmp profile / BOM: no / no.
- Disposition: Retired (as a plugin to port: it is a non-functional skeleton). There is no supported replacement plugin today; the supported building blocks are Log4j 2 plus `GuicedEE/websockets` and the JWebMP Vert.x bridge. This is a new-feature decision for the owner, not a maintenance item.
- Next action: close #158 as not planned, move it off Blocked, record the reason on the card; if a log-tail feature is wanted, open a fresh design issue (Log4j 2 appender, per-session authorisation, bounded buffering, WebSocket group lifecycle, test on the local Vert.x fixture) under `JWebMP` or `GuicedEE`.

Proposed ticket comment (#158):

> Maintenance audit result for #327: **Retired** (not admitted). Board status "Blocked" had no written reason, so this records what the audit found.
> - `GedMarc/JWebMP-WebLogAppender@d8f14f2adb82` (last commit 2019-01-27, GPL-3.0, no `JWebMP` org repo) is a 294-line skeleton: `WebLogAppenderPageConfigurator.configure(Page)` returns the page unchanged, there is no log handler, no push code and no tests; the README is leftover NetBeans template text and the plugin metadata points at `JWebMP-ProjectTemplate`. It was designed around Atmosphere (`pluginDependancyUniqueIDs = "atmosphere"`) and the `com.jwebmp.logmaster` log factory (`GedMarc/LogMaster`, last push 2024-02-04), `javax.validation` and `com.jwebmp.guicedinjection`; none of those exist in the current reactor, and its parent `jwebmp-builder` is not defined. It cannot compile.
> - The acceptance in this issue (log delivery and subscriber cleanup through a local Vert.x WebSocket fixture) cannot be satisfied by qualifying it, because there is no delivery code. The only working appender in the tree is in the untracked `blur-admin-theme` plugin, which uses the same removed APIs.
> - The current stack logs through Log4j 2 (`GuicedEE/client`) and offers `GuicedEE/websockets` (`com.guicedee.vertx.sockets`) and the JWebMP Vert.x bridges for push. A log-tail feature would be a new design on those, with authorisation and redaction, not a port of this plugin.
> - Not in the `jwebmp` profile or `JWebMP/bom`. Recommend closing as not planned and moving the card off Blocked. No upstream repository was archived or modified by this audit.

---

## Open questions for the maintainer (none blocks the retirements)

1. Is there a named owner willing to maintain Ionicons (#144) or Pace (#146) under `JWebMP`? Both have healthy upstream libraries; without an owner they stay Unverified.
2. Is a tsParticles wrapper wanted? If so it should be a new candidate, not a reuse of #147.
3. The Codrops licence reading for #150 should be confirmed by the repository owner.
4. `blur-admin-theme` (untracked, out of scope here) depends on `web-log-appender` and should be handled by whichever agent audits themes.
