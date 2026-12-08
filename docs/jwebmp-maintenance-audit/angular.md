# JWebMP plugin maintenance audit: Angular batch

Audit date: 2026-12-09. Parent: DevelopmentSuite #327 (Project 12). Scope: #84, #85, #86, #88, #89, #90, #93, #94, #96, #97.
Method: read-only. Local checkouts under `JWebMP/plugins/`, `pom.xml` (`jwebmp` profile), `JWebMP/bom/pom.xml`, `docs/jwebmp-plugin-pins.md`, plus `gh api` / npm registry queries. Nothing was built, posted, closed, moved or archived.

## Summary

| Issue | Plugin | Disposition | Reason | Recommended next action |
| --- | --- | --- | --- | --- |
| #84 | Angular Animated Change | Retired | AngularJS 1.x directive (upstream peers `angular ~1.3`, last commit 2015); wrapper does not compile against current core | Close as not planned, archive card and `GedMarc/JWebMP-Angular-Animated-Change`, move pin to the retired table |
| #85 | Angular Auto Focus | Retired | AngularJS `$parse`/`$watch` directive modelled on AngularJS Material `mdAutofocus` (archived, EOL); wrapper does not compile | Same as #84; use native/CDK focus handling |
| #86 | Angular File Upload | Unverified | Only candidate on the current stack (Angular HttpClient + Vert.x), but weak maintenance evidence and the POM does not resolve in the reactor | Keep in triage; owner to confirm support and fix coordinates, then re-gate |
| #88 | Angular Ion Slider | Retired | AngularJS directive (`kashban/ionRangeSlider-Angular-Directive`, last commit 2017) plus AngularJS `jwebmp-angular-route`; the underlying ion.rangeSlider library itself is healthy | Close as not planned, archive; new Angular-native slider work (Material slider) is a separate ticket |
| #89 | Angular Pretty Checkboxes | Retired | AngularJS-only (`itslenny/angular-pretty-checkable`, last commit 2015); superseded by `MatCheckbox` in the maintained AngularMaterial module | Close as not planned, archive, point to AngularMaterial |
| #90 | Angular Progress Button Styles | Retired | AngularJS-only (`akveo/angular-progress-button-styles`, npm dep `angular ~1.x`, last commit 2016) | Close as not planned, archive; use AngularMaterial buttons and progress |
| #93 | Angular Scroll Position | Retired | AngularJS directive using `scope.$apply` and jQuery window scroll; nominal upstream `oblador/angular-scroll` last released 2017 | Close as not planned, archive; use Angular CDK scrolling |
| #94 | Angular Slim Scroll | Retired | AngularJS `ui.slimscroll` module (npm `angular ^1.5.0`) on jQuery slimScroll (last commit 2021); sibling `ng-slim-scroll` already retired for this reason | Close as not planned, archive; use CSS scrollbar styling or CDK scrolling |
| #96 | Angular Track Width | Retired | AngularJS directive from a StackOverflow AngularJS answer, jQuery resize plus `scope.$apply` | Close as not planned, archive; use CDK `BreakpointObserver` |
| #97 | Angular Zoom-in Animation | Retired | AngularJS directive using `$timeout` / `$rootScope` plus animate.css classes | Close as not planned, archive; use Angular animation or CSS |

Counts: 9 Retired, 1 Unverified, 0 Maintained. None of the ten is in the `jwebmp` profile of `pom.xml` or in `JWebMP/bom/pom.xml` (grep of both for all ten artifact names returned nothing), and no other pom in the checkout depends on any of them. The only Angular plugins in the profile are `angular-maven-plugin`, `angular`, `angular-forms`, `angular-graphql` and `angular-material`.

## Findings common to the nine AngularJS-era wrappers (#84, #85, #88, #89, #90, #93, #94, #96, #97)

Local evidence, identical in structure across all nine:

