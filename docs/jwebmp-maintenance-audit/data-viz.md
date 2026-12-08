# JWebMP plugin maintenance audit: data and visualization batch

Audit date: 2026-12-09. Gate: [DevelopmentSuite#327](https://github.com/GuicedEE/DevelopmentSuite/issues/327), project 12 "JWebMP Plugin Porting to Vert.x".
Method: read-only. Issue text, local checkouts at the pinned SHAs, `gh api`, and the npm registry. No Maven build, no browser or Vert.x run, no GitHub writes. "Retired" below always means a **recommendation pending owner confirmation**, not an executed change.

## Summary

| Issue | Plugin | Disposition | One-line reason | Recommended next action |
| --- | --- | --- | --- | --- |
| [DevelopmentSuite#121](https://github.com/GuicedEE/DevelopmentSuite/issues/121) | D3 Reingold-Tilford Tree (`d3-reingold-telford-tree`) | **Retired (recommended)** | Bundled JS uses the D3 v3 API (`d3.layout.tree`, `d3.svg.diagonal`), removed in D3 v4; supported `d3` plugin ships D3 7.9.0. Wrapper last touched 2019-02-09, JDK 8/11-era descriptors. | Owner confirms; do not port. Use D3 7.x `d3.tree()` via the supported `d3` plugin if a tree is needed. |
| [DevelopmentSuite#122](https://github.com/GuicedEE/DevelopmentSuite/issues/122) | Ion Range Slider (`ion-range-slider`) | **Unverified** | Upstream is very active (2.6.1 on 2026-12-08) but the wrapper bundles 2.3.1 (2019), imports a moved `JQueryPageConfigurator` package and references non-existent skin CSS. No wrapper maintenance evidence. | Keep in triage. Owner decides: re-base on npm `ion-rangeslider@2.6.1` (then transfer + port) or retire in favour of `WaRange` (Web Awesome dual-thumb slider). |
| [DevelopmentSuite#123](https://github.com/GuicedEE/DevelopmentSuite/issues/123) | Image Map Heat Map (`jqimage-heat-map-plugin`) | **Unverified** (Blocked, correctly) | Hard dependency on the unqualified `jqgradient-linear-plugin` ([#145](https://github.com/GuicedEE/DevelopmentSuite/issues/145)); bundles an unversioned private fork of `maphilight`. | Leave Blocked and in triage. Revisit only after #145 has a disposition and the owner states whether the fork or upstream `maphilight` 1.5.0 is supported. |
| [DevelopmentSuite#124](https://github.com/GuicedEE/DevelopmentSuite/issues/124) | JQRuler (`jqruler-plugin`) | **Unverified** (lean Retire) | Wrapper last touched 2019-01-27 on `jwebmp-builder 0.0.0_0-SNAPSHOT` with module names absent from the tree; upstream RulersGuides.js dormant since 2017-10-10; reference-pool typo points at a missing file. | Keep in triage, do not schedule. Retire unless the owner names a supported upstream and a maintainer. |
| [DevelopmentSuite#125](https://github.com/GuicedEE/DevelopmentSuite/issues/125) | jQuery Vertical Timeline (`jquery-vertical-timeline`) | **Retired (recommended)** | Wraps MinnPost jQuery plugin 0.3.0 (upstream last push 2016-08-31) whose data layer is Tabletop.js, **archived upstream 2023-11-25**; its Underscore/Tabletop/Isotope/imagesloaded assets are not in the checkout. | Owner confirms; do not port. Timeline need is better served by #130 (if it passes) or native composition. |
| [DevelopmentSuite#129](https://github.com/GuicedEE/DevelopmentSuite/issues/129) | Radial Slider Gem (`radial-slider-gem-plugin`) | **Unverified** (lean Retire) | CodyHouse 2015 "gem" forked into the owner's SourceForge repo; bundles Snap.svg 0.4.1; Snap path in the reference pool does not match the bundled file. No supported replacement. | Keep in triage, do not schedule. Retire unless owner commits to maintaining the fork. |
| [DevelopmentSuite#130](https://github.com/GuicedEE/DevelopmentSuite/issues/130) | Vertical Timeline Gem (`vertical-timeline-gem-plugin`) | **Unverified** | CSS-only (no JS runtime to rot), but a private fork of a 2015 CodyHouse gem; no maintenance evidence beyond the 2024-02-04 bulk "version 2" commit. | Best candidate of the batch to keep. Needs a named owner and a JWebMP-org repo before any port work. |
| [JWebMP/DataTables-Bootstrap#2](https://github.com/JWebMP/DataTables-Bootstrap/issues/2) | DataTables Bootstrap (`data-tables-bootstrap`) | **Retired (recommended: consolidate into `JWebMP/DataTables`)** | Empty subclass plus a page configurator whose `@TsDependency` block is commented out. Supported `DataTable` has imported `datatables.net-bs5` and all `-bs5` extensions since 2024-06-29. Same logic as the DefaultTheme audit. | Owner confirms consolidation. First verify that the generated client actually installs the `-bs5` packages (gap found, see below). |
| [JWebMP/Moment#2](https://github.com/JWebMP/Moment/issues/2) | Moment (`moment`) | **Retired (recommended)** | Wrapper emits AngularJS `angular-moment` syntax (`am-time-ago`, `amParse`...) but declares only the `moment` npm package; `angular-moment` is archived, `ngx-moment` last release 2021-12-22. Moment.js itself is "legacy, maintenance mode". | Owner confirms. Replacement: Angular `DatePipe`/`Intl` for new code, or a direct `moment` npm dependency where a consumer truly needs it. |

Reactor and BOM status: **none of the nine is in the `jwebmp` profile of `pom.xml` or in `JWebMP/bom/pom.xml`.** The supported neighbours are `JWebMP/plugins/d3` and `JWebMP/plugins/datatables`. No supported module depends on any of the nine. The only in-tree consumers are `angular-ion-slider` (depends on `ion-range-slider`, itself unlisted) and the untracked `blur-admin-theme`/`sb2-admin-theme` (use Moment, also unlisted).

Common observations for the seven GedMarc-owned wrappers (#121-#125, #129, #130):
- Canonical owner today is the personal account `GedMarc` (all repos GPL-3.0 per GitHub, 0 stars, no releases, no CI directory). The `JWebMP` GitHub organization has **no existing repository** covering any of these plugins (checked `gh repo list JWebMP`), so the "reuse an existing canonical JWebMP repository" branch of each issue does not apply. A transfer would move GPL-3.0 code into an Apache-2.0 organization (`JWebMP/Moment` and `JWebMP/DataTables-Bootstrap` are Apache-2.0); relicensing is an owner decision.
- The 2024-02-04 "Updates for version 2" commits on #122, #123, #125, #129, #130 are a uniform bulk migration (same date, minutes apart across repos), not per-plugin maintenance evidence. The `src/main` code still uses the `ReferencePool` / bower-in-`jar-resources` model, not the `@TsDependency` / `@NgScript` npm model used by the supported plugins (for example `d3` declares `@TsDependency("d3","^7.9.0")`). None of the seven has a single `@TsDependency`.
- The #122/#123/#125/#129/#130 POMs inherit `com.guicedee:dev-kit:2.0.0-SNAPSHOT` with `<relativePath>../../../../../../</relativePath>`, which does not resolve to this repository (root artifact is `guiced.net:builder:2.7.0-SNAPSHOT`). #121 and #124 inherit `com.jwebmp:jwebmp-builder:0.0.0_0-SNAPSHOT`. These are build-alignment gaps, not proof of a build failure (no build was run).

---

## #121 D3 Reingold-Tilford Tree

**Disposition: Retired (recommended).**

Owner and pin
- Source: [GedMarc/JWebMP-D3ReingoldTelfordTree@1bccc62](https://github.com/GedMarc/JWebMP-D3ReingoldTelfordTree/tree/1bccc6287971aa3dc15725b1af44c5cfe0fb17ec), pinned at `JWebMP/plugins/d3-reingold-telford-tree` (`v0.11.7.4-77-g1bccc62`). Pin = default-branch tip, authored 2019-02-09 ("The Website API Brings out many things...."). Not archived, 0 issues, 0 releases (15 tags), GPL-3.0.
- No JWebMP-org repository exists for it.

What the wrapper actually is
- Module `com.jwebmp.plugins.d3.reingoldtilfordtree` (`src/jre11/java/module-info.java`) requires `java.validation`, `com.jwebmp.logmaster`, `com.jwebmp.guicedinjection`. No `module com.jwebmp.logmaster` or `com.jwebmp.guicedinjection` exists anywhere in this checkout; the current module is `com.guicedee.guicedinjection`.
- POM parent `com.jwebmp:jwebmp-builder:0.0.0_0-SNAPSHOT`; depends on artifact `jwebmp-d3` with a `${jwebmp.runtime.classifier}`; a `jdk8` profile with moditect. `src/test/java` is empty. No `@TsDependency`/`@NgScript`.
- Runtime asset is the owner's own jQuery shim `bower_components/jqd3/{reingold-tilford-tree,radial-reingold-tilford-tree}/*.js` (package `jqd3`, "version 1.0", GPL header, copyright 2015 GedMarc).

Upstream library
- D3: [d3/d3](https://github.com/d3/d3) latest `7.9.2` (npm, 2026-11-03); [d3/d3-hierarchy](https://github.com/d3/d3-hierarchy) `3.1.3`, pushed 2026-12-08. Maintained by Observable/Mike Bostock's project. The tree layout is `d3.tree()` in d3-hierarchy.
- The shim calls `d3.layout.tree()`, `d3.svg.diagonal()` and `d3.svg.diagonal.radial()` (reingoldTilfordTree.js lines 37-40; radialReingoldTilfordTree.js lines 36-42). Those namespaces are D3 v3 only. The supported `JWebMP/plugins/d3` (pin `f7433ce`, `pluginVersion = "7.9.0"`, `@TsDependency("d3","^7.9.0")`, `@NgScript("node_modules/d3/dist/d3.min.js")`) cannot run them. Its `D3Layout` reference points to `d3custom/d3.layout.js`, which does not exist in that checkout.

Reactor/BOM: not in the `jwebmp` profile or BOM. The d3 plugin it needs is.

Why Retired and not Unverified: the incompatibility is with the library API, not a timestamp. Making it work means rewriting the JS against d3-hierarchy 3.x and the Java layer against the Angular/TsDependency model, which is a new plugin, not a port. Caveat: the supported replacement is the D3 runtime plus the user's own `d3.tree()` code; there is no Java tree builder in `JWebMP/plugins/d3`. If a typed Java tree API is wanted, open it as new work against `JWebMP/D3`.

Proposed ticket comment:

> **D3 Reingold-Tilford Tree: Retired-recommendation (maintenance gate, #327), 2026-12-09**
> Read-only audit; no build or browser run. This is a recommendation for the owner to confirm, not an executed change.
> - Owner/pin: personal repo [GedMarc/JWebMP-D3ReingoldTelfordTree@1bccc62](https://github.com/GedMarc/JWebMP-D3ReingoldTelfordTree/tree/1bccc6287971aa3dc15725b1af44c5cfe0fb17ec), last commit 2019-02-09, GPL-3.0, no releases, no tests. No `JWebMP` org repo exists.
> - Runtime: the bundled `jqd3` shim calls `d3.layout.tree()` / `d3.svg.diagonal()`, which exist only in D3 v3. Current D3 is [7.9.2](https://www.npmjs.com/package/d3); the supported `JWebMP/plugins/d3` ships 7.9.0 and has no v3 layout file.
> - Java side: `module-info` requires `java.validation`, `com.jwebmp.logmaster`, `com.jwebmp.guicedinjection` (none present in the current tree); parent `jwebmp-builder:0.0.0_0-SNAPSHOT`.
> - Reactor/BOM: not enrolled.
> - Disposition: retire the wrapper; D3 itself remains supported through `JWebMP/plugins/d3`. If a Java tree API is wanted, treat it as a new component on D3 7.x `d3.tree()`.
> - Next: owner confirms, then record in #327/#76 and drop the pin. Not a claim that D3 or the layout algorithm is unmaintained.

---

## #122 Ion Range Slider

**Disposition: Unverified.** Upstream: Maintained. Wrapper: no maintenance evidence.

Owner and pin
- [GedMarc/JWebMP-Ion-Range-Slider@edc35a7](https://github.com/GedMarc/JWebMP-Ion-Range-Slider/tree/edc35a70c149fd83f7ffaa8b87cc43bd010206e5), commit 2024-02-04 "Updates for version 2". GPL-3.0, 0 issues, 0 releases (10 tags). Artifact `com.jwebmp.plugins.ion:jwebmp-ion-range-slider:2.0.0-SNAPSHOT`, module `com.jwebmp.plugins.ionrangeslider`.

Upstream
- [IonDen/ion.rangeSlider](https://github.com/IonDen/ion.rangeSlider), MIT, maintainer Denis Ineshin (npm `ion-rangeslider`). Description: "Works with jQuery 1.8 through 4.x".
- Commits: `2942bf1` Release 2.6.1 (2026-12-08), `892ac08` "a huge limit or value no longer freezes the slider", `a5ec334`, `8d980db`, `d898411` (2026-12-01). GitHub releases/tags: 2.4.0 (2026-08-30), 2.4.1, 2.4.2, 2.5.0 (2026-09-10), 2.6.0 (2026-10-18), 2.6.1. npm: 2.3.1 (2019-12-19) then 2.3.2 on 2026-08-24, i.e. roughly a 6.7-year gap before this burst. Active now; long-term commitment is not documented, and a revival after a long gap is not a support policy.

Wrapper vs upstream
- Bundles `bower_components/ionrangeslider` **2.3.1** (`.bower.json`). Current is 2.6.1. `pluginVersion = "2.1.7"` in the configurator is stale metadata.
- `IonRangeSliderReferencePool` references skin files `css/ion.rangeSlider.skinFlat.css`, `skinHTML5`, `skinModern`, `skinNice`, `skinSimple`, `skinDarkSimple`. The bundle contains only `css/ion.rangeSlider.css` and `.min.css`. The `IonRangeSliderTheme` skins would resolve to missing assets.
- `IonRangeSliderPageConfigurator` imports `com.jwebmp.core.plugins.jquery.JQueryPageConfigurator`; in the current tree the class is `com.jwebmp.plugins.jquery.JQueryPageConfigurator` (module `JWebMP/plugins/jquery`), and the wrapper POM depends only on `jwebmp-core`. Expect a compile failure against the current reactor (not built).
- Assets live in `jar-resources/bower_components`, not an npm `@TsDependency`/`@NgScript`. README is UTF-16 encoded (renders as garbage in tools that assume UTF-8).
- Three unit tests exist (125 lines total, not run). `JWebMP/plugins/angular-ion-slider` (separate pin, AngularJS-era) depends on this wrapper.

Reactor/BOM: not enrolled. Supported alternative in tree: `WaRange` in `JWebMP/plugins/webawesome` (`range` flag for dual-thumb, min/max, step, tooltip placement). It is a different component and look, not a drop-in, and its own qualification is a separate matter.

Why Unverified: upstream maintenance is concrete and strong, but the gate is on the plugin. The wrapper has none of its own (no commits since the bulk migration, no CI, stale bundle, broken skin refs, moved package). A qualifying port would be a re-base onto `ion-rangeslider@^2.6.1` as an npm dependency; that is a decision for the owner.

Proposed ticket comment:

> **Ion Range Slider: Unverified (maintenance gate, #327), 2026-12-09**
> Read-only audit; no build or browser run.
> - Upstream is maintained: [IonDen/ion.rangeSlider](https://github.com/IonDen/ion.rangeSlider) (MIT) shipped [2.6.1 on 2026-12-08](https://github.com/IonDen/ion.rangeSlider/commit/2942bf15ef2eb520e1dfa34c379f2163f2087728) after 2.4.0 to 2.6.0 since 2026-08-30. It had no release between 2.3.1 (2019-12-19) and 2.3.2 (2026-08-24), so there is no documented long-term support policy.
> - Wrapper: [GedMarc/JWebMP-Ion-Range-Slider@edc35a7](https://github.com/GedMarc/JWebMP-Ion-Range-Slider/tree/edc35a70c149fd83f7ffaa8b87cc43bd010206e5), personal repo, GPL-3.0, last commit 2024-02-04 (bulk "version 2" update), no CI/releases. It bundles 2.3.1; its skin CSS references do not exist in the bundle; it imports `com.jwebmp.core.plugins.jquery.JQueryPageConfigurator`, which now lives in `com.jwebmp.plugins.jquery`; POM parent `dev-kit` `relativePath` does not resolve here. It uses the old `ReferencePool`/bower model, not `@TsDependency`.
> - Reactor/BOM: not enrolled; no supported module depends on it (`angular-ion-slider` does, and is itself unlisted).
> - Alternative to evaluate: `WaRange` (dual-thumb `range`) in the supported webawesome plugin.
> - Next: keep in triage. Owner decides between (a) re-base on npm `ion-rangeslider@^2.6.1` with a JWebMP-org repo and a named maintainer, then port, or (b) retire in favour of `WaRange`. No Ready promotion until then.

---

## #123 Image Map Heat Map

**Disposition: Unverified. Blocked on the board, and the block is justified.**

Why Blocked
- Project item status is Blocked (project 12, workstream "Data and visualization"). The issue timeline shows `blocked_by_added` by GedMarc on 2026-12-06T11:51:12Z; the dependency API lists **[#145 "Port Linear Gradients to Vert.x"](https://github.com/GuicedEE/DevelopmentSuite/issues/145)** (open, Backlog, 0 comments) as the blocker. The reason is source-visible: `module-info.java` has `requires com.jwebmp.plugins.jqgradientlinear`, the POM depends on `com.jwebmp.plugins.jquery:jwebmp-linear-gradients`, and `JQImageMap`/`IJQImageMap` import `JQGradientsLinearFeature` for the legend. `JWebMP/plugins/jqgradient-linear-plugin` is not in the reactor.

Owner and pin
- [GedMarc/JWebMP-JQImageHeatMapPlugin@f8e6ffb](https://github.com/GedMarc/JWebMP-JQImageHeatMapPlugin/tree/f8e6ffb675dbb2cf74a729dbedddb654d3df3cc7), commit 2024-02-04 "Updates for version 2". GPL-3.0, 0 issues, 0 releases. Artifact `com.jwebmp.plugins.forms:jwebmp-image-map-heatmap:2.0.0-SNAPSHOT`, module `com.jwebmp.plugins.imagemap`. One test file.

Upstream
- The bundled `jquery.maphilight.js` is the owner's variation: bower package `jquery-image-heatmap`, source `git://git.code.sf.net/p/jwebswing/jquery-image-heatmap` at `b6c036bcc9`, described as "a variation on the ie8 compatible map hilight plugin with static click, drill down and custom per area options". It is not on npm.
- The ancestor [kemayo/maphilight](https://github.com/kemayo/maphilight) (MIT) is maintained: v1.5.0 on 2025-12-22 ("Clean out some more VML legacy code", `aad5bca`), commits to 2025-12-23. The bundled fork still carries the `has_VML` branch that upstream has just removed. Upstream's maintenance does not cover the fork's added drill-down/static-click features.

Reactor/BOM: not enrolled.

Why Unverified: no maintenance evidence for the fork or wrapper, a hard dependency on another unqualified plugin, and no statement of which code is supported. Upstream's health is real but applies to a different code base.

Proposed ticket comment:

> **Image Map Heat Map: Unverified, blocker confirmed (maintenance gate, #327), 2026-12-09**
> Read-only audit.
> - Blocked: correctly. `blocked_by` points at #145 (Linear Gradients); `module-info` has `requires com.jwebmp.plugins.jqgradientlinear` and the legend uses `JQGradientsLinearFeature`. #145 is still Backlog and unqualified.
> - Wrapper: [GedMarc/JWebMP-JQImageHeatMapPlugin@f8e6ffb](https://github.com/GedMarc/JWebMP-JQImageHeatMapPlugin/tree/f8e6ffb675dbb2cf74a729dbedddb654d3df3cc7), personal repo, GPL-3.0, last commit 2024-02-04 (bulk "version 2" update), no CI/releases; old bower/ReferencePool model.
> - Library: bundles a private fork (`jquery-image-heatmap`, SourceForge `b6c036bcc9`) of [kemayo/maphilight](https://github.com/kemayo/maphilight). Upstream is maintained (1.5.0, 2025-12-22) but dropped VML, which the fork still carries; upstream does not provide the fork's drill-down features.
> - Reactor/BOM: not enrolled.
> - Next: keep Blocked and in triage. Revisit after #145 has a disposition and the owner states whether the fork or upstream maphilight 1.5.0 is the supported base.

---

## #124 JQRuler

**Disposition: Unverified (lean Retire).**

Owner and pin
- [GedMarc/JWebMP-JQRulerPlugin@9d7615c](https://github.com/GedMarc/JWebMP-JQRulerPlugin/tree/9d7615c699b6611e6854cd5b6af0ff5bf2410c34), commit 2019-01-27 "module-info removal of import statements". GPL-3.0, 0 issues, 0 releases. Artifact `jwebmp-jqruler`, module `com.jwebmp.plugins.jqruler`.

Wrapper state
- Parent `com.jwebmp:jwebmp-builder:0.0.0_0-SNAPSHOT`; module requires `java.validation`, `com.jwebmp.logmaster`, `com.jwebmp.guicedinjection` (none exist in the current tree); no tests (`src/test` empty); `jre10`/`jre11` source sets.
- `JQRulerReferencePool.DragDrop` points to `javascript/jquery.ruler/Dragdrap.js` but the file is `Dragdrop.js` (typo, asset would not resolve). `Event` also lists a remote `raw.githubusercontent.com/mark-rolich/Event.js/master/Event.js` fallback.
- Behaviour to verify in the issue (resize updates scale) has no corresponding test or code path in the wrapper beyond the library.

Upstream
- Library: [mark-rolich/RulersGuides.js](https://github.com/mark-rolich/RulersGuides.js), MIT, last push **2017-10-10**, 9 open issues, no releases. Helpers [mark-rolich/Event.js](https://github.com/mark-rolich/Event.js) (license `NOASSERTION`, 2017-09-21) and [mark-rolich/Dragdrop.js](https://github.com/mark-rolich/Dragdrop.js) (`NOASSERTION`, 2013-08-15) are bundled with no clear license text in the shipped copies. Dormant, not archived, no support policy found. A missing recent commit is not by itself proof of abandonment, so this stays Unverified.
- Replacement: none in the supported set.

Reactor/BOM: not enrolled.

Proposed ticket comment:

> **JQRuler: Unverified, recommend Retire (maintenance gate, #327), 2026-12-09**
> Read-only audit; no build run.
> - Wrapper: [GedMarc/JWebMP-JQRulerPlugin@9d7615c](https://github.com/GedMarc/JWebMP-JQRulerPlugin/tree/9d7615c699b6611e6854cd5b6af0ff5bf2410c34), personal repo, GPL-3.0, last commit 2019-01-27, no tests/CI/releases. POM parent `jwebmp-builder:0.0.0_0-SNAPSHOT`; `module-info` requires `java.validation`, `com.jwebmp.logmaster`, `com.jwebmp.guicedinjection`, none present in the current tree.
> - Defect visible in source: `JQRulerReferencePool.DragDrop` references `Dragdrap.js` but the bundled file is `Dragdrop.js`.
> - Upstream: [mark-rolich/RulersGuides.js](https://github.com/mark-rolich/RulersGuides.js) (MIT) last pushed 2017-10-10; bundled helpers Event.js and Dragdrop.js report no license (`NOASSERTION`). Dormant, not archived; no support policy found, so not declared abandoned.
> - Reactor/BOM: not enrolled. No supported replacement.
> - Next: keep in triage, do not schedule. Retire unless the owner names a maintainer, a supported upstream, and clears the helper-script licensing.

---

## #125 jQuery Vertical Timeline

**Disposition: Retired (recommended).**

Owner and pin
- [GedMarc/JWebMP-JQueryVerticalTimeline@4be2717](https://github.com/GedMarc/JWebMP-JQueryVerticalTimeline/tree/4be271757a9940a05dd85b6b2c022e344d3b8f45), commit 2024-02-04. GPL-3.0, 2 open issues (both Snyk dependency PRs-as-issues from 2020: axios 0.19.2 and lodash 4.17.12, i.e. a vulnerable-dependency history), 0 releases. Artifact `jwebmp-jqui-vertical-timeline`, module `com.jwebmp.plugins.jqueryverticaltimeline`. Depends on `jwebmp-jquery-ui` (the supported `JWebMP/plugins/jquery-ui` has a different artifact name).

Upstream and dependencies
- Library: [MinnPost/jquery-vertical-timeline](https://github.com/MinnPost/jquery-vertical-timeline) **0.3.0**, last push 2016-08-31, 123 stars, not archived. Its wiring needs Underscore, Tabletop.js, Isotope and imagesloaded (and `moment` in the AMD branch).
- [jsoma/tabletop](https://github.com/jsoma/tabletop) is **archived** (2023-11-25). Tabletop reads Google Sheets via the legacy published-feed API.
- `JQUIVerticalTimelineReferencePool` references `bower_components/underscore`, `tabletopnew`, `isotope/jquery.isotope.js`, `imagesloaded` but the checkout's `jar-resources/bower_components` contains only `jquery-vertical-timeline`. Those assets rely on a bower install; Isotope v1 (`jquery.isotope.js`) is also superseded (current line is [metafizzy/isotope](https://github.com/metafizzy/isotope) 3.x, last push 2021-09-24).
- Wrapper tests: 2 (not run). No `@TsDependency`.

Reactor/BOM: not enrolled.

Replacement: none verified. #130 (CSS-only vertical timeline) is a lighter candidate but is itself Unverified; native Angular/CSS composition works without a wrapper.

Proposed ticket comment:

> **jQuery Vertical Timeline: Retired-recommendation (maintenance gate, #327), 2026-12-09**
> Read-only audit; recommendation for the owner to confirm, not an executed change.
> - Wrapper: [GedMarc/JWebMP-JQueryVerticalTimeline@4be2717](https://github.com/GedMarc/JWebMP-JQueryVerticalTimeline/tree/4be271757a9940a05dd85b6b2c022e344d3b8f45), personal repo, GPL-3.0, last commit 2024-02-04 (bulk update); the only open issues are 2020 Snyk dependency upgrades.
> - Upstream: [MinnPost/jquery-vertical-timeline](https://github.com/MinnPost/jquery-vertical-timeline) 0.3.0, last push 2016-08-31. It depends on [Tabletop.js, archived upstream 2023-11-25](https://github.com/jsoma/tabletop), plus Underscore, Isotope 1.x and imagesloaded. The reference pool points at `bower_components/{underscore,tabletopnew,isotope,imagesloaded}` which are not in the checkout.
> - Reactor/BOM: not enrolled.
> - Replacement: none supported yet; #130 (CSS-only vertical timeline) if it passes this gate, otherwise a native Angular/CSS timeline.
> - Next: owner confirms, then record in #327/#76 and drop the pin.

---

## #129 Radial Slider Gem

**Disposition: Unverified (lean Retire).**

Owner and pin
- [GedMarc/JWebMP-RadialSliderGemPlugin@a117e09](https://github.com/GedMarc/JWebMP-RadialSliderGemPlugin/tree/a117e09aa7e243679aae52ac5d49ab1295e28fed), commit 2024-02-04. GPL-3.0, 0 issues, 0 releases. Artifact `com.jwebmp.plugins.effects:jwebmp-radial-slider-gem:2.0.0-SNAPSHOT`, module `com.jwebmp.plugins.radialsvgslider`. One test file.

Upstream
- Bundled asset: bower package `radial-svg-slider-jwebswing` from the owner's SourceForge git (`f47b10e5dd`), itself "a little more genericized" from the CodyHouse "Radial SVG Slider" 2015 article/demo. No GitHub repo exists for the original (`codyhouse/radial-svg-slider` returns 404); [CodyHouse/codyhouse-framework](https://github.com/CodyHouse/codyhouse-framework) (MIT) was last pushed 2023-07-10. No maintainer or support policy for this slider.
- Animation dependency: Snap.svg **0.4.1** bundled (`js/snap.svg-min.js`). [adobe-webplatform/Snap.svg](https://github.com/adobe-webplatform/Snap.svg) (Apache-2.0) was pushed 2026-10-22; npm `snapsvg` latest is `0.5.1` (2017-02-06). Upstream is alive but sparse; no support policy found.
- Source defect: `SnapSVGReferencePool` points to `bower_components/Snap.svg/dist/snap.svg.js`, but the Snap file in the checkout is `bower_components/radial-svg-slider-jwebswing/js/snap.svg-min.js`; the asset path would not resolve.
- Note on the "behaviour to verify" (value changes, min/max boundaries): this is an image-carousel style "slider", not a numeric value slider, so the acceptance text does not match what the component does. Flag for whoever re-scopes it.

Reactor/BOM: not enrolled. Replacement: none.

Proposed ticket comment:

> **Radial Slider Gem: Unverified, recommend Retire (maintenance gate, #327), 2026-12-09**
> Read-only audit; no build or browser run.
> - Wrapper: [GedMarc/JWebMP-RadialSliderGemPlugin@a117e09](https://github.com/GedMarc/JWebMP-RadialSliderGemPlugin/tree/a117e09aa7e243679aae52ac5d49ab1295e28fed), personal repo, GPL-3.0, last commit 2024-02-04 (bulk update), no CI/releases.
> - Library: a private fork (`radial-svg-slider-jwebswing`, SourceForge `f47b10e5dd`) of the CodyHouse 2015 Radial SVG Slider demo; no upstream GitHub repo or maintainer. It bundles Snap.svg 0.4.1; upstream [Snap.svg](https://github.com/adobe-webplatform/Snap.svg) latest npm is 0.5.1 (2017), repo pushed 2026-10-22.
> - Source defect: `SnapSVGReferencePool` references `bower_components/Snap.svg/dist/snap.svg.js`, not the bundled `js/snap.svg-min.js`.
> - Scope mismatch: the component is an image carousel with a radial transition, so "value changes and minimum and maximum boundaries" does not describe it.
> - Reactor/BOM: not enrolled. No supported replacement.
> - Next: keep in triage, do not schedule. Retire unless the owner commits to maintaining the fork under the JWebMP org.

---

## #130 Vertical Timeline Gem

**Disposition: Unverified.** Best candidate of this batch to keep.

Owner and pin
- [GedMarc/JWebMP-VerticalTimelineGemPlugin@48d546e](https://github.com/GedMarc/JWebMP-VerticalTimelineGemPlugin/tree/48d546ef428bacbbc9113bd2887d4a20f9fd4cd5), commit 2024-02-04. GPL-3.0, 0 issues, 0 releases. Artifact `com.jwebmp.plugins.effects:jwebmp-vertical-timeline-css:2.0.0-SNAPSHOT`, module `com.jwebmp.plugins.verticaltimeline`. One test file. Java classes model blocks, content, options (`VerticalTimeline`, `VerticalTimelineBlock`, `VerticalTimelineContent`...).

Upstream
- Asset: `vertical-timeline-jwebswing` from the owner's SourceForge git (`7990aae530`), "a responsive vertical timeline from codyhouse.co/gem/vertical-timeline that doesn't work with id's but classes". Pure CSS (`css/style.css`, `style.min.css`, three SVG icons), no JS library in the runtime, so there is no third-party runtime to go out of date. Origin: [codyhouse/vertical-timeline](https://github.com/codyhouse/vertical-timeline), not archived, last push 2020-03-13 (README update `e49f2c5`). Dormant upstream, but the shipped asset is the owner's fork, so upstream activity is not the relevant maintenance signal.
- The bundled demo `index.html` loads Google Fonts over `http://`; it is demo content only and is not referenced by the reference pool (verify when qualifying).

Reactor/BOM: not enrolled.

Proposed ticket comment:

> **Vertical Timeline Gem: Unverified (maintenance gate, #327), 2026-12-09**
> Read-only audit; no build or browser run.
> - Wrapper: [GedMarc/JWebMP-VerticalTimelineGemPlugin@48d546e](https://github.com/GedMarc/JWebMP-VerticalTimelineGemPlugin/tree/48d546ef428bacbbc9113bd2887d4a20f9fd4cd5), personal repo, GPL-3.0, last commit 2024-02-04 (bulk "version 2" update), no CI/releases. POM parent `dev-kit` `relativePath` does not resolve here; uses the old ReferencePool/bower model.
> - Library: CSS-only fork (`vertical-timeline-jwebswing`, SourceForge `7990aae530`) of the [CodyHouse gem](https://github.com/codyhouse/vertical-timeline) (last push 2020-03-13). No JavaScript dependency, so low runtime-rot risk, but there is no external maintainer: whoever ports it owns the CSS.
> - Reactor/BOM: not enrolled.
> - Next: keep in triage. If the owner wants it, name a maintainer, move it to a JWebMP-org repo, and re-submit with a deterministic fixture (ordered blocks, empty timeline).

---

## JWebMP/DataTables-Bootstrap#2 Port DataTables Bootstrap

**Disposition: Retired (recommended: consolidate into the supported `JWebMP/DataTables` module).** The same logic as the [DefaultTheme audit](https://github.com/JWebMP/DataTables-DefaultTheme/issues/1) applies, and more strongly.

Owner and pin
- Canonical owner is already the JWebMP org: [JWebMP/DataTables-Bootstrap@3877b02](https://github.com/JWebMP/DataTables-Bootstrap/tree/3877b022e78d83ab73c1a923bb5121d25b2deb33), 2024-12-17 "Licensing update to ASL2" (the default-branch tip). Apache-2.0, 2 open issues (includes the port ticket; the other was not inspected), 0 tags, 0 releases, no `.github` directory. Previous real change: `922866e` 2024-06-29 "Updates for angular typescripting, and configurations".
- `com.jwebmp.plugins:data-tables-bootstrap:2.0.0-SNAPSHOT`, parent `com.jwebmp:parent:2.0.0-SNAPSHOT` (supported `datatables` uses parent `2.0.3-SNAPSHOT`), BOM imports still use `com.guicedee` coordinates (supported module moved to `guiced.net` on 2026-11-28, `f7f9606`).

What the wrapper does
- `DataTableBootstrap<T,J> extends DataTable<T,J>` only forwards two constructors. `DataTablesBootstrapPageConfigurator.configure()` returns the page unchanged. The `@TsDependency("datatables.net-bs5", ...)` and `@NgScript/@NgStyleSheet` lines are inside a `/* ... */` block (lines 75-123 of the file), so they are **inactive**. `pluginVersion = "1.10.22"` and `pluginLastUpdatedDate = "2021/09/05"` are stale catalogue metadata.

Does supported `JWebMP/plugins/datatables` already declare Bootstrap styling?
- Yes, in the component, not in the configurator. `DataTable.java` carries `@NgImportReference` for `datatables.net-bs5` (the core `DataTable` import) and for `datatables.net-{autofill,buttons,colreorder,fixedcolumns,fixedheader,responsive,rowgroup,rowreorder,scroller,searchbuilder,searchpanes,select,staterestore}-bs5`. First introduced 2024-06-29 (`5847cd2`, same period as the wrapper's last functional commit). `DataTableThemes` also lists `Bootstrap` and `Bootstrap4` (legacy 1.x-style file names).
- **Gap found (needs a build to confirm):** `DataTablePageConfigurator` declares `@TsDependency` only for `datatables.net`, `datatables.net-dt`, `jszip`, `pdfmake` (all `^2.3.8`/`^3.10.1`/`^0.3.7`). A repo-wide search finds `datatables.net-bs5` in an active `@TsDependency` nowhere; the only place it appeared is the wrapper's commented-out block. So the generated client may import `-bs5` packages it never installs. This is a gap on the supported module, independent of the wrapper, and the strongest argument for doing the consolidation check rather than just deleting the pin. The audit did not generate a client, so this is source-based and unproven.
- Upstream versions: [DataTables/DataTablesSrc](https://github.com/DataTables/DataTablesSrc) (MIT) is actively maintained (commits 2026-12-05 to 2026-12-07, e.g. `2ca6128` Ajax-processing fix, `0af343f` XSS fix). npm `datatables.net-bs5` is `3.1.6` (2026-11-24); 2.3.8 on 2026-04-27 is the supported module's baseline; the wrapper uses `*`.

Reactor/BOM: wrapper not enrolled; `JWebMP/plugins/datatables` is.

Why Retired: the wrapper adds no behaviour or dependency and the base module has carried Bootstrap 5 imports for two years. This is not a claim that Bootstrap-styled DataTables is unsupported; it is a claim that it belongs in `JWebMP/DataTables`. Marc Magon (`GedMarc`) is the active maintainer of both.

Proposed ticket comment:

> **DataTables Bootstrap: Retired-recommendation (maintenance gate, #327), 2026-12-09**
> Read-only audit; no Maven build, client generation, or browser run. Same conclusion as [DataTables-DefaultTheme#1](https://github.com/JWebMP/DataTables-DefaultTheme/issues/1): consolidate into the supported module rather than port a second artifact. This is a recommendation for the JWebMP owner to confirm, not an executed change.
> - Owner/pin: already JWebMP, [DataTables-Bootstrap@3877b02](https://github.com/JWebMP/DataTables-Bootstrap/tree/3877b022e78d83ab73c1a923bb5121d25b2deb33) (2024-12-17 licence change; last functional commit 2024-06-29), Apache-2.0, no releases/tags/CI, parent `2.0.0-SNAPSHOT`, old `com.guicedee` BOM coordinates.
> - Wrapper content: `DataTableBootstrap` only forwards constructors; `DataTablesBootstrapPageConfigurator` returns the page unchanged and its `@TsDependency(datatables.net-bs5 ...)`/`@NgScript` block is commented out (`/* ... */`).
> - Supported module already does this: [`DataTable.java`](https://github.com/JWebMP/DataTables/blob/f2a325ec35d0c8733b638c18893e4484f4989fe4/src/main/java/com/jwebmp/plugins/datatable/DataTable.java#L39-L59) imports `datatables.net-bs5` and the 13 `-bs5` extension packages (since `5847cd2`, 2024-06-29). `DataTableThemes` lists Bootstrap/Bootstrap4.
> - Gap to check before retiring: `DataTablePageConfigurator` declares `@TsDependency` only for `datatables.net`, `datatables.net-dt`, `jszip`, `pdfmake`; no active `@TsDependency` for any `-bs5` package exists anywhere in the tree. Verify the generated `package.json` installs them; if not, record the gap on `JWebMP/DataTables` and fix it there.
> - Upstream: [DataTablesSrc](https://github.com/DataTables/DataTablesSrc) is actively maintained (e.g. [2026-12-07 Ajax fix](https://github.com/DataTables/DataTablesSrc/commit/2ca612877fe9a92fabfe733688eab5a3fa3a2e4d)); `datatables.net-bs5` is at 3.1.6 vs the supported module's `^2.3.8` baseline.
> - Reactor/BOM: wrapper not enrolled; `JWebMP/plugins/datatables` is.
> - Next: owner confirms consolidation; run one deterministic fixture on the supported module alone (small table, Bootstrap styling, sort and a no-match filter), then record the outcome in #327/#76 and retire only this wrapper.

---

## JWebMP/Moment#2 Port Moment

**Disposition: Retired (recommended).**

Owner and pin
- Canonical owner is the JWebMP org: [JWebMP/Moment@136ba2b](https://github.com/JWebMP/Moment/tree/136ba2bc946faa5d61f8c7107105b63460e1bb90), 2025-06-22 "Updates for reactivity" (default-branch tip; repo pushed 2025-11-16). Apache-2.0, 2 open issues, 15 tags, 0 releases, no `.github` directory. Recent history: `b9ce21e` 2024-12-20, `9a1b8b5` 2024-12-17 licence, `65656d9` 2024-09-02. Parent `com.jwebmp:parent:2.0.0-SNAPSHOT`, `com.guicedee` BOM coordinates (not migrated to `guiced.net`).
- Module `com.jwebmp.plugins.moment`, artifact `com.jwebmp.plugins:moment:2.0.0-SNAPSHOT`. Depends on `jwebmp-core` and `typescript-client`.

What the wrapper emits
- `Moment` extends `Div` and renders the attribute `am-time-ago="<date> | amParse : 'YYYY-MM-DD HH:mm:ss' | ..."`; `MomentFilters` is `amParse, amFromUnix, amUtc, amUtcOffset, amLocal, amTimezone, amDateFormat...`. `ComponentInformation.url` is [urish/angular-moment](https://github.com/urish/angular-moment), the **AngularJS** directive library, **archived** (last push 2020-06-15, npm `angular-moment` 1.3.0 from 2018-09-04). The Moment-for-Angular successor [urish/ngx-moment](https://github.com/urish/ngx-moment) uses *pipes* (`{{ x | amTimeAgo }}`), not directives; it was last released 6.0.2 on 2021-12-22 (peer dependency only `moment`) and its last commit is 2022-11-16, with no support policy found.
- The configurator declares only `@TsDependency("moment","^2.30.1")`. Neither `angular-moment` nor `ngx-moment` is declared, so the `am-*` attributes have no consumer in an Angular 21 client. The only test file contains empty test methods (`testAddCalendarFilter` etc.).
- The pins doc already treats AngularJS-only wrappers as excluded (`docs/jwebmp-plugin-pins.md`, e.g. Angular-Auto-Expand, AngularJS, TextAngular).

Upstream library
- [moment/moment](https://github.com/moment/moment): OpenJS Foundation project. README banner: "Moment.js is a legacy project, now in **maintenance mode**. New features are not being accepted." Still releasing: 2.30.1 (npm 2023-12-27), 2.31.0 on **2026-09-15** (`15b45d4`, includes a security merge from a fork), bugfix commits `c2a703a` and `dc248fe` on 2026-10-08. Maintainers include Matt Johnson-Pint and Ulises Gascon. So the library is supported for fixes but upstream itself discourages new use.
- The wrapper's pin (`^2.30.1`) is compatible with 2.31.0.

Reactor/BOM: not enrolled. No supported module depends on `com.jwebmp.plugins:moment`. In-tree users are only the untracked `blur-admin-theme` and `sb2-admin-theme` checkouts. The supported `fullcalendar` plugin takes its moment support from `@fullcalendar/moment-timezone` directly and needs no wrapper.

Why Retired: the wrapper's rendering contract targets an archived AngularJS library; the library it nominally wraps is in maintenance mode; Java 25/Vert.x has nothing to add to the formatting. Caveat: the recommendation is about the wrapper. It does not say Moment.js has a vulnerability or is abandoned.

Replacement: for display, Angular's built-in `DatePipe` / `Intl.DateTimeFormat` / `Intl.RelativeTimeFormat` or server-side `java.time`; for consumers that genuinely need Moment, add `@TsDependency("moment","^2.31.0")` in the consumer (as `fullcalendar` does) rather than a wrapper component.

Proposed ticket comment:

> **Moment: Retired-recommendation (maintenance gate, #327), 2026-12-09**
> Read-only audit; no build, client generation, or browser run. Recommendation for the JWebMP owner to confirm, not an executed change.
> - Owner/pin: JWebMP, [Moment@136ba2b](https://github.com/JWebMP/Moment/tree/136ba2bc946faa5d61f8c7107105b63460e1bb90) (2025-06-22), Apache-2.0, no releases/CI, parent `2.0.0-SNAPSHOT`, old `com.guicedee` BOM coordinates.
> - What it renders: `Moment` emits AngularJS `angular-moment` syntax (`am-time-ago`, `amParse`, `amUtc`, ...). [urish/angular-moment](https://github.com/urish/angular-moment) is archived (2020-06-15). The Angular successor [ngx-moment](https://github.com/urish/ngx-moment) uses pipes, last released 6.0.2 on 2021-12-22, and is not declared by the wrapper; only `@TsDependency("moment","^2.30.1")` is. Nothing in an Angular 21 client consumes the `am-*` attributes. The unit test file contains empty methods.
> - Library: [moment/moment](https://github.com/moment/moment) (OpenJS) is a [legacy project in maintenance mode](https://github.com/moment/moment#readme), "new features are not being accepted"; it still ships fixes: 2.31.0 on 2026-09-15, bugfixes 2026-10-08.
> - Reactor/BOM: not enrolled; no supported module depends on it (only the untracked blur-admin and sb2-admin themes do; fullcalendar uses `@fullcalendar/moment-timezone` directly).
> - Replacement: Angular `DatePipe`/`Intl` (or `java.time` server-side); where Moment is required, declare `@TsDependency("moment","^2.31.0")` in the consumer.
> - Next: owner confirms, then record the disposition in #327/#76 and retire the owned wrapper, preserving history. This is not a claim that Moment.js itself is vulnerable or abandoned.

---

## Notes and limits

- Version evidence queried 2026-12-09 from the npm registry (`moment`, `ion-rangeslider`, `maphilight`, `snapsvg`, `d3`, `d3-hierarchy`, `datatables.net-*`, `ngx-moment`, `angular-moment`) and `gh api` for the GitHub repos named above. No personal data was sent.
- Nothing was built or run: statements like "will not compile" or "would not resolve" are source-reading conclusions (imports, descriptors, file listings), not build results. JDK/Maven versions and reproducible commands for the issue evidence standard remain outstanding for any plugin later admitted.
- Board status read from project 12: #123 Blocked (blocked-by #145); #121, #122, #124, #125, #129, #130, DataTables-Bootstrap#2 and Moment#2 are Backlog. Priorities on the board: #122 and Moment#2 are P1, the rest P2. A Retired outcome for Moment#2 would drop its P1 status; the owner should be aware before reprioritising.
- No upstream repository owned by another project was archived or disparaged; statements about Tabletop.js, angular-moment, and Moment.js's maintenance mode quote the upstream's own state.
