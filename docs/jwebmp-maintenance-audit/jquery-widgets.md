# JWebMP plugin maintenance audit: jQuery widget batch

Audit for DevelopmentSuite [#327](https://github.com/GuicedEE/DevelopmentSuite/issues/327) (Project 12). Batch: #126, #127, #128, #131, #132, #133, #134. Audit date 2026-12-09. Read-only: no GitHub or git state was changed and no build was run. "Does not compile" statements below come from reading source against the current checkout, not from a Maven run.

## Summary

| Issue | Plugin | Disposition | Reason (one line) | Recommended next action |
| --- | --- | --- | --- | --- |
| [#126](https://github.com/GuicedEE/DevelopmentSuite/issues/126) | JQX Widgets (`jqxwidgets-plugin`) | **Retired (recommended; needs owner sign-off)** | Wrapper bundles a 2017-2018 copy (4.5.4/4.6.4) of proprietary jQWidgets, including widgets the Community licence excludes; upstream is now v27.2.x. Licence-incompatible with an Apache-2.0 reactor. | Close as not planned after owner confirms no commercial redistribution right; point to AG Grid / AG Charts / Chart.js / FullCalendar plugins. Do not touch upstream. |
| [#127](https://github.com/GuicedEE/DevelopmentSuite/issues/127) | jsTree (`jstree-plugin`) | **Unverified** | Upstream maintainer (vakata) is reachable but has no commit or release since 2024-09-03 (3.3.17), and jQuery 4 support is only an open PR (#2821). | Keep in triage. Re-check when #2821 or a jQuery 4 release lands. |
| [#128](https://github.com/GuicedEE/DevelopmentSuite/issues/128) | Leaflet (`leaflet`) | **Maintained (upstream); wrapper needs a full port** | Leaflet pushes daily (2026-12-07), 2.0.0-beta.6 on 2026-12-03, BSD-2-Clause. Wrapper bundles 1.7.1 (2020) vs 1.9.4 stable. | Admit. Move to Ready for porting, pin the library through npm `leaflet@^1.9.4`, decide on 2.0 separately. |
| [#131](https://github.com/GuicedEE/DevelopmentSuite/issues/131) | jQuery UI Layout (`jq-layout`) | **Maintained (via the maintained jQuery 4 fork `GedMarc/layout`)** | Original `allpro/layout` is frozen (2018). The fork, co-maintained with the original author, shipped 2.0.1 on 2026-11-08 for jQuery 4 / jQuery UI 1.14, dual MIT or GPL-3.0+. | Admit. Port the wrapper to consume npm `layout-jquery3@^2.0.1`. Settle the fork's canonical owner (JWebMP org) and the Migrate conflict first. |
| [#132](https://github.com/GuicedEE/DevelopmentSuite/issues/132) | Metro Tiles (`jqmetro-plugin`) | **Retired (recommended; needs owner sign-off)** | MetroJS 0.9.77 is the only release (2015-03-02), no support policy, code uses `.live()` (removed in jQuery 1.9), no drop-in replacement for jQuery 4. | Close as not planned. If tiles are wanted, raise a new plugin request (see notes). |
| [#133](https://github.com/GuicedEE/DevelopmentSuite/issues/133) | jQuery UI Themes Nestable (`jquery-uithemes-nestable-plugin`) | **Unverified (leaning Retire)** | JWebMP-authored derivative of 2013 jQuery UI 1.10.2 ThemeRoller CSS prefixed per theme. No upstream artifact, no generator, no maintainer evidence. | Keep in triage. Ask the owner whether per-theme scoping is still wanted; if not, retire. |
| [#134](https://github.com/GuicedEE/DevelopmentSuite/issues/134) | jQuery UI Themes (`jquery-uithemes-plugin`) | **Retired (recommended; superseded by `jquery-ui`)** | The supported `jquery-ui` plugin already depends on npm `jquery-ui@^1.14.2`, which ships all 25 ThemeRoller themes. Wrapper bundles 1.12.1 (2016). | Close as not planned. Optionally file one enhancement on JWebMP/JQueryUI for named-theme selection. |

None of the seven modules is in the `jwebmp` profile of `pom.xml` or in `JWebMP/bom/pom.xml` (searched by artifact ID and plugin directory). Only `docs/jwebmp-plugin-pins.md` and `.gitmodules` reference them.

## Findings common to all seven wrappers

These apply to every candidate and are the reason none is a drop-in admit:

- **Frozen wrapper history.** Every pinned repo has its last commit `2024-02-04` ("Updates for version 2", pushed 2024-02-04, 0 open issues, 0 releases). All are under `GedMarc/*`, not `JWebMP/*`. Pinned SHAs match `docs/jwebmp-plugin-pins.md` and `git log -1` in each checkout. There is no JWebMP-org repository for any of them (searched `gh repo list JWebMP` for jqx, tree, leaflet, layout, metro, theme, jquery; only `JWebMP/JQuery` and `JWebMP/JQueryUI` exist).
- **Does not match the supported build model.** The supported plugins (`jquery`, `jquery-ui`, `aggrid`) use parent `com.jwebmp:parent:2.0.3-SNAPSHOT`, `modelVersion 4.1.0`, groupId `com.jwebmp.plugins`, and load libraries through `@TsDependency` / `@NgScript` / `@NgStyleSheet` from npm. The seven wrappers use parent `com.guicedee:dev-kit:2.0.0-SNAPSHOT` (`jqxwidgets-plugin`: `com.guicedee:versioner`), groupIds such as `com.jwebmp.plugins.jquery` and `com.jwebmp.plugins.forms`, a `src/jre11/java/module-info.java` layout, committed `bower_components` copies under `jar-resources`, and `JavascriptReference` / `CSSReference` page-configurator wiring.
- **Imports that no longer resolve in the checkout** (read from source, not compiled):
  - `com.jwebmp.core.plugins.jquery.JQueryPageConfigurator` (jq-layout, leaflet, jstree): the class now lives at `JWebMP/plugins/jquery/.../com/jwebmp/plugins/jquery/JQueryPageConfigurator.java` and nothing named so exists under `core` or `client`.
  - `com.guicedee.guicedinjection.interfaces.IGuiceScanModuleInclusions` / `IGuiceScanModuleExclusions` (all seven): the current interfaces are `com.guicedee.client.services.config.IGuiceScanModule*` (see `aggrid/.../AgGridInclusionsModule.java`); no `guicedinjection/interfaces` package exists under `GuicedEE`.
  - `com.jwebmp.core.base.angular.AngularPageConfigurator` (jstree): no such class in the checkout.
  - `requires com.guicedee.guicedservlets` (jstree module-info): `JWebMP/core` has this commented out.
- **Licence mismatch in the wrapper repos.** Each wrapper repo declares GPL-3.0 (GitHub licence API and `LICENSE` file) while `bower.json` says MIT, and the supported plugins are Apache-2.0 (`JWebMP/JQueryUI` is `Apache-2.0`). A port would need the owner to relicense or to state the licence explicitly. The `README.md` files in all seven are UTF-16 and contain only a few lines.
- **Metadata is stale.** `@PluginInformation` blocks say 2017/2018 for last-updated and `plugin*Url` still point at `GedMarc/JWebSwing-*` (the pre-rename repos). Cosmetic, but note for the catalogue.
- **jQuery baseline.** The supported `jquery` plugin is jQuery 4.0.0 plus jQuery Migrate 4.0.2 (README, `@TsDependency`), and `jquery-ui` is 1.14.2. npm `jquery` is now 4.1.0 (2026-11-17). Any jQuery plugin here must be proven against jQuery 4, which removed many long-deprecated utilities (`$.isFunction`, `$.isArray`, `$.trim`, etc.; Migrate 4 restores some with warnings). Confirm at qualification time.

---

## #126 JQX Widgets: Retired (recommended)

**Wrapper.** [GedMarc/JWebMP-JQXWidgetsPlugin@36db1dd](https://github.com/GedMarc/JWebMP-JQXWidgetsPlugin/commit/36db1dd619754e2388844e5e286e4441f96530e0), 2024-02-04, GPL-3.0, ~598 main Java files, 9 test files. Maven `com.jwebmp.plugins:jwebmp-jqx-widgets`, parent `com.guicedee:versioner:2.0.0-SNAPSHOT`, JPMS `com.jwebmp.plugins.jqxwidgets` (requires `com.jwebmp.core.angular`, `easingeffects`, `globalize.cultures`).

**Bundled library.** `bower.json` pins `jqwidgets ^4.3.0`; `.bower.json` resolves 4.6.4 from `jqwidgets/jQWidgets`. The bundled `jqxcore.js` header reads `jQWidgets v4.5.4 (2017-June)` and the folder includes `EULA.pdf`. It also contains `jqxgrid.js`, `jqxchart.js`, `jqxscheduler.js`, `jqxeditor.js` and `jqxkanban.js`.

**Upstream.** Owner is the commercial vendor jQWidgets (`jqwidgets/jQWidgets`, repo not archived). Evidence it is maintained: commit `8b47c7d` "jQWidgets 27.2.0" on 2026-11-01, release tags v25.0.0 (2026-01-02) and v26.0.0 (2026-07-09), npm `jqwidgets-scripts` and `jqwidgets-framework` at 27.2.1 (2026-11-10). So the upstream product is alive; the bundled copy is about nine years and 23 major versions behind.

**Licence.** The GitHub licence API returns no SPDX licence; npm and the file header say `https://www.jqwidgets.com/license/`. That page (fetched 2026-12-09) states a Community License that excludes jqxGrid, jqxTreeGrid, jqxPivotGrid, jqxScheduler, jqxDataTable, jqxChart, jqxGantt, jqxEditor and jqxKanban, forbids redistribution without attribution, and sells a Developer ($399-499) / Team ($1499) commercial licence. The wrapper repo and any Maven artifact built from it republish those excluded widgets under GPL-3.0 / MIT metadata. That is not licence-compatible with distributing from the Apache-2.0 reactor unless the project owner holds a commercial redistribution licence, which no repo file shows.

**Runtime.** Not buildable as pinned (see common findings). No Java 25 / Vert.x evidence.

**Replacement.** Functional overlap exists in plugins already in the reactor: grid/data table, `aggrid` (AG Grid Community); charts, `agcharts` and `chartjs`; scheduler, `fullcalendar`. There is no supported replacement for the jqx editor or kanban widgets.

**Disposition: Retired (recommended).** Reasons: (1) licence incompatibility, (2) bundled version far behind with no JWebMP maintenance evidence, (3) overlapping supported plugins. Owner sign-off needed because a project-owner commercial licence would change (1). Do not describe the upstream product as abandoned; it is not.

**Ready-to-paste ticket comment:**

> Maintenance gate (#327) result for jQX Widgets: **Retired (recommended, pending owner confirmation of licensing)**.
>
> - Wrapper: GedMarc/JWebMP-JQXWidgetsPlugin@36db1dd (last commit 2024-02-04, GPL-3.0, no releases). It does not build against the current reactor: parent `com.guicedee:versioner:2.0.0-SNAPSHOT`, old `com.guicedee.guicedinjection.interfaces.*` scan interfaces, bower_components copy.
> - Bundled library: jQWidgets 4.6.4 (bundled `jqxcore.js` header says 4.5.4, 2017). Upstream jqwidgets/jQWidgets is actively maintained (27.2.0 commit 2026-11-01, npm jqwidgets-scripts 27.2.1 on 2026-11-10), so this is not a statement about upstream health.
> - Licence: jQWidgets is proprietary (https://www.jqwidgets.com/license/). The Community licence excludes jqxGrid, jqxChart, jqxScheduler, jqxEditor, jqxKanban and others, and requires attribution; commercial licences are sold per developer. The wrapper repo redistributes those widgets (jqxgrid.js, jqxchart.js, jqxscheduler.js, jqxeditor.js, jqxkanban.js are in jar-resources) under GPL-3.0/MIT metadata. That is incompatible with publishing from the Apache-2.0 reactor unless the owner holds a commercial redistribution licence.
> - Supported alternatives in the reactor: aggrid, agcharts, chartjs, fullcalendar.
>
> Proposed: close as not planned and remove the supported-catalogue entry; keep history. If the owner does hold a commercial licence and wants jQWidgets back, re-open as a new, scoped request with the licence terms recorded. No changes were made to the upstream repo.

---

## #127 jsTree: Unverified

**Wrapper.** [GedMarc/JWebMP-JSTreePlugin@f0b6eba](https://github.com/GedMarc/JWebMP-JSTreePlugin/commit/f0b6eba6bc3aa8512a73828ef541a7096f3ee833), 2024-02-04, GPL-3.0. Maven `com.jwebmp.plugins.jquery:jwebmp-jstree`, JPMS `com.jwebmp.plugins.jstree`, 73 files; includes Angular directive providers for `onchanged` and `onselected`. `@PluginInformation` says 3.3.10 and 2018/05/13. Source imports `AngularPageConfigurator` and `com.jwebmp.core.plugins.jquery.JQueryPageConfigurator`, neither of which exists in the checkout.

**Bundled library.** jstree 3.3.10 via bower (`vakata/jstree`), MIT (`LICENSE-MIT`). Upstream latest is 3.3.17.

**Upstream.** `vakata/jstree`, MIT, not archived, 5,176 stars, 15 open issues, `peerDependency jquery ^3.5.0`.
- Last commit `6256df0` "3.3.17" on 2024-09-03; releases 3.3.15 (2023-02-19), 3.3.16 (2023-09-19), 3.3.17 (2024-09-03). Zero commits since 2024-09-04.
- The maintainer is still engaged: on 2026-11-19 he answered issue [#2820](https://github.com/vakata/jstree/issues/2820) saying nothing serious blocks jQuery 4 and that PRs are welcome; PR [#2821](https://github.com/vakata/jstree/pull/2821) "Support jQuery 4" was opened the same day and is still open.
- Counter-signal: in issue [#2816](https://github.com/vakata/jstree/issues/2816) a user wrote that the project is "very dead, the author hasn't been around for two years" (2026-02-11); a third-party ESM port exists (`@tacman1123/jstree-esm`, not evaluated and not endorsed here).
- `jstree.js` 3.3.10 uses `$.isFunction` (16 sites) and `$.isArray` (36 sites), which jQuery 4 removed; it would run only through Migrate 4.0.2 until #2821 ships.

**Runtime.** Pinned wrapper does not compile (see common findings). Library on the supported jQuery 4 baseline is unproven.

**Disposition: Unverified.** There is a responsive maintainer and an open fix path for jQuery 4, but no release or commit for about 15 months and no support policy. That is not proof of abandonment, but it is not concrete maintenance evidence either. Stays in triage outside the supported set. Do not archive or disparage vakata/jstree.

**Re-check triggers:** merge of vakata/jstree#2821, a 3.3.18+ release, or a maintainer statement on support.

**Ready-to-paste ticket comment:**

> Maintenance gate (#327) result for jsTree: **Unverified (stays in triage)**.
>
> - Wrapper: GedMarc/JWebMP-JSTreePlugin@f0b6eba (2024-02-04, GPL-3.0). Bundles jstree 3.3.10; upstream latest is 3.3.17. Does not match the current reactor (old guice scan interfaces, `com.jwebmp.core.plugins.jquery.JQueryPageConfigurator` and `AngularPageConfigurator` no longer exist).
> - Upstream: vakata/jstree (MIT). Last commit and release 3.3.17 on 2024-09-03; peer dependency is jQuery ^3.5. The maintainer replied on 2026-11-19 in vakata/jstree#2820 that jQuery 4 support needs no major work and welcomes PRs; PR #2821 "Support jQuery 4" is open and unmerged. Users in #2816 describe the project as inactive. jstree 3.3.x uses `$.isFunction`/`$.isArray`, which jQuery 4 removed (Migrate 4.0.2 may mask this).
> - The supported `jquery` plugin is jQuery 4.0.0 + Migrate 4.0.2, so compatibility is unproven.
>
> A missing recent commit is not proof of abandonment, so this is not retired. No concrete maintenance evidence yet, so it is not admitted. Re-evaluate when vakata/jstree#2821 merges or a release newer than 3.3.17 appears. No work to start before then.

---

## #128 Leaflet: Maintained (upstream), wrapper needs a full port

**Wrapper.** [GedMarc/JWebMP-Leaflet@a47f51f](https://github.com/GedMarc/JWebMP-Leaflet/commit/a47f51ffee3f7699fc61f5ffe426b5dd0222d146), 2024-02-04, GPL-3.0. Maven `com.jwebmp.plugins.forms:jwebmp-leafletjs` (the group is wrong for a map plugin), JPMS `com.jwebmp.plugins.leaflet`, 34 files, `PluginStatus.BaseCompleted`. It wires `bower_components/leaflet/dist/leaflet.js` and `.css` through `LeafletReferencePool`. Wrapper does not need jQuery (Leaflet has no jQuery dependency), but it still imports `JQueryPageConfigurator` from the old core package.

**Bundled library.** Leaflet 1.7.1 (npm publish 2020-09-03), via bower `leaflet ^1.0.3`.

**Upstream.** `Leaflet/Leaflet`, BSD-2-Clause, not archived, 46,049 stars.
- Commits on 2026-12-07 (e.g. `d1ba354`, `f402816`, `605d6c1`), 100+ commits since 2026-09-01.
- Releases: v2.0.0-beta.3 to beta.6 between 2026-11-10 and 2026-12-03 (beta.6 notes list 20+ bug fixes); stable `1.9.4` (2023-05-18, npm `latest`); npm tags `alpha`/`beta` = 2.0.0.
- Contributors: mourner (4,022 commits), IvanSanchez, others; issues updated on 2026-12-08.
- Support policy for 1.x versus 2.x was not found in the repo (`SECURITY.md` fetch failed); treat 1.9.4 as the stable line and 2.0 as pre-release.

**Runtime.** The pinned wrapper does not compile as-is (see common findings). On the library side, 1.9.4 is a plain-script library that fits the Angular `@NgScript` / `@NgStyleSheet` pattern. 2.0 betas are ESM-oriented; do not adopt before a stable 2.0 without a separate check.

**Licence.** BSD-2-Clause for the library is compatible. The wrapper repo's GPL-3.0 needs the licence clean-up noted above.

**Disposition: Maintained.** Upstream evidence is strong. Wrapper maintenance evidence is nil (last commit 2024-02-04), so the work is a re-port, not a qualification of existing code. Compatibility evidence is still required separately per #327.

**Ready-to-paste ticket comment:**

> Maintenance gate (#327) result for Leaflet: **Maintained (upstream)**; wrapper needs a full port.
>
> - Upstream: Leaflet/Leaflet (BSD-2-Clause), commits through 2026-12-07 (d1ba354), v2.0.0-beta.6 released 2026-12-03, stable 1.9.4 (npm `latest`, 2023-05-18). Leaflet itself has no jQuery dependency.
> - Wrapper: GedMarc/JWebMP-Leaflet@a47f51f (2024-02-04, GPL-3.0, groupId `com.jwebmp.plugins.forms:jwebmp-leafletjs`). Bundles Leaflet 1.7.1 via bower; upstream stable is 1.9.4. It uses the old `JavascriptReference`/bower_components wiring and old guice scan interfaces, and imports `com.jwebmp.core.plugins.jquery.JQueryPageConfigurator`, which no longer exists. Not in the `jwebmp` profile or the JWebMP BOM.
> - Proposed target: port to the supported pattern used by `aggrid` / `jquery-ui` (`@TsDependency leaflet ^1.9.4` + `@NgStyleSheet`), parent `com.jwebmp:parent`, groupId `com.jwebmp.plugins`. Track Leaflet 2.0 separately after it reaches a stable release.
>
> Compatibility evidence (offline marker and viewport fixture on Java 25/Vert.x) is still required before admitting it to the reactor. Cleared to move to Ready for the port. Licence of the wrapper repo (GPL-3.0 vs the Apache-2.0 reactor) needs an owner decision at transfer.

---

## #131 jQuery UI Layout: Maintained (via the maintained jQuery 4 fork)

**Wrapper.** [GedMarc/JWebMP-JQLayoutPlugin@a3ee7aa](https://github.com/GedMarc/JWebMP-JQLayoutPlugin/commit/a3ee7aa2da4aa179a0096fb52748f9db2d7ab576), 2024-02-04, GPL-3.0. Maven `com.jwebmp.plugins.jquery:jwebmp-jqui-layout`, JPMS `com.jwebmp.plugins.jqlayout`, 54 files; `@PluginInformation` still says 1.6.3 / 2017/03/04. Depends on `jwebmp-jquery-ui` (artifact name now `com.jwebmp.plugins:jquery-ui`) and `requires com.jwebmp.plugins.jqueryui`, which still exists as a module.

**Bundled library.** `bower.json` pins `jquery-layout-latest-1-5` from `git://git.code.sf.net/p/jwebswing/jquery-ui-layout-jw` (a JWebMP SourceForge fork; the SourceForge git URL now answers 301). Version numbers disagree across files: `.bower.json` 1.5.14, `bower.json` 1.5.1, file header "jquery.layout 1.8.5 2020-08-22". The bundled code references `$.browser` in two places, which is relevant to jQuery 4.

**Upstream chain.**
- Original `allpro/layout` (Kevin Dalman): last release v1.4.3 (2014-09-07), last commit 2018-09-22 plus a 2016 README edit; 17 open issues; issue #23 "project dead?" (2018, again 2020). Licence file: dual GPL / MIT. This is frozen, not archived.
- Maintained fork `GedMarc/layout`, npm `layout-jquery3`: `package.json` lists **Kevin Dalman and Marc Magon** as maintainers. Releases 1.9.1 and 2.0.0 on 2026-07-23, **2.0.1 on 2026-11-08** (`9dc40c7`, npm publish 2026-11-08T07:42Z); 11 commits since 2026-06-01. 2.0.0 is a modernisation for jQuery 4.x (jQuery 3 and Migrate dropped), jQuery UI 1.14.x as optional peer, TypeScript declarations, deterministic build, 22 runtime tests and 19 jsdom demo checks stated in the 2.0.1 notes (visual browser validation noted as outstanding). npm peer dependencies `jquery >=4.0.0 <5`, `jquery-ui >=1.14.0 <2`; licence `MIT OR GPL-3.0-or-later`.

**Caveats the port must settle.**
1. The fork's repo is under the personal account `GedMarc/layout` and is itself a GitHub fork of `allpro/layout`. Canonical owner for the library should be decided (the issue asks for a JWebMP-org wrapper repo; the library repo can stay where it is, but name it in the pin table).
2. The 2.0 release says jQuery Migrate "is not required or supported", while the supported `jquery` plugin always loads Migrate 4.0.2 globally. Needs a compatibility check, not an assumption.
3. The `layout-jquery3` package name is misleading for a jQuery 4 build; version-pin with `^2.0.1`.
4. Choose the MIT arm of the dual licence for the Apache-2.0 reactor and record it.
5. 1.x API names removed in 2.0 (`browserZoom`, `slideOffscreen`, `pseudoClose`, cookie state APIs) need checking against the wrapper's options classes (`JQLayoutOptions` etc.).

**Disposition: Maintained.** Concrete evidence: active releases, co-maintainer is the original author, tests and TypeScript types. The wrapper needs re-pointing from the bower copy to the npm package. Compatibility with the Vert.x-served page (pane sizing, collapse, resize) remains to be shown.

**Ready-to-paste ticket comment:**

> Maintenance gate (#327) result for jQuery UI Layout: **Maintained**, via the maintained jQuery 4 fork.
>
> - Original `allpro/layout` is frozen (v1.4.3, 2014; last commit 2018). The maintained line is GedMarc/layout, npm `layout-jquery3`, whose package.json lists Kevin Dalman (original author) and Marc Magon as maintainers. 2.0.0 released 2026-07-23, 2.0.1 on 2026-11-08 (9dc40c7): requires jQuery 4.x, jQuery UI 1.14.x optional peer, TypeScript types, tests; licence `MIT OR GPL-3.0-or-later`.
> - Wrapper: GedMarc/JWebMP-JQLayoutPlugin@a3ee7aa (2024-02-04, GPL-3.0). Bundles a 1.5.x/1.8.5-era copy from a SourceForge fork through bower, and it does not build against the current reactor (old guice scan interfaces, missing `com.jwebmp.core.plugins.jquery.JQueryPageConfigurator`). Not in the `jwebmp` profile or BOM. Depends on the supported `jquery-ui` plugin (1.14.2).
> - Open points before porting: canonical owner/URL for the library repo; layout 2.0 states jQuery Migrate is not supported whereas the `jquery` plugin loads Migrate 4.0.2 globally; verify the wrapper options against the 2.0 removed options; pick the MIT licence arm.
>
> Cleared to move to Ready for the port (target: npm `layout-jquery3@^2.0.1`). Compatibility evidence on a Vert.x-served page is still required separately.

---

## #132 Metro Tiles: Retired (recommended)

**Wrapper.** [GedMarc/JWebMP-JQMetroPlugin@c6f022d](https://github.com/GedMarc/JWebMP-JQMetroPlugin/commit/c6f022d1eb89252af676bc16de5d8bad327d27bc), 2024-02-04, GPL-3.0. Maven `com.jwebmp.plugins.jquery:jwebmp-metro-tiles`, JPMS `com.jwebmp.plugins.metrojs`, 51 files, depends on `jwebmp-jquery-ui`.

**Bundled library.** MetroJS 0.9.77 (`drewgreenwell/MetroJS`) via bower.

**Upstream.** `drewgreenwell/MetroJS`: last commit `349ab82` on 2015-03-02, tags 0.9.6 and 0.9.77, no GitHub releases, 0 open issues (issues enabled), 10 forks, no licence file (the MIT text sits in the source header). npm `metrojs` has the single version 0.9.77 (2015-03-02) and no licence field. The author's page (`drewgreenwell.com/projects/metrojs`) still answers 200 and describes it as "early in the development phase" supporting IE7+. No support policy or maintainer statement was found. The library's appBar code calls `$(...).live(...)` (`MetroJs.js` lines 2535-2536), removed in jQuery 1.9, so it is already incompatible with any jQuery newer than 1.8 on that path, never mind jQuery 4.

**Why not just "unverified".** The decision rests on more than the missing commit: single release in 2015, no support policy, removed-API usage, no licence file, and a design language (IE7-era Windows Phone tiles) that predates every supported browser baseline. That is concrete evidence the library is unsupported, but the owner may disagree because they may want tiles.

**Replacement.** No drop-in replacement exists in the reactor. A different, actively maintained Metro-style library exists, `olton/Metro-UI-CSS` (MIT, v5.1.20 on 2025-10-22, pushed 2026-02-01), but it is a separate CSS/JS framework and not a substitute for MetroJS APIs; adopting it would be a new plugin request outside this gate.

**Disposition: Retired (recommended, pending owner sign-off).** Not an upstream-owned repo issue: do not archive or comment on `drewgreenwell/MetroJS`.

**Ready-to-paste ticket comment:**

> Maintenance gate (#327) result for Metro Tiles: **Retired (recommended, pending owner sign-off)**.
>
> - Wrapper: GedMarc/JWebMP-JQMetroPlugin@c6f022d (2024-02-04, GPL-3.0, no releases). Does not build against the current reactor (old guice scan interfaces, bower_components).
> - Library: MetroJS 0.9.77 (drewgreenwell/MetroJS). Single release 2015-03-02 (npm `metrojs` has only this version, no licence field; the MIT text is only in the file header). No support policy or maintainer statement found; project page describes it as early development targeting IE7+. The appBar code uses `.live()` (removed in jQuery 1.9), so it cannot work on the supported jQuery 4 + Migrate 4.0.2 baseline without patching.
> - No supported replacement with the same API. (A different, active library, olton/Metro-UI-CSS, exists; adopting it would be a new plugin request, not a port of this one.)
>
> Proposed: close as not planned, remove the supported-catalogue entry, keep history. This is a statement about the unmaintained JWebMP wrapper and its pinned library version; no action was taken on the upstream repo.

---

## #133 jQuery UI Themes (Nestable): Unverified (leaning Retire)

**Wrapper.** [GedMarc/JWebMP-JQueryUIThemesNestablePlugin@cb82974](https://github.com/GedMarc/JWebMP-JQueryUIThemesNestablePlugin/commit/cb82974d09857dfa5f331af3ca8bee9f764ff16a), 2024-02-04, GPL-3.0. Maven `com.jwebmp.plugins.jquery:jwebmp-jqui-themes-nestable`, JPMS `com.jwebmp.plugins.jqueryui.themes.nestable`, 42 files, depends on `jwebmp-jquery-ui`. `bower.json` has its only dependency commented out.

**What it actually is.** There is no upstream library. The CSS in `jar-resources/css/theming/ui_*_theme.css` is jQuery UI **1.10.2 (2013-03-14)** ThemeRoller output with every selector prefixed by a per-theme class (for example `.uiblacktie .ui-helper-hidden`), so several themes can coexist on one page. Its fallback CDN reference is 1.11.4. There is no generator script in the repo, and the 1.10.2 CSS predates widgets that the supported `jquery-ui` 1.14.2 ships (checkboxradio, controlgroup, selectmenu, tooltip changes), so those would be unstyled. The Java classes (`BlackTieThemeNestable` etc.) extend `com.jwebmp.core.htmlbuilder.css.themes.Theme`, which still exists in `JWebMP/client`.

**Upstream of the base themes.** jQuery UI is maintained (see #134), but upstream does not publish a nestable variant, so there is nothing to track.

**Evidence gaps.** No evidence the scoped CSS has been regenerated since 2013, no maintainer statement, and no way to reproduce it from upstream themes in the repo. A missing commit alone would not justify retirement, which is why this is Unverified rather than Retired.

**Disposition: Unverified (leaning Retire).** Cheapest path to a decision is a single owner question: is multiple themes per page still a requirement? If yes, the work is a new generator against jQuery UI 1.14.2 theme CSS (outside a port). If no, retire.

**Ready-to-paste ticket comment:**

> Maintenance gate (#327) result for jQuery UI Themes (Nestable): **Unverified (leaning Retire)**.
>
> - Wrapper: GedMarc/JWebMP-JQueryUIThemesNestablePlugin@cb82974 (2024-02-04, GPL-3.0). Not an upstream library: the bundled `css/theming/ui_*_theme.css` files are jQuery UI **1.10.2 (2013)** ThemeRoller CSS with each theme's selectors prefixed (`.uiblacktie ...`) so multiple themes can share a page. No generator is in the repo, and the CSS predates widgets in the supported jquery-ui 1.14.2 (checkboxradio, controlgroup, selectmenu).
> - jQuery UI itself is maintained (1.14.2, 2026-01-29), but upstream has no nestable-theme variant, so there is no upstream to track and no maintenance evidence for this derivative.
> - Not in the `jwebmp` profile or BOM.
>
> Question for the owner: is "multiple jQuery UI themes on one page" still required? If not, retire (the single-theme case is covered by `jquery-ui`, see #134). If yes, that needs a new scoped-CSS generator against 1.14.2 theme CSS, which is a new task rather than a port. Stays in triage outside the supported set until answered.

---

## #134 jQuery UI Themes: Retired (recommended; superseded by `jquery-ui`)

**Wrapper.** [GedMarc/JWebMP-JQueryUIThemesPlugin@d0c7cbe](https://github.com/GedMarc/JWebMP-JQueryUIThemesPlugin/commit/d0c7cbe4003deb8dbbaf414566851c8407e816c9), 2024-02-04, GPL-3.0. Maven `com.jwebmp.plugins.jquery:jwebmp-jqui-themes`, JPMS `com.jwebmp.plugins.jqueryui.themes`, 45 files, 27 Java classes in `com.jwebmp.plugins.jqui.themes` (`BaseTheme`, `BlackTieTheme`, `CupertinoTheme`, ... each a `Theme` subclass adding `CSSReference`s to `bower_components/jquery-ui/themes/<name>/...` with a Google CDN fallback at **1.12.1**).

**Bundled library.** jquery-ui 1.12.1 via bower from `components/jqueryui`, a shim repo whose last commit is 2016-09-16.

**Supported replacement.** `JWebMP/plugins/jquery-ui` (in the `jwebmp` profile and `JWebMP/bom`) is `@PluginInformation` 1.14.2, `@TsDependency("jquery-ui", "^1.14.2")` and `@NgStyleSheet("jquery-ui/dist/themes/base/jquery-ui.css")`. Its repo `JWebMP/JQueryUI` is Apache-2.0, last commit 2026-11-29. Upstream `jquery/jquery-ui` (not archived) has release 1.14.2 on 2026-01-29 (blog post "jQuery UI 1.14.2 released"), commits through 2026-09-13 and `1.14.3-pre` in `package.json`, five named maintainers, and a `SECURITY.md` stating that the latest released version is supported and gets patches. The npm tarball for `jquery-ui@1.14.2` ships `dist/themes/` for **25 themes** (base, black-tie, blitzer, cupertino, dark-hive, dot-luv, eggplant, excite-bike, flick, hot-sneaks, humanity, le-frog, mint-choc, overcast, pepper-grinder, redmond, smoothness, south-street, start, sunny, swanky-purse, trontastic, ui-darkness, ui-lightness, vader; checked through the jsDelivr package listing), i.e. every theme the legacy wrapper has, in the current 1.14 CSS. The supported `jquery-ui` module already carries `JQUIThemeBlocks` (the `ui-*` class enum).

**Gap to be honest about.** `jquery-ui` hard-codes the `base` stylesheet; it has no Java API to select a named theme (the old `Theme` subclasses). Assets are covered, selection API is not. That is a small enhancement to `JWebMP/JQueryUI` (for example a theme-selector that swaps the `@NgStyleSheet` path), not a reason to port a wrapper built on 1.12.1.

**Disposition: Retired (recommended, superseded).** Requires owner confirmation because the named-theme Java classes disappear.

**Ready-to-paste ticket comment:**

> Maintenance gate (#327) result for jQuery UI Themes: **Retired (recommended, superseded by the supported `jquery-ui` plugin)**.
>
> - Wrapper: GedMarc/JWebMP-JQueryUIThemesPlugin@d0c7cbe (2024-02-04, GPL-3.0). Bundles jQuery UI 1.12.1 (2016) from the `components/jqueryui` bower shim (last commit 2016-09-16), with a Google CDN fallback at 1.12.1. Does not build against the current reactor (old guice scan interfaces, bower_components).
> - Replacement: `JWebMP/plugins/jquery-ui` is already in the `jwebmp` profile and BOM, targets jQuery UI 1.14.2 (`@TsDependency jquery-ui ^1.14.2`) and loads `jquery-ui/dist/themes/base/jquery-ui.css`. The npm `jquery-ui@1.14.2` package ships all 25 ThemeRoller themes under `dist/themes/` (base, black-tie, ... vader). Upstream jquery/jquery-ui is maintained: 1.14.2 released 2026-01-29, commits through 2026-09, SECURITY.md supports the latest release.
> - Gap: `jquery-ui` hard-codes the base theme and has no Java API to choose a named theme. If wanted, track a small enhancement on JWebMP/JQueryUI (theme selector that changes the `@NgStyleSheet` path), rather than porting this 1.12.1 wrapper.
>
> Proposed: close as not planned, remove the supported-catalogue entry, keep history. See #133 for the nestable variant.

---

## Notes and limits of this audit

- GitHub numbers (commits, releases, issue counts, dates) were read via `gh api` on 2026-12-09; npm registry data via the public registry; jQWidgets licence text fetched from `https://www.jqwidgets.com/license/`. Statements that code "does not compile" are source reading only.
- The `jquery-ui` theme list came from the jsDelivr package file listing for `jquery-ui@1.14.2`, not from unpacking the tarball.
- The unusual feature of this batch is #131: the only Maintained plugin whose healthy upstream is a fork owned by the same maintainer, with the original author listed. Confirm the fork's canonical home before porting.
- A Leaflet upstream support policy for 1.x versus 2.x was not located; `SECURITY.md` could not be decoded. Treat the 1.x policy as unknown.
- Not checked: Maven Central coordinates for previously published releases of these seven artifacts (the "published plugin set" reconciliation row in #327 is separate).