- Every checkout's last commit is `Updates for version 2` dated 2024-02-04 (SHAs in the per-plugin sections). Before that, 2022-06-07 and 2022-04-10. GitHub `pushedAt` equals 2024-02-04 for all of them. They are not archived, and none has a release, tag on GitHub (`latestRelease` is none) or license metadata on the repo (a `LICENSE` file exists in each checkout).
- The runtime payload is an AngularJS 1.x directive or module: JavaScript registered with `JW_APP_NAME.directive(...)` or `angular.module(...)`, using `$scope`, `$timeout`, `$rootScope`, `scope.$apply`, `$parse` or `ngModelCtrl`. These APIs do not exist in Angular 2+. The sources live in `bower.json` / `jar-resources/bower_components` / `*.js` next to the Java classes.
- The Java side targets an API generation that no longer exists in this reactor. Each module imports `com.jwebmp.core.base.angular.AngularPageConfigurator` and one of `com.jwebmp.core.base.angular.directives.AngularDirectiveBase`, `com.jwebmp.core.base.angular.modules.AngularModuleBase` or `com.jwebmp.core.base.angular.AngularAttributes`, and most import `com.jwebmp.core.FileTemplates` and `com.jwebmp.core.plugins.jquery.JQueryPageConfigurator`. A search of `JWebMP/core`, `JWebMP/client`, `JWebMP/plugins/angular`, `angular-forms`, `angular-material` and `jquery` finds none of `AngularPageConfigurator`, `AngularDirectiveBase`, `AngularModuleBase`, `AngularAttributes`, `IAngularDirective` or `IAngularModule`. `FileTemplates` now lives in `com.jwebmp.core.generics` and `JQueryPageConfigurator` in `com.jwebmp.plugins.jquery`. The `module-info.java` files sit under `src/jre11/java`, and they `provides com.jwebmp.core.base.angular.services.IAngularDirective` / `IAngularModule`, which are not present either.
- The POMs use `com.guicedee:dev-kit:2.0.0-SNAPSHOT` as parent and depend on `com.jwebmp.plugins.angular:angularts` (and for #84 `jwebmp-angular-animate`, for #88 `jwebmp-angular-route`). Those artifacts are not produced by any module in the reactor. `docs/jwebmp-plugin-pins.md` already lists `angular-animate` and `angular-route` as retired for being AngularJS `ngAnimate` / `ngRoute` only. The current Angular plugin is `com.jwebmp.plugins:angular` (parent `com.jwebmp:parent:2.0.3-SNAPSHOT`).
- Wrapper target versus supported runtime. The current JWebMP Angular generator ([`JWebMP/Angular`](https://github.com/JWebMP/Angular), HEAD `2413a45`, 2026-12-07) targets Java 25+, Angular 22 and Vert.x 5 (README badges; `@TsDependency(... "^22.0.0")` in the checkout). These wrappers target AngularJS 1.x, which has been end-of-life since 31 December 2021 (the `angular/material` AngularJS Material repo records an EOL docs commit, `bfc8ae7`, 2022-03-08, and is archived).
- The precedent already applied to this inventory: `docs/jwebmp-plugin-pins.md` retires `angular-touch`, `angular-sanitize`, `ng-slim-scroll`, `angular-file-upload-jwebmp` and others on the same "AngularJS-only" ground, and #327 says confirmed AngularJS-only adapters are retired.
- Test coverage: each has only a trivial page-configurator test (`test/...` outside `src/test`, so not on the Maven test path, or a one-line instantiate test). No behaviour tests exist for the behaviours listed in the port tickets.

The wrappers are first-party JWebMP code (owner GedMarc). They are not owned by another project, and their upstream JS libraries are owned by third parties and are not touched by this audit. Retiring the wrapper is a statement about the wrapper only.

Replacement stack (maintained, in the reactor): [`JWebMP/Angular`](https://github.com/JWebMP/Angular) (generated Angular 22, in `jwebmp` profile), [`JWebMP/AngularMaterial`](https://github.com/JWebMP/AngularMaterial) (HEAD `884fe46`, 2026-12-08, `@angular/material` and `@angular/cdk` 22.3.2, `@angular/animations ^22.0.0`; in `jwebmp` profile) and [`JWebMP/AngularForms`](https://github.com/JWebMP/AngularForms) (HEAD `7330ac0`, in `jwebmp` profile). Note that AngularMaterial exposes `MatCheckbox`, `MatProgressBar*`, `MatSelect`, `MatChips`, `MatDialog`, `MatTable` and others, but does not yet have a slider, scrolling or layout (breakpoint) wrapper.

---

## #84 Angular Animated Change

- Canonical owner / source: `GedMarc/JWebMP-Angular-Animated-Change` at `02052f952a69` (pinned), not archived, no JWebMP-org equivalent (checked `gh repo list JWebMP`, 63 repos).
- Upstream: [`bendrucker/angular-animate-change`](https://github.com/bendrucker/angular-animate-change) (npm `angular-animate-change` 1.0.2, published 2015-01-19). npm peers `angular ~1.3.0`, `angular-animate ~1.3.0`. Last commit `a5eea6d` 2015-06-11; 1 open issue; no release tags. The README credit in the wrapper also points at the Akveo Blur Admin theme (a retired AngularJS theme), and the bundled `animatedChange.js` is a `JW_APP_NAME.directive('animatedChange', ...)` using `$timeout`.
- Wrapper: `jwebmp-angular-animated-change` 2.0.0-SNAPSHOT, depends on `jwebmp-angular-animate` (retired AngularJS ngAnimate) and `angularts` (not in the reactor). `AngularAnimatedChangeDirective extends AngularDirectiveBase` (type absent from current core).
- Runtime: AngularJS 1.3 versus supported Angular 22.
- Maintenance evidence: none for upstream since 2015; wrapper last touched 2024-02-04 (`02052f9`).
- Reactor/BOM: not in the `jwebmp` profile, not in the BOM.
- Disposition: Retired. Replacement: Angular's native animation support. `@angular/animations ^22.0.0` is already a declared dependency of the AngularMaterial module, and a value-change flash is plain CSS/signal-driven in generated Angular components; no dedicated JWebMP module is required.

Proposed ticket comment:

> Maintenance gate (#327): **Retired**, not planned.
>
> - Wrapper: `GedMarc/JWebMP-Angular-Animated-Change@02052f952a69` (last commit 2024-02-04). It is an AngularJS 1.x directive (`JW_APP_NAME.directive('animatedChange', ...)` with `$timeout`) and depends on `jwebmp-angular-animate` (already retired, AngularJS ngAnimate) and `angularts` (not produced by the current reactor). Its Java classes import `AngularDirectiveBase`, `AngularPageConfigurator` and `com.jwebmp.core.FileTemplates`, none of which exist in current `JWebMP/core` or `JWebMP/Angular`.
> - Upstream: `bendrucker/angular-animate-change` is an AngularJS 1.3 library (npm peers `angular ~1.3.0`; last commit 2015-06-11). AngularJS has been end-of-life since 2021-12-31. Supported runtime for JWebMP is Java 25+, Angular 22, Vert.x 5.
> - Replacement: Angular's native animation support through the maintained JWebMP Angular module (`@angular/animations ^22.0.0` is already used by JWebMP AngularMaterial).
> - Reactor/BOM: not in the `jwebmp` profile or the BOM; nothing else depends on it.
>
> Proposed action: close as not planned, archive the board card and `GedMarc/JWebMP-Angular-Animated-Change`, remove the `JWebMP/plugins/angular-animated-change` gitlink and `.gitmodules` entry, and move the pin to the retired table in `docs/jwebmp-plugin-pins.md`. The upstream library repo is owned by another project and is untouched.

## #85 Angular Auto Focus

- Canonical owner / source: `GedMarc/JWebMP-Angular-Auto-Focus` at `ecea8bd0a381` (pinned), not archived, no JWebMP-org equivalent.
- Upstream: README source is [AngularJS Material `mdAutofocus`](https://material.angularjs.org/1.0.4/api/directive/mdAutofocus). `angular/material` (AngularJS Material) is archived, final release v1.2.5 (2022-04-12), EOL docs commit `bfc8ae7` (2022-03-08), last push 2024-09-05. The bundled `autoFocus.js` is itself a small AngularJS directive (`$parse`, `scope.$watch`, `scope.$apply`, `element.bind('blur')`), and `jar-resources` bundles `angular-touch` (retired as ngTouch).
- Wrapper: `jwebmp-angular-auto-focus` 2.0.0-SNAPSHOT, `AngularAutoFocusDirective extends AngularDirectiveBase` (absent).
- Maintenance evidence: wrapper `ecea8bd` 2024-02-04; upstream AngularJS Material archived.
- Reactor/BOM: not present.
- Disposition: Retired. Replacement: native HTML `autofocus` / `ElementRef.focus()` in a generated Angular component, or Angular CDK a11y (`cdkFocusInitial`, `FocusMonitor`; `@angular/cdk` 22.3.2 is already pinned by AngularMaterial).

Proposed ticket comment:

> Maintenance gate (#327): **Retired**, not planned.
>
> - Wrapper `GedMarc/JWebMP-Angular-Auto-Focus@ecea8bd0a381` (last commit 2024-02-04) ships an AngularJS directive (`$parse`, `scope.$watch`, `scope.$apply`) derived from AngularJS Material `mdAutofocus`, and bundles `angular-touch` (AngularJS ngTouch, already retired). Java side extends `AngularDirectiveBase`, which does not exist in current core/Angular; the POM depends on `angularts`, which the reactor no longer produces.
> - Upstream `angular/material` (AngularJS Material) is archived and end-of-life (EOL docs commit `bfc8ae7`, 2022-03-08). AngularJS itself has been EOL since 2021-12-31.
> - Replacement: native `autofocus` / focus handling in generated Angular 22 components, or Angular CDK a11y (`cdkFocusInitial`) via the maintained AngularMaterial module's CDK dependency.
> - Not in the `jwebmp` profile or BOM; nothing depends on it.
>
> Proposed action: close as not planned, archive the card and owned repo, drop the gitlink and `.gitmodules` entry, and record the pin under "Retired pins (history only)".

## #86 Angular File Upload

- Canonical owner / source: `GedMarc/AngularFileUpload` at `f35c1450e860` (pinned), Apache-2.0, not archived. Also pinned as the `AngularFileUpload` submodule of the official catalogue [`JWebMP/Plugins`](https://github.com/JWebMP/Plugins) at the same SHA (its removal PR #1 on 2026-12-07 kept this entry while dropping retired ones). No `JWebMP`-org repo yet, so transfer is still needed.
- Upstream library: none. It is first-party code using Angular `HttpClient` + a native `<input type=file>` and a Vert.x `Router` POST handler (`/angular-file-uploads`) with a `VertxRouterConfigurator` SPI, `IGuiceScanModuleInclusions` and a Guice-discovered `OnFileUploadInterceptor`.
- Wrapper runtime: modern. `AngularFileUpload` uses `@NgComponent`, `@NgInput`, signal inputs (`this.interceptorName()`), standalone-style imports, `provideHttpClient()`; `module-info.java` (`com.jwebmp.angular.fileupload`) requires `com.jwebmp.core.angular`, `com.guicedee.vertx.web`, `io.vertx.core`. No AngularJS code. Not tested against Angular 22 (last commit predates it).
- Maintenance evidence (weak): 9 commits, first 2024-06-29, last `f35c145` 2025-06-22 ("Updates for reactivity"); 0 tags/releases, 0 GitHub Actions workflows, 0 issues/PRs, 0 stars. GitHub `pushed_at` is 2025-11-16 with no new commit on `master` (single branch). The single test only constructs the component and prints it. The maintainer of the plugin is the JWebMP project owner, and sibling repos under `JWebMP` have commits on 2026-12-07/08 (`JWebMP/Angular` `2413a45`, `JWebMP/AngularMaterial` `884fe46`), but this repo itself shows none since June 2025.
- Concrete defects found in the checkout (static inspection only, no build run):
  - POM depends on `com.jwebmp.core:jwebmp-core` and `com.jwebmp.core:jwebmp-testlib`. The reactor publishes `com.jwebmp:jwebmp-core` and `com.jwebmp.core:testlib` (see `JWebMP/core/pom.xml` and `JWebMP/bom/pom.xml`). Parent is `com.jwebmp:parent:2.0.0-SNAPSHOT` while the reactor and sibling plugins use `2.0.3-SNAPSHOT`.
  - The handler reads the whole upload into memory (`FileUtils.readFileToByteArray`), applies no size/type limit and never deletes the temp file, and the UI has no progress or rejection path. The port ticket asks for progress, completion and a rejected file; none of those exist yet.
  - `module-info` does not `requires` `com.google.common` / `com.guicedee.client`, which the router class imports directly (may resolve transitively; unverified without a build).
  - `@NgMethod` hard-codes the string `"thumbnail"` as the form field name and `new Date().getUTCDate()` (day of month) as the datetime.
- Reactor/BOM: not in the `jwebmp` profile, not in the BOM, no artifact in `~/.m2`.
- Disposition: Unverified (leaning Maintained-candidate). The plugin is not AngularJS-only and has no retired upstream, so it must not be retired on age alone. It stays in triage because there is no concrete evidence of maintenance (releases, CI, tests, issues) and the build coordinates do not currently resolve in the reactor. No supported replacement exists (AngularMaterial and AngularForms have no upload component).
- Promotion path to Maintained: JWebMP owner confirms support commitment; transfer to `JWebMP` org; fix coordinates/parent; add CI and real tests (selection, progress, completion, rejected file via a local Vert.x fixture); record a successful Java 25 / Angular 22 / Vert.x 5 build.

Proposed ticket comment:

> Maintenance gate (#327): **Unverified**, stays in triage (not retired).
>
> - Source: `GedMarc/AngularFileUpload@f35c1450e860` (Apache-2.0, not archived; also the `AngularFileUpload` submodule of `JWebMP/Plugins` at the same SHA). First-party code on the supported stack: Angular `HttpClient` + native file input, Vert.x `VertxRouterConfigurator` POST `/angular-file-uploads`, `OnFileUploadInterceptor` service. No third-party upstream library and no AngularJS dependency.
> - Maintenance evidence is thin: 9 commits (2024-06-29 to 2025-06-22), no tags/releases, no CI workflows, no issues, a single smoke test that only prints the component. Sibling JWebMP repos are actively maintained (`JWebMP/Angular` 2026-12-07, `JWebMP/AngularMaterial` 2026-12-08), but this repo has no commits against Angular 22 / Java 25.
> - Build alignment gaps found by inspection: POM uses `com.jwebmp.core:jwebmp-core` and `com.jwebmp.core:jwebmp-testlib` (reactor/BOM publish `com.jwebmp:jwebmp-core` and `com.jwebmp.core:testlib`) and parent `com.jwebmp:parent:2.0.0-SNAPSHOT` (reactor is `2.0.3-SNAPSHOT`). The handler buffers the entire file in memory with no size limit; there is no progress or rejected-file behaviour yet, which this ticket's acceptance requires.
> - Not in the `jwebmp` profile or BOM.
>
> To move to Maintained: owner confirms support, repo transferred to `JWebMP`, coordinates fixed, CI plus real tests (selection, progress, completion, rejected file against a local Vert.x fixture) and a recorded Java 25 / Angular 22 / Vert.x 5 build. Until then, do not select Ready or start transfer/porting work.

## #88 Angular Ion Slider

- Canonical owner / source: `GedMarc/JWebMP-Angular-Ion-Slider` at `75060ea6d733` (pinned), not archived, no JWebMP-org equivalent.
- Upstream chain:
  - Library: [`IonDen/ion.rangeSlider`](https://github.com/IonDen/ion.rangeSlider) (jQuery plugin, MIT, 2,542 stars). Very active: release 2.6.1 published 2026-12-08 by the owner (`2942bf1`), 2.6.0 on 2026-10-18, 2.5.0 on 2026-09-10; fixes `892ac08` (2026-12-07) and `a5ec334` (2026-12-07). npm `ion-rangeslider` latest 2.6.1 (peer `jquery >=1.8`). It has no Angular binding.
  - Binding actually used by the wrapper: [`kashban/ionRangeSlider-Angular-Directive`](https://github.com/kashban/ionRangeSlider-Angular-Directive) ("Angular.js directive", last commit `1e87afb` 2017-03-10), vendored in `jar-resources/bower_components/angularionndirective`. `ionSlider.js` is `JW_APP_NAME.directive('ionslider', function ($timeout) { ... scope: {...}, template: '<input>', replace: true ...})`, AngularJS 1.x.
- Wrapper: `jwebmp-angular-ion-slider` 2.0.0-SNAPSHOT depends on `angularts`, `jwebmp-angular-route` (retired AngularJS ngRoute) and `jwebmp-ion-range-slider` (separate checkout `JWebMP/plugins/ion-range-slider` @ `edc35a7`, also on the legacy `dev-kit` parent; triage belongs to that ticket).
- Maintenance evidence: upstream library excellent; the Angular binding and the wrapper are dead (2017 / 2024-02-04).
- Reactor/BOM: not present.
- Disposition: Retired (the wrapper, not the library). Replacement: Angular Material slider (`mat-slider`, range supported; `@angular/material` 22.3.2). The JWebMP AngularMaterial module does not yet wrap it, so a slider wrapper is a gap to track as new work in the AngularMaterial repo, not a port of this plugin. A jQuery-level ion.rangeSlider wrapper is a possible separate candidate under the `ion-range-slider` ticket.

Proposed ticket comment:

> Maintenance gate (#327): **Retired**, not planned (wrapper only; the upstream library is healthy and untouched).
>
> - Wrapper `GedMarc/JWebMP-Angular-Ion-Slider@75060ea6d733` (last commit 2024-02-04) is an AngularJS 1.x directive (`JW_APP_NAME.directive('ionslider', ...)` with isolate scope, `template`/`replace`), vendored from `kashban/ionRangeSlider-Angular-Directive` (Angular.js directive, last commit 2017-03-10). POM depends on `jwebmp-angular-route` (retired AngularJS ngRoute) and `angularts` (not in the reactor); Java extends `AngularDirectiveBase`, which no longer exists.
> - `IonDen/ion.rangeSlider` itself is actively maintained (release 2.6.1 on 2026-12-08, 2.6.0 on 2026-10-18; npm `ion-rangeslider` 2.6.1) but is a jQuery plugin with no Angular 2+ binding, so there is nothing for an Angular 22 wrapper to port.
> - Replacement: Angular Material `mat-slider` (range) via JWebMP AngularMaterial. That module has no slider wrapper today; if wanted, open a new feature ticket in the AngularMaterial repo rather than porting this plugin.
> - Not in the `jwebmp` profile or BOM; nothing else depends on it (the separate `ion-range-slider` pin stays under its own ticket).
>
> Proposed action: close as not planned, archive card and owned repo, remove gitlink/`.gitmodules` entry, record under retired pins.

## #89 Angular Pretty Checkboxes

- Canonical owner / source: `GedMarc/JWebMP-AngularPrettyCheckboxes` at `5b1bd92348d7` (pinned), not archived, no JWebMP-org equivalent.
- Upstream: [`itslenny/angular-pretty-checkable`](https://github.com/itslenny/angular-pretty-checkable), "Pure angular pretty checkbox / radio directive", AngularJS (`angular.module("pretty-checkable",[])`, `ngModelCtrl`, `scope.$apply`). Vendored version 0.1.7 (02/22/2015). Last commit `6e692a9` 2015-02-23, 8 open issues, no releases, not on npm (registry lookup: not found). Visual layer is the 2012-era PrettyCheckable CSS.
- Wrapper: `jwebmp-angular-pretty-checkboxes`, `AngularPrettyCheckboxesModule` via `IAngularModule` (absent), `PrettyCheckbox` class.
- Runtime: AngularJS 1.x versus Angular 22.
- Reactor/BOM: not present. Supported replacement already in the `jwebmp` profile: `MatCheckbox` and `MatCheckboxLabelPosition` in `JWebMP/plugins/angular-material` (checked, disabled and change events are covered by Angular Material's checkbox).
- Disposition: Retired, superseded by the maintained AngularMaterial module.

Proposed ticket comment:

> Maintenance gate (#327): **Retired**, not planned.
>
> - Wrapper `GedMarc/JWebMP-AngularPrettyCheckboxes@5b1bd92348d7` (last commit 2024-02-04) vendors `angular-pretty-checkable` 0.1.7 (2015), an AngularJS-only directive (`angular.module("pretty-checkable",[])`, `ngModelCtrl`, `scope.$apply`). Upstream `itslenny/angular-pretty-checkable`: last commit 2015-02-23, no releases, not published on npm. Java side uses `AngularModuleBase` / `IAngularModule`, which no longer exist in current core/Angular; POM needs `angularts`, not produced by the reactor.
> - Superseded by the maintained, in-reactor AngularMaterial module (`MatCheckbox`, `MatCheckboxLabelPosition`, Angular Material 22.3.2), which covers checked/unchecked/disabled states and change events on Angular 22.
> - Not in the `jwebmp` profile or BOM.
>
> Proposed action: close as not planned, archive card and owned repo, remove gitlink/`.gitmodules` entry, add to retired pins with replacement "JWebMP AngularMaterial `MatCheckbox`".

## #90 Angular Progress Button Styles

- Canonical owner / source: `GedMarc/JWebMP-Angular-Progress-Button-Styles` at `1c05fb166932` (pinned), not archived, no JWebMP-org equivalent.
- Upstream: [`akveo/angular-progress-button-styles`](https://github.com/akveo/angular-progress-button-styles), README: "AngularJS version of Codrops progress buttons". npm `angular-progress-button-styles` 0.1.0 (2015-09-11), dependency `angular ~1.x`. Last commit `a71f678` 2016-03-30, 8 open issues. Original design: [`codrops/ProgressButtonStyles`](https://github.com/codrops/ProgressButtonStyles) (jQuery/classie demo, last push 2013-12-12). The vendored file is an `angular.module('angular-progress-button-styles', [])` provider.
- Wrapper: `jwebmp-angular-progress-button-styles`, `AngularProgressButtonStylesModule` via `IAngularModule` (absent), `ProgressButtonStyle` / `ProgressButtonAvailableStyles`.
- Reactor/BOM: not present.
- Disposition: Retired. Replacement: Angular Material buttons plus `MatProgressBar*` (present in JWebMP AngularMaterial) for loading/complete state; repeated-click suppression is a plain `disabled` binding on the generated button.

Proposed ticket comment:

> Maintenance gate (#327): **Retired**, not planned.
>
> - Wrapper `GedMarc/JWebMP-Angular-Progress-Button-Styles@1c05fb166932` (last commit 2024-02-04) bundles `akveo/angular-progress-button-styles` (README: "AngularJS version of Codrops progress buttons"; npm dependency `angular ~1.x`; last commit 2016-03-30; npm 0.1.0 from 2015). That in turn adapts the 2013 Codrops demo. The runtime is an AngularJS module/provider; the Java side extends `AngularModuleBase` / `IAngularModule`, absent from current core/Angular; POM needs `angularts` (not in the reactor).
> - Replacement: Angular Material buttons plus the `MatProgressBar*` classes already in the maintained JWebMP AngularMaterial module (Angular 22).
> - Not in the `jwebmp` profile or BOM; nothing depends on it.
>
> Proposed action: close as not planned, archive card and owned repo, remove gitlink/`.gitmodules` entry, add to retired pins.

## #93 Angular Scroll Position

- Canonical owner / source: `GedMarc/JWebMP-Angular-Scroll-Position` at `01b5b4c0c672` (pinned), not archived, no JWebMP-org equivalent.
- Upstream: README names npm [`angular-scroll`](https://github.com/oblador/angular-scroll) (AngularJS; "Angular is only dependency"; last release v1.0.2 2017-05-11, last commit `ce0b3e6` 2017-05-11, 54 open issues). The shipped `scrollPosition.js` is not that library: it is a small AngularJS directive (`scope: {scrollPosition: '=', maxHeight: '='}`, `$(window).on('scroll')`, `scope.$apply`), and never removes its window listener, so the "clean handling when the element is removed" behaviour in the ticket is not implemented.
- Wrapper: `jwebmp-angular-scroll-position`, `AngularScrollPositionDirective extends AngularDirectiveBase` (absent), jQuery dependency.
- Reactor/BOM: not present.
- Disposition: Retired. Replacement: Angular CDK scrolling (`ScrollDispatcher`, `ViewportScroller`; `@angular/cdk` 22.3.2 already pinned by AngularMaterial) or a `@HostListener('window:scroll')` in a generated component. There is no JWebMP wrapper for CDK scrolling yet; treat as new work if wanted.

Proposed ticket comment:

> Maintenance gate (#327): **Retired**, not planned.
>
> - Wrapper `GedMarc/JWebMP-Angular-Scroll-Position@01b5b4c0c672` (last commit 2024-02-04) ships an AngularJS directive (isolate scope, `scope.$apply`, jQuery `$(window).on('scroll')`, listener never removed). The nominal upstream `oblador/angular-scroll` is an AngularJS library whose last release and last commit are both 2017-05-11. Java side extends `AngularDirectiveBase` (absent from current core/Angular); POM needs `angularts` (not in the reactor).
> - Replacement: Angular CDK scrolling (`ScrollDispatcher` / `ViewportScroller`) or a window-scroll host listener in a generated Angular 22 component. No JWebMP CDK-scroll wrapper exists yet; raise a feature ticket in the AngularMaterial/Angular repo if wanted.
> - Not in the `jwebmp` profile or BOM.
>
> Proposed action: close as not planned, archive card and owned repo, remove gitlink/`.gitmodules` entry, add to retired pins.

## #94 Angular Slim Scroll

- Canonical owner / source: `GedMarc/JWebMP-Angular-SlimScroll` at `03feaa37a8d6` (pinned), not archived, no JWebMP-org equivalent.
- Upstream chain: [`rochal/jQuery-slimScroll`](https://github.com/rochal/jQuery-slimScroll) 1.3.8 (jQuery plugin, dual MIT/GPL, last commit `dccdd53` 2021-05-07, 196 open issues, no releases; GitHub `pushedAt` 2024-05-12 with no new commit on the default branch listing) bound through the vendored AngularJS module `angular.module('ui.slimscroll', [])` (npm `angular-slimscroll` 1.0.0, 2016, dependency `angular ^1.5.0`, repo `aiska/angular-slimScroll`). The wrapper `jwebmp-angular-slim-scroll` therefore needs AngularJS directives plus jQuery.
- Sibling precedent: `JWebMP/plugins/ng-slim-scroll` ("Bundles the AngularJS ngSlimScroll directive") is already in the retired table.
- Wrapper: `AngularSlimScrollModule` via `IAngularModule` (absent); `SlimScrollOptions` / `SlimScrollFeature` option classes.
- Reactor/BOM: not present.
- Disposition: Retired. Replacement: CSS `scrollbar-width` / `scrollbar-color` styling, or Angular CDK scrolling for virtual/custom scroll containers. Angular Material already supplies styled scroll containers; no JWebMP wrapper for CDK scrolling yet.

Proposed ticket comment:

> Maintenance gate (#327): **Retired**, not planned.
>
> - Wrapper `GedMarc/JWebMP-Angular-SlimScroll@03feaa37a8d6` (last commit 2024-02-04) bundles the AngularJS `ui.slimscroll` module (npm `angular-slimscroll` 1.0.0, 2016, `angular ^1.5.0`) over jQuery slimScroll 1.3.8 (`rochal/jQuery-slimScroll`, dual MIT/GPL, last commit 2021-05-07, 196 open issues). Java extends `AngularModuleBase` / `IAngularModule`, absent from current core/Angular; POM needs `angularts` (not in the reactor).
> - The sibling `ng-slim-scroll` wrapper was already retired for the same AngularJS reason (`docs/jwebmp-plugin-pins.md`).
> - Replacement: CSS scrollbar styling or Angular CDK scrolling in generated Angular 22 components; no jQuery needed.
> - Not in the `jwebmp` profile or BOM. The upstream jQuery repo belongs to another maintainer and is untouched.
>
> Proposed action: close as not planned, archive card and owned repo, remove gitlink/`.gitmodules` entry, add to retired pins.

## #96 Angular Track Width

- Canonical owner / source: `GedMarc/JWebMP-Angular-Track-Width` at `d6dff8066061` (pinned), not archived, no JWebMP-org equivalent.
- Upstream: no library. README source is a [StackOverflow answer](https://stackoverflow.com/questions/21626357/angularjs-event-on-window-innerwidth-size-change) titled "AngularJS event on window.innerWidth size change". `trackWidth.js` is an AngularJS directive (`scope: {trackWidth: '=', minWidth: '='}`, `$(window).resize`, `scope.$apply`); the resize listener is never removed, so the "listener teardown" check in the ticket is not met.
- Wrapper: `jwebmp-angular-track-width`, `AngularTrackWidthDirective extends AngularDirectiveBase` (absent).
- Reactor/BOM: not present.
- Disposition: Retired. Replacement: Angular CDK `BreakpointObserver` (`@angular/cdk/layout`, `@angular/cdk` 22.3.2 already pinned by AngularMaterial) or a signal fed by `ResizeObserver` in a generated component. No JWebMP wrapper yet; feature ticket if wanted.

Proposed ticket comment:

> Maintenance gate (#327): **Retired**, not planned.
>
> - Wrapper `GedMarc/JWebMP-Angular-Track-Width@d6dff8066061` (last commit 2024-02-04) is a snippet-derived AngularJS directive (source cited: a StackOverflow answer on "AngularJS event on window.innerWidth size change"), using isolate scope, jQuery `$(window).resize` and `scope.$apply`, with no listener teardown. There is no upstream library or maintainer to evaluate. Java extends `AngularDirectiveBase` (absent from current core/Angular); POM needs `angularts` (not in the reactor).
> - Replacement: Angular CDK `BreakpointObserver` / `ResizeObserver` in generated Angular 22 components (the maintained AngularMaterial module already pins `@angular/cdk` 22.3.2).
> - Not in the `jwebmp` profile or BOM.
>
> Proposed action: close as not planned, archive card and owned repo, remove gitlink/`.gitmodules` entry, add to retired pins.

## #97 Angular Zoom-in Animation

- Canonical owner / source: `GedMarc/JWebMP-Angular-Zoom-In-Animation` at `c3c2acf46729` (pinned), not archived, no JWebMP-org equivalent. Maven artifactId is `jwebmp-angular-ui-zoom`, which does not match the directory name.
- Upstream: no library. README source is a bypeople.com article ("AngularJS CSS mobile player zooming animations"). `zoomIn.js` is an AngularJS directive (`$timeout`, `$rootScope.$pageFinishedLoading`, adds `animated zoomIn` classes and removes `full-invisible`), i.e. relies on animate.css and an AngularJS root-scope flag that the current generator does not provide.
- Wrapper: `AngularZoomInDirective extends AngularDirectiveBase` (absent).
- Reactor/BOM: not present.
- Disposition: Retired. Replacement: Angular animation / CSS transition on a bound signal in generated Angular 22 components (`@angular/animations ^22.0.0` is already a dependency of JWebMP AngularMaterial); no dedicated module needed.

Proposed ticket comment:

> Maintenance gate (#327): **Retired**, not planned.
>
> - Wrapper `GedMarc/JWebMP-Angular-Zoom-In-Animation@c3c2acf46729` (last commit 2024-02-04; artifactId `jwebmp-angular-ui-zoom`) is a snippet-derived AngularJS directive (`$timeout`, `$rootScope.$pageFinishedLoading`, animate.css `animated zoomIn` classes) from a third-party article on AngularJS zoom animations. No maintained upstream library exists to evaluate. Java extends `AngularDirectiveBase` (absent from current core/Angular); POM needs `angularts` (not in the reactor).
> - Replacement: Angular animations or a CSS transition driven by a bound signal in generated Angular 22 components (`@angular/animations ^22.0.0` already ships with JWebMP AngularMaterial).
> - Not in the `jwebmp` profile or BOM.
>
> Proposed action: close as not planned, archive card and owned repo, remove gitlink/`.gitmodules` entry, add to retired pins.

---

## Notes for the coordinator

- Retiring nine wrappers would also remove `JWebMP/plugins/{angular-animated-change,angular-auto-focus,angular-ion-slider,angular-pretty-checkboxes,angular-progress-button-styles,angular-scroll-position,angular-slim-scroll,angular-track-width,angular-zoom-in-animation}` from `.gitmodules`/`docs/jwebmp-plugin-pins.md` rows 27-36 (excluding file-upload at row 29), consistent with PR #326/#328 precedent. Their "retired pins" rows should cite "AngularJS-only" with the replacements named above.
- `angular-ion-slider` depends on `jwebmp-ion-range-slider` (`JWebMP/plugins/ion-range-slider`, `edc35a7`, legacy `dev-kit` parent). Whoever audits that pin should note that the upstream library is actively released (2.6.1 on 2026-12-08), which is the only upstream here with strong maintenance evidence.
- The file-upload pin is also carried in the official catalogue `JWebMP/Plugins` (submodule `AngularFileUpload` at `f35c145`), so any retirement or transfer decision for #86 must be mirrored there.
- All JWebMP repo claims about "no JWebMP-org equivalent" are based on `gh repo list JWebMP --limit 300` returning 63 repositories with none matching these plugins.
- Not verified: Java 25 build status of any wrapper (no builds were run, per constraints); GitHub issue/PR activity on the nine retired repos beyond what `gh repo view` showed.
