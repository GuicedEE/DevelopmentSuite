# JWebMP plugin maintenance audit: scroll / input / UI batch

Audit for DevelopmentSuite [#327](https://github.com/GuicedEE/DevelopmentSuite/issues/327) (GuicedEE Project 12). Batch: #135-#141. Audit date: 2026-12-09. Read-only: nothing was posted, moved, archived or committed. All upstream data was read through `gh api` and the public npm registry.

Gate used: admit only plugins where both the JWebMP wrapper and the real upstream library are maintained. A missing recent commit alone is not treated as abandonment; every "Retired" below rests on more than a timestamp (stated author/maintainer position, unanswered issues, concrete runtime incompatibility with the reactor baseline, or an archived upstream).

Reactor baseline compared against (checked in this checkout): `JWebMP/plugins/jquery` pins `jquery ^4.0.0` + `jquery-migrate ^4.0.2`; `JWebMP/plugins/bootstrap` pins `bootstrap ^5.3.8`; ported plugins (for example `toastr`, `prettify`, `prism`) use parent `com.jwebmp:parent:2.0.3-SNAPSHOT`, `com.jwebmp:jwebmp-core`, `com.guicedee.client.*` service interfaces and `tools.jackson.databind`.

## Summary

| Issue | Plugin | Disposition | One-line reason | Recommended next action |
| --- | --- | --- | --- | --- |
| [#135](https://github.com/GuicedEE/DevelopmentSuite/issues/135) | Malihu Custom Scrollbar | **Retired** (recommended) | Upstream last commit 2016-11-12, last release 3.1.5 on 2016-07-10, 9-year-old "abandoned?" issue unanswered, still uses `.bind/.unbind/$.expr[":"]` that jQuery 4 removes. Replacement: SimpleBar (#136) | Owner confirms; close as not planned, remove pin, record replacement |
| [#136](https://github.com/GuicedEE/DevelopmentSuite/issues/136) | SimpleBar | **Maintained** (upstream); wrapper stale | `simplebar` 6.3.3 / `simplebar-angular` 3.3.2 released 2025; wrapper bundles nothing and still describes 5.1 | Keep; set re-check date; port wrapper and pin `simplebar-angular` instead of `*` |
| [#137](https://github.com/GuicedEE/DevelopmentSuite/issues/137) | Spectrum Color Picker | **Retired** (recommended) | Upstream author says he is "not actively maintaining" (2019/2020); last commit 2020-07-23; npm 1.8.1 still calls removed `$.isArray`. Replacement: `ngx-color-picker` plugin (#100/#265) | Retire; do not wait for #100/#265 to clear |
| [#138](https://github.com/GuicedEE/DevelopmentSuite/issues/138) | X-editable | **Retired** | Upstream author added a deprecation notice on 2025-02-11 ("no longer receive any updates or support"); wrapper ships the Bootstrap 3 build | Close as not planned; remove pin; point to Angular Forms/Material inline editing |
| [#139](https://github.com/GuicedEE/DevelopmentSuite/issues/139) | BlockUI | **Retired** (recommended, medium confidence) | Upstream last commit 2014-11-24 (v2.70); jQuery 4 PRs closed unmerged; bundled 2.70 uses `$.isFunction`, `.bind`, `.unbind` | Owner confirms; replace with native `<dialog>`/`inert` or Angular overlay |
| [#140](https://github.com/GuicedEE/DevelopmentSuite/issues/140) | Counter Up | **Retired** | Upstream `bfintal/Counter-Up` archived; the npm artifact the wrapper uses is an archived, orphaned fork; wrapper has no Java API | Close as not planned; remove pin; Counter-Up2 is optional (dormant since 2021) |
| [#141](https://github.com/GuicedEE/DevelopmentSuite/issues/141) | Dynamic Source Code Viewer | **Retired** (recommended) | JWebMP-original glue over archived Google code-prettify; depends on a module/coordinate that no longer exists in the reactor; injects fetched source with `.html()` unescaped. Replacement: `prism` plugin | Close as not planned; if the feature is wanted, rebuild on `prism` |

Common facts for all seven:

- None is in the `jwebmp` profile of `pom.xml` (it lists client, testlib, core, vertx, rabbitcomms and the ported plugins). None of their artifact ids appears in any other `pom.xml` or BOM in the checkout, and none is in the JWebMP/Plugins catalogue `.gitmodules`. Result: nothing to remove from the reactor/BOM; removal is `.gitmodules` + gitlink + `docs/jwebmp-plugin-pins.md` row only.
- Local gitlinks equal the pins in `docs/jwebmp-plugin-pins.md` and the SHAs named in the issues. Every pinned commit is the "Updates for version 2" commit of 2024-02-04 by the wrapper owner; each GedMarc repo has 0 releases, 0 open issues and `pushed_at` 2024-02-04, and none is archived.
- Owner: `GedMarc/JWebMP-*` (personal account). No equivalent repo exists in the `JWebMP` organization (checked with `gh repo list JWebMP`, 63 repos; only Prettify and Prism relate to this batch).
- None of the seven wrappers is buildable against the current reactor as pinned: parents are `com.guicedee:dev-kit` (malihu, spectrum, xeditable, block-ui, dynamic viewer) or `com.jwebmp:jwebmp-builder` (simple-bar, counter-up), neither of which is in this checkout (ported plugins use `com.jwebmp:parent`); dependencies use `com.jwebmp.core:jwebmp-core` (current is `com.jwebmp:jwebmp-core`); `module-info` uses removed `com.guicedee.guicedinjection*`/`com.guicedee.guicedservlets` modules and `com.fasterxml.jackson.databind`; code imports `com.guicedee.guicedinjection.interfaces.IGuiceScanModuleInclusions` (current: `com.guicedee.client.services.config`). Java 25 / Vert.x behavior is therefore untested for all of them (not built: audit-only).
- License notes for any transfer: GitHub reports no license for the Malihu, SimpleBar, BlockUI and CounterUp wrappers; Spectrum, X-editable and Dynamic Viewer wrappers declare GPL-3.0.

---

## #135 Malihu Custom Scrollbar: Retired (recommended)

**Wrapper.** `GedMarc/JWebMP-MalihuCustomScrollBar` @ `4082edb7f5bb` (2024-02-04), submodule `JWebMP/plugins/malihu-custom-scroll-bar`, Maven `com.jwebmp.plugins.jquery:malihu-custom-scrollbar:2.0.0-SNAPSHOT`, module `com.jwebmp.plugins.malihuscrollbar` (declared in `src/jre11/java/module-info.java`, not `src/main/java`). Bundles upstream 3.1.5 (`.bower.json`, commit `eac2b0a`) plus jquery-mousewheel 3.1.13 under `src/main/webapp/bower_components`; reference pool still uses the removed-style `IReferencePool` with version 3.113. README is the empty template ("JWebMP-ComponentTemplate"). Not in the reactor profile/BOM.

**Upstream.** [`malihu/malihu-custom-scrollbar-plugin`](https://github.com/malihu/malihu-custom-scrollbar-plugin), MIT, not archived, 4,067 stars, 420 open issues, 24 open PRs. Evidence:

- Default branch last commit `5f1bb9d` 2016-11-12; last tag 3.1.5 (`eac2b0a`, 2016-07); npm `malihu-custom-scrollbar-plugin` latest 3.1.5 published 2016-07-10 (maintainer account `malihu`). No GitHub releases.
- Issue [#565](https://github.com/malihu/malihu-custom-scrollbar-plugin/issues/565) "is this project abandoned?" (2017-09-21) has had no maintainer reply. Issue [#678](https://github.com/malihu/malihu-custom-scrollbar-plugin/issues/678) "jQuery 4.X Support" (2024-08-17, open, no maintainer reply) lists `.bind()`, `.unbind()` and `jQuery.expr[":"]` as breaking. Recent activity (#451 on 2026-12-06, #680) is from outside contributors only.
- I counted in current master: 30 `.bind(` and 4 `expr[` uses; the bundled 3.1.5 file has 30 `.bind(` and 2 `.unbind(`. The reactor baseline is jQuery `^4.0.0` (with `jquery-migrate ^4.0.2`; migrate coverage of these calls is not verified).

**Supported runtime.** Declares `jquery >=1.6`; no stated support policy; no jQuery 4 build.

**Assessment.** No maintainer statement either way, so this is not "abandoned" on timestamp alone. The case for Retired is: no release in over 10 years, a decade of unanswered maintenance questions, a concrete incompatibility with the reactor's jQuery 4 baseline, and an actively maintained replacement of the same shape (SimpleBar, #136, keeps native scrolling) plus OverlayScrollbars (MIT; v2.17.0 on 2026-10-20 / v2.17.1 on npm 2026-11-17) as an alternative. What would flip this to Unverified: a statement or release from the upstream author, or a JWebMP-owned fork with a named maintainer.

**Proposed ticket comment**

```
Maintenance audit (#327): Retired (recommended), pending owner confirmation.

- Wrapper: GedMarc/JWebMP-MalihuCustomScrollBar@4082edb7f5bb (2024-02-04), pre-port APIs (dev-kit parent, com.guicedee.guicedinjection), bundles malihuscrollbar 3.1.5.
- Upstream: malihu/malihu-custom-scrollbar-plugin (MIT, not archived). Last commit 5f1bb9d on 2016-11-12; last tag/npm release 3.1.5 on 2016-07-10; issue #565 "is this project abandoned?" (2017) and #678 "jQuery 4.X support" (2024) have no maintainer reply.
- Reactor baseline is jQuery ^4.0.0. Upstream master still uses .bind()/.unbind()/$.expr[":"] that jQuery 4 removes (30 .bind( in master).
- Supported replacement: SimpleBar (#136), upstream Grsmto/simplebar, releases through 2025-11-09. Native scrolling is kept, which fits the "constrained container" behavior in this ticket.
- Not in the pom.xml jwebmp profile or any BOM.

Proposed action: close as not planned, drop JWebMP/plugins/malihu-custom-scroll-bar from .gitmodules and docs/jwebmp-plugin-pins.md, keep this comment as the historical reference. No action is proposed against the upstream repository.
```

---

## #136 SimpleBar: Maintained (upstream), wrapper needs a port

**Wrapper.** `GedMarc/JWebMP-SimpleBar` @ `ce88abaca3b3` (2024-02-04), submodule `JWebMP/plugins/simple-bar`, Maven `com.jwebmp.plugins.jquery:jwebmp-jquery-simplebar:2.0.0-SNAPSHOT`, parent `com.jwebmp:jwebmp-builder:2.0.0-SNAPSHOT` (not in this checkout), module `com.jwebmp.plugins.simplebar` (`requires transitive com.jwebmp.core.angular`). Not in the reactor profile/BOM. It is a real Angular wrapper: `SimpleBar` is a `DivSimple` with tag `ngx-simplebar`, `@TsDependency("simplebar-angular", "*")`, `@NgBootImportReference(SimplebarAngularModule)`. Wrapper-side gaps:

- `pluginVersion = "5.1.0"` and `bower.json` (`https://github.com/grsmto/simplebar.git`, unpinned) are stale; `SimpleBarReferencePool` still points at `bower_components/simplebar/simplebar.min.js` (v5.1) that is not present in the repo (no assets bundled), and uses the legacy `ReferencePool`/`com.guicedee.guicedinjection` APIs.
- `simplebar-angular` is requested as `*`, which today resolves to 3.3.2. That version still exports `SimplebarAngularModule` and selector `ngx-simplebar` with `options` input (checked in the published package), so the wrapper's generated TypeScript matches current upstream; pin it (for example `^3.3.2`) when porting.
- Package `ngx-simplebar` on npm (0.0.1, 2022, peer simplebar ^5.3.6) is a different, abandoned package; the wrapper only borrows its selector name. Do not confuse the two.
- Ported-plugin template (`toastr`, `prism`) is the model for the port; README is the empty template.

**Upstream.** [`Grsmto/simplebar`](https://github.com/Grsmto/simplebar), MIT, not archived, 6,407 stars.

- npm `simplebar` 6.3.3 (2025-11-09), 6.3.2 (2025-07-03), 6.3.1 (2025-05-10), 6.3.0 (2024-12-10); `simplebar-core` 1.3.2 and `simplebar-angular` 3.3.2 (both 2025-07-03). Maintainer `Grsmto` authored the publish commits (`dfbb9de` 2025-11-09, `46a2c4a` 2025-07-03) and merged contributor fixes (`0887305` css export, `9942d02` types).
- `simplebar-angular` peer range `@angular/core >=12.0.0`, so it covers the reactor's Angular plugin (generated TypeScript, no Java runtime coupling).
- Watch items, not blockers: no commit after 2025-11-09 (about 13 months at audit date); open issue [#732](https://github.com/Grsmto/simplebar/issues/732) asks for a `lodash` floor of 4.18.0 (advisory GHSA-r5fr-rjxr-66jc) and PRs #733 (closed unmerged 2026-08-13) and #734 (open) are unreviewed. `simplebar-core` depends on `lodash ^4.17.21`, so a fresh install resolves a patched lodash without an upstream release (a non-maintainer contributor made this point in #733).

**Assessment.** Maintained at the library level: regular releases through 2025-11, active maintainer, current Angular support. Admission to the supported set still needs the wrapper ported and compatibility evidence (separate from this gate). Recommend re-checking upstream on a fixed date (for example 2027-03-01) given the quiet period and the unreviewed lodash request.

**Proposed ticket comment**

```
Maintenance audit (#327): Maintained (upstream), wrapper needs the port.

- Upstream: Grsmto/simplebar (MIT, not archived). npm simplebar 6.3.3 / simplebar-core 1.3.2 / simplebar-angular 3.3.2; releases 2024-12-10, 2025-05-10, 2025-07-03, 2025-11-09; maintainer publish commits dfbb9de (2025-11-09) and 46a2c4a (2025-07-03). simplebar-angular peers @angular/core >=12.
- Wrapper: GedMarc/JWebMP-SimpleBar@ce88abaca3b3 (2024-02-04). Generated TypeScript (ngx-simplebar + SimplebarAngularModule) still matches simplebar-angular 3.3.2. Stale: pluginVersion 5.1.0, unused bower reference pool, parent com.jwebmp:jwebmp-builder, requests simplebar-angular "*".
- Not in the pom.xml jwebmp profile or any BOM; no equivalent repo under the JWebMP organization.
- Watch item: no upstream commit since 2025-11-09; open lodash advisory request (#732/#734). Re-check on 2027-03-01.

Next: transfer or re-home the wrapper to JWebMP, port to com.jwebmp:parent / com.guicedee.client APIs, pin simplebar-angular, then run the compatibility evidence listed in this ticket. SimpleBar is also the replacement target for #135.
```

---

## #137 Spectrum Color Picker: Retired (recommended)

**Wrapper.** `GedMarc/JWebMP-SpectrumPlugin` @ `6827fea3e042` (2024-02-04), submodule `JWebMP/plugins/spectrum-plugin`, Maven `com.jwebmp.plugins.jquery:jwebmp-spectrum-colour-picker:2.0.0-SNAPSHOT`, parent `com.guicedee:dev-kit`, module `com.jwebmp.plugins.spectrum.colourpicker` (in `src/jre11/java`). Not in the profile/BOM. Declared GPL-3.0 (upstream is MIT). It bundles no assets: `@TsDependency("spectrum-colorpicker", "*")` plus `@NgScript(node_modules/spectrum-colorpicker/spectrum.js)`. Wrapper issues seen: `pluginVersion = "1.8.0"`; `SpectrumDirective` runs `$(elementId)` with the bare id (no `#`) and adds the "make spectrum" step only as a comment; `module-info` provides `INgDirective` while `META-INF/services` lists `IAngularDirective`; it requires `com.jwebmp.plugins.jqueryui` via `jwebmp-jquery-ui`. These are port-time defects, not part of the gate.

**Upstream.** [`bgrins/spectrum`](https://github.com/bgrins/spectrum), MIT, not archived, 2,314 stars, 230 open issues.

- Default branch last commit `101b05c` 2020-07-23; npm `spectrum-colorpicker` 1.8.1 published 2020-05-15 (last GitHub release 1.8.0, 2016-08-22; tag 1.8.1 `9aa028d`).
- The author's own position: issue [#541](https://github.com/bgrins/spectrum/issues/541) ("Actively maintained?", 2019-04-18) reply "I'm not actively maintaining this at the moment" and on 2020-01-24 "I'm not actively maintaining this repo right now"; he will land only easy bugfixes. Issue [#552](https://github.com/bgrins/spectrum/issues/552) (2020-01-30) records the same.
- Issues #587, #588, #589 (2026-06 to 2026-11) are open without maintainer response.
- Concrete mismatch: the 1.8.1 npm file the wrapper resolves still contains `$.isArray(palette[0])` (spectrum.js line 252), which jQuery 4 removes; master fixed it (`Array.isArray`) after the npm release, so no published version carries the fix. Reactor baseline is jQuery `^4.0.0`.
- Fork: [`seballot/spectrum`](https://github.com/seballot/spectrum) / npm `spectrum-colorpicker2` 2.0.10 (2023-02-22), last commit 2023-04-28, single maintainer. It is a fork with different defaults, not a successor endorsed by the original author (see #552), and is itself quiet since 2023, so it is not proposed as the replacement.

**Supported replacement.** `JWebMP/plugins/ngx-color-picker` (`GedMarc/JWebMP-NgxColorPicker` @ `c3ac473`, tracked as #100 and #265) wraps `zefoy/ngx-color-picker` (npm 20.1.1, 2025-08-22, peer Angular `>=19`; repo pushed 2026-01-28, not archived). It is an Angular-native control, so it does not need jQuery at all. It has its own gate; this audit did not evaluate it.

**Proposed ticket comment**

```
Maintenance audit (#327): Retired (recommended).

- Wrapper: GedMarc/JWebMP-SpectrumPlugin@6827fea3e042 (2024-02-04); pre-port APIs; no bundled assets; requests spectrum-colorpicker "*".
- Upstream: bgrins/spectrum (MIT). Last commit 101b05c on 2020-07-23; last npm release 1.8.1 on 2020-05-15. The author wrote on 2019-04-23 and 2020-01-24 (issue #541) that he is not actively maintaining it; #552 repeats this. 2026 issues #587-#589 have no maintainer response.
- Concrete incompatibility: npm 1.8.1 (what "*" resolves to) still calls $.isArray, which jQuery 4 removes; the reactor pins jquery ^4.0.0. The fix exists only on master.
- Fork seballot/spectrum (spectrum-colorpicker2 2.0.10, 2023-02-22, last commit 2023-04-28) is a separate single-maintainer fork and also quiet; not proposed.
- Replacement: the Angular-native ngx-color-picker plugin (#100 / #265; upstream zefoy/ngx-color-picker 20.1.1, 2025-08-22). Its own gate is separate.
- Not in the pom.xml jwebmp profile or any BOM.

Proposed action: close as not planned, remove JWebMP/plugins/spectrum-plugin from .gitmodules and docs/jwebmp-plugin-pins.md, keep this comment as the historical record. If the board owner would rather hold retirement until #100/#265 clear their gate, move this to Unverified instead; it must not enter the supported set either way.
```

---

## #138 X-editable: Retired

**Wrapper.** `GedMarc/JWebMP-XEditable` @ `3d6155bdc879` (2024-02-04), submodule `JWebMP/plugins/xeditable`, Maven `com.jwebmp.plugins.forms:jwebmp-xeditable:2.0.0-SNAPSHOT`, parent `com.guicedee:dev-kit`, module `com.jwebmp.plugins.xeditable` (in `src/jre11/java`; requires `com.jwebmp.plugins.jqueryui`). Declared GPL-3.0. Bundles x-editable 1.5.1 under `jar-resources/bower_components` and its reference pool loads the **bootstrap3-editable** build (CSS+JS), with typeahead/wysihtml5 extras available. The reactor's Bootstrap plugin is `bootstrap ^5.3.8`. The bundled file uses `$.isFunction` (3), `$.isArray` (19) and `$.trim` (9), all removed in jQuery 4. Not in the profile/BOM.

**Upstream.** [`vitalets/x-editable`](https://github.com/vitalets/x-editable), MIT, not archived, 6,485 stars, 614 open issues.

- The README now opens with "Deprecation notice: This library is **deprecated** and will no longer receive any updates or support", added by the author himself in commit `ce55af4` on 2025-02-11 (the repo's last commit). A stale "Project Status: Actively maintained" line further down the README is left over from earlier text and contradicts it; the dated author commit is the stronger evidence.
- Last release tag 1.5.1 (`f32802f`), npm `x-editable` 1.5.1 published 2015-05-21; `develop` branch last commit `eb7f8d5` 2019-03-27.
- Forks exist (`haught/x-editable-bs4`, npm `x-editable-bs4` 1.5.6, last commit 2022-11-03, 12 stars) but are single-contributor and quiet; not proposed.

**Supported replacement.** No 1:1 plugin. Inline-edit behavior (edit, cancel, validation events) is built from the supported Angular Forms and Angular Material plugins, both in the `jwebmp` profile.

**Proposed ticket comment**

```
Maintenance audit (#327): Retired.

- Wrapper: GedMarc/JWebMP-XEditable@3d6155bdc879 (2024-02-04); pre-port APIs; bundles x-editable 1.5.1 and serves the bootstrap3-editable build. The reactor's bootstrap plugin pins Bootstrap ^5.3.8 and jquery ^4.0.0; the bundled file uses $.isFunction/$.isArray/$.trim (removed in jQuery 4).
- Upstream: vitalets/x-editable. On 2025-02-11 the author committed a README "Deprecation notice" (ce55af4): the library "is deprecated and will no longer receive any updates or support". Last release 1.5.1 (npm, 2015-05-21).
- Third-party forks (x-editable-bs4 1.5.6, 2022) are single-contributor and quiet, so none is proposed.
- Replacement: build inline editing with the Angular Forms and Angular Material plugins, which are in the pom.xml jwebmp profile. There is no 1:1 plugin.
- Not in the pom.xml jwebmp profile or any BOM.

Proposed action: close as not planned, remove JWebMP/plugins/xeditable from .gitmodules and docs/jwebmp-plugin-pins.md, keep this comment as the historical record. Nothing is proposed against vitalets/x-editable.
```

---

## #139 BlockUI: Retired (recommended, medium confidence)

**Wrapper.** `GedMarc/JWebMP-BlockUI` @ `1684eb3dd2e0` (2024-02-04), submodule `JWebMP/plugins/block-ui`, Maven `com.jwebmp.plugins.jquery:jwebmp-block-ui:2.0.0-SNAPSHOT`, parent `com.guicedee:dev-kit`, module `com.jwebmp.plugins.blockui` (in `src/jre11/java`). Bundles `jquery.blockUI.js` 2.70.0-2014.11.23 in `jar-resources`, referenced as version 2.70 through `BlockUIPageConfigurator`. The bundled file uses `$.isFunction` (1), `.bind(` (3), `.unbind(` (2). Not in the profile/BOM. Java side provides block/unblock/growl features and option beans only.

**Upstream.** [`malsup/blockui`](https://github.com/malsup/blockui), license shown as none by GitHub (file header says dual MIT/GPL), not archived, 1,680 stars, 88 open issues.

- Single `master` branch; last commit `316f6e5` 2014-11-24 ("version bump", v2.70). No GitHub releases. npm `blockui` 1.0.0 (2017) and `jquery-blockui` 2.7.0 (2019) are third-party repackagings (the latter from `coderlrv/blockui`), not the author's releases.
- 2026 contributor PRs for jQuery compatibility (#164 `$.isFunction`, #165 "Make BlockUI compatible with jQuery 4.x", #166 license links) were closed without merging or remain open (#165); no maintainer response was visible. The `GitHub pushed_at` of 2023-07 is not backed by a default-branch commit.
- jQuery 4 compatibility is therefore not available upstream, and the reactor pins `jquery ^4.0.0` (`jquery-migrate ^4.0.2` present; whether migrate covers these calls is unverified).

**Assessment.** This is the least clear-cut of the Retired set: there is no author statement, only twelve years without a release, ignored compatibility PRs and a concrete mismatch with the jQuery baseline. It is recommended as Retired rather than Unverified because the behavior the ticket tests (modal overlay that blocks and then releases) is covered by platform features (`<dialog>` modal / `inert` attribute) and the Angular overlay in the supported Angular Material plugin, and nothing here needs a jQuery library. Flip to Unverified if the owner prefers to wait for an upstream statement.

**Proposed ticket comment**

```
Maintenance audit (#327): Retired (recommended; medium confidence, owner to confirm).

- Wrapper: GedMarc/JWebMP-BlockUI@1684eb3dd2e0 (2024-02-04); pre-port APIs; bundles jquery.blockUI 2.70.0-2014.11.23, which uses $.isFunction/.bind/.unbind.
- Upstream: malsup/blockui. Only branch master, last commit 316f6e5 on 2014-11-24, no GitHub releases. Contributor PRs for jQuery 4 compatibility (#164, #165, #166 in 2026) were closed unmerged or are open, with no maintainer response. npm "blockui"/"jquery-blockui" are third-party repackagings.
- The reactor pins jquery ^4.0.0, so the upstream library cannot be admitted without a local fork.
- Replacement: the modal/overlay behavior can be provided by native <dialog> / the inert attribute or the Angular overlay in the supported Angular Material plugin (in the pom.xml jwebmp profile).
- Not in the pom.xml jwebmp profile or any BOM.

Proposed action: close as not planned, remove JWebMP/plugins/block-ui from .gitmodules and docs/jwebmp-plugin-pins.md. Flip to Unverified (not Maintained) if the owner wants to wait for an upstream statement. Nothing is proposed against malsup/blockui.
```

---

## #140 Counter Up: Retired

**Wrapper.** `GedMarc/JWebMP-CounterUp` @ `7a37f19d0fa3` (2024-02-04), submodule `JWebMP/plugins/counter-up`, Maven `com.jwebmp.plugins.jquery:jwebmp-jquery-counterup:2.0.0-SNAPSHOT`, parent `com.jwebmp:jwebmp-builder` (not in checkout), module `com.jwebmp.plugins.counterup`. Its entire Java surface is one `CounterUpPageConfigurator` (`@TsDependency("jquery.counterup", "^2.1.0")` + `@NgScript(node_modules/jquery.counterup/jquery.counterup.js)`); there are no components, options or tests. `pluginSourceUrl` points at `bfintal/Counter-Up`. Not in the profile/BOM.

**Upstream.**

- [`bfintal/Counter-Up`](https://github.com/bfintal/Counter-Up): **archived**, GPL-2.0, last commit `5899322` 2021-08-22 (README only), single release 1.0.0 (2013-11-26). Its README now begins "Please use Counter-Up2 instead".
- The artifact the wrapper actually installs, npm `jquery.counterup` 2.1.0 (2017-02-24), is published from [`ciromattia/jquery.counterup`](https://github.com/ciromattia/jquery.counterup), a fork of the above that is also **archived**, last commit `76e509f` 2022-01-13 "Add orpaned disclaimer", GPL-2.0, depends on `jquery >=1.5.0` and `waypoints >=3.0`.
- [`bfintal/Counter-Up2`](https://github.com/bfintal/Counter-Up2) (npm `counterup2` 2.0.2, 2021-08-21, MIT, zero dependencies, not archived, last default-branch commit `fde066f` 2021-08-21, `pushed_at` 2023-08-02, 19 open issues). It is a different API (no jQuery) and shows no maintenance after 2021, so it is listed as an option, not as "supported".

**Assessment.** Both the named upstream and the real npm artifact are archived/orphaned by their owners, and the wrapper adds no code of its own, so there is nothing to port. Retired is justified without relying on timestamps. The simple count-up animation also needs no supported replacement library: Angular/CSS or Counter-Up2 are open options for a future component.

**Proposed ticket comment**

```
Maintenance audit (#327): Retired.

- Wrapper: GedMarc/JWebMP-CounterUp@7a37f19d0fa3 (2024-02-04). It consists only of CounterUpPageConfigurator (TsDependency jquery.counterup ^2.1.0 and an NgScript); no components, options or tests.
- Upstream: bfintal/Counter-Up is archived; its README says "Please use Counter-Up2 instead". The npm artifact actually installed, jquery.counterup 2.1.0, comes from ciromattia/jquery.counterup, also archived (last commit 76e509f, 2022-01-13, "Add orpaned disclaimer"). Both GPL-2.0; requires jQuery and waypoints.
- Counter-Up2 (bfintal/Counter-Up2, npm counterup2 2.0.2, MIT, zero dependencies) is the author's successor but has no release or default-branch commit since 2021-08-21, so it is not proposed as a supported replacement.
- Not in the pom.xml jwebmp profile or any BOM.

Proposed action: close as not planned, remove JWebMP/plugins/counter-up from .gitmodules and docs/jwebmp-plugin-pins.md. A new count-up component, if wanted, should be a fresh design with its own gate (Angular/CSS based or Counter-Up2).
```

---

## #141 Dynamic Source Code Viewer: Retired (recommended)

**Wrapper.** `GedMarc/JWebMP-DynamicSourceCodeViewerPlugin` @ `da31061107cd` (2024-02-04), submodule `JWebMP/plugins/dynamic-source-code-viewer-plugin`, Maven `com.jwebmp.plugins.javascript:jwebmp-dynamic-source-code-viewer:2.0.0-SNAPSHOT`, parent `com.guicedee:dev-kit`, module `com.jwebmp.plugins.dynamicsourcecode` (in `src/jre11/java`). Declared GPL-3.0. It has no third-party upstream of its own: it is JWebMP-original glue (`DynamicSourceCode extends JQSourceCodePrettify`, a ~70-line jQuery script `DynamicSourceCodeLoad.js`, one unit test) over Google's code-prettify. Not in the profile/BOM.

Concrete findings:

- It depends on `com.jwebmp.plugins.javascript:jwebmp-source-prettify` and `requires com.jwebmp.plugins.google.sourceprettify` (also `com.guicedee.guicedservlets`). The reactor's `JWebMP/plugins/prettify` is `com.jwebmp.plugins:prettify` with module `com.jwebmp.plugins.prettify`; the old coordinate/module name used here do not exist in the reactor, so the dependency is unresolvable as pinned.
- The runtime fetches `srcUrl + name + ".java"` with `$.get` and then does `preDiv.html(data)` (unescaped) before `prettyPrint()`. The ticket's acceptance asks that a snippet be escaped; the current JS would render fetched markup as HTML.
- Its default theme path is `bower_components/google-code-prettify/bin/prettify.min.css`, an asset no longer shipped by the reactor's Prettify plugin, which now uses the npm `code-prettify ^0.1.0` loader.

**Upstream of the library it builds on.** [`google/code-prettify`](https://github.com/google/code-prettify) is **archived** (last commit `e006587` 2020-04-21 "docs: mark as archived"); its README states "This repository has been archived and is no longer maintained." npm `code-prettify` 0.1.0 dates from 2017-01-21. The JWebMP `prettify` plugin (in the `jwebmp` profile, own pin `e3757b1`, 2026-12-03) wraps this archived library; that is a separate gate decision outside this batch and is flagged here as a cross-batch finding.

**Supported replacement.** `JWebMP/plugins/prism` (in the `jwebmp` profile; `@TsDependency("prismjs", "^1.30.0")`; PrismJS/prism not archived, npm 1.30.0 on 2025-03-10, repository activity on 2026-12-08 is dependency-bot commits). A "load source from a URL and swap on click" feature, if still wanted, should be rebuilt on `prism` with escaped text, not carried over.

**Proposed ticket comment**

```
Maintenance audit (#327): Retired (recommended).

- Wrapper: GedMarc/JWebMP-DynamicSourceCodeViewerPlugin@da31061107cd (2024-02-04). JWebMP-original glue (DynamicSourceCode + a small jQuery script) over Google code-prettify; there is no separate upstream library to track.
- It requires com.jwebmp.plugins.google.sourceprettify / com.jwebmp.plugins.javascript:jwebmp-source-prettify, which do not exist in the reactor (the current plugin is com.jwebmp.plugins:prettify, module com.jwebmp.plugins.prettify), and it uses removed com.guicedee.guicedinjection/guicedservlets modules.
- The script fetches source via $.get and calls preDiv.html(data) without escaping, which conflicts with this ticket's "snippet is escaped" check.
- The library underneath, google/code-prettify, is archived by its owner (e006587, 2020-04-21: "no longer maintained").
- Replacement: the prism plugin (JWebMP/plugins/prism, prismjs ^1.30.0), which is in the pom.xml jwebmp profile.
- Not in the pom.xml jwebmp profile or any BOM.
- Cross-batch note: the prettify plugin that IS in the jwebmp profile wraps the same archived upstream (code-prettify ^0.1.0); worth a separate gate decision.

Proposed action: close as not planned, remove JWebMP/plugins/dynamic-source-code-viewer-plugin from .gitmodules and docs/jwebmp-plugin-pins.md. If dynamic source loading is still wanted, open a new design ticket against the prism plugin.
```

---

## Method and limits

- Local: `git submodule status`, wrapper `pom.xml`, `module-info.java`, `bower.json`, reference pools, bundled assets, and the `jwebmp` profile in `pom.xml` (read, not built).
- Upstream: `gh api` for repo metadata, commits, tags, releases, issues, PRs and READMEs; public npm registry JSON for versions and dates; unpkg for published package contents (`simplebar-angular@3.3.2`, `spectrum-colorpicker@1.8.1`). No personal data was sent.
- Not done: no Maven builds, no browser runs, no Java 25 / Vert.x execution. jQuery 4 incompatibility is judged from source inspection and upstream issue text, not from a run; `jquery-migrate` coverage is unverified. Wrapper behavior checks listed in each ticket were not exercised, because the audit is limited to the maintenance gate.
- Retired dispositions marked "recommended" need the board owner's confirmation before any card is archived or repository touched. Nothing is proposed against any upstream repository owned by another project.
