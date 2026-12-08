# JWebMP plugin maintenance audit: Bootstrap / forms / interception batch

Audit date: 2026-12-09. Scope: DevelopmentSuite #327 gate, GuicedEE project 12. Read-only review: nothing was posted, committed, built or transferred.
DevelopmentSuite HEAD at audit time: `9151bef93cc7c330d38d0aff8988a524fa024a84`. Gitlinks match `docs/jwebmp-plugin-pins.md`.

## Summary

| Issue | Plugin (checkout dir) | Disposition | One-line reason | Recommended next action |
| --- | --- | --- | --- | --- |
| #107 | Bootstrap Select (`bootstrap-select`) | Retired (superseded) | 2019 jQuery wrapper bundling Bootstrap-Select 1.12.2 (2017) for Bootstrap 3; does not compile against the current core; the maintained Bootstrap 5 + Angular modules cover select. | Move to Retired in `jwebmp-plugin-pins.md`; close the qualification issue as not-applicable (no transfer). |
| #108 | Bootstrap Switch (`bootstrap-switch`) | Retired (superseded) | Bundles bootstrap-switch 3.3.4 (2017) for Bootstrap 2.3.2+/jQuery 1.9; the Bootstrap 4 sibling is already retired; Bootstrap 5 has native switches. | Retire as above. |
| #110 | Bootstrap Tags Input (`bootstrap-tags-input`) | Retired (superseded) | Bundles bootstrap-tagsinput 0.8.0 "Designed for Bootstrap 2.3.2 and 3"; Angular Material chips cover the use case. | Retire as above. |
| #113 | Bootstrap Date Time Picker (`bsdate-time-picker-plugin`) | Retired (superseded) | AngularJS 1.x + Bootstrap 3 + jQuery 2; requires `com.jwebmp.core.angularjs`; JWebMP/Bootstrap already ships `BSDatePicker`/`BSTimePicker` (ng-bootstrap). | Retire as above. |
| #115 | Bootstrap Quick Forms (`bsquick-forms`) | Retired (superseded) | 2019 Bootstrap 3-era wrapper depending on the already-retired SmartWizard and Bootstrap Switch; its Bootstrap 4 sibling is retired. | Retire as above; keep QuickForms annotations as source input (see #155/#156). |
| #155 | QuickForms (`quick-forms`) | Unverified (source input only) | Last commit 2024-02-04 ("Updates for version 2"); no tests, no owner statement, old GuicedEE package names, GPL-3.0. Not a release blocker per policy. | Keep in triage; remove from release acceptance; owner to decide whether to seed object-to-form work. |
| #156 | QuickForms Annotations (`quick-forms-annotations`) | Unverified (source input only) | Same history as #155; almost all of its 41 main Java files are pure `java.lang.annotation` types, so they are reusable input. | Keep in triage as above. |
| #154 | JWebMP Interception (`jweb-mpinterception`) | Retired (superseded) | The same SPI (`AjaxCallIntercepter`, `DataCallIntercepter`, `SiteCallIntercepter`, `JWebMPInterceptionBinder` keys) already ships in `JWebMP/client` and is consumed by `JWebMP/vertx`. The plugin duplicates the package and depends on servlet-era `guiced-servlets`. | Retire; replacement is `JWebMP/client` `com.jwebmp.interception.services` plus `JWebMP/vertx`. |
| #153 | IP Geography (`ipgeography`) | Unverified | Last commit 2024-02-04; the geoiplookup.io service is live, but the plugin targets the removed `guiced-websockets` API and no runtime consumer invokes its hook. Needs an owner decision. | Keep in triage; ask the owner whether to port (small) or retire as an example. |

None of the nine is in the `jwebmp` profile of `pom.xml` (it lists only `JWebMP/plugins/bootstrap` among Bootstrap-related modules) or in `JWebMP/bom/pom.xml` (no matches for any of these artifacts). Board status: #115 and #155 are "Blocked", the other seven are "Backlog". No issue has comments. No ownership transfer is proposed for any retired candidate, since the transfer step only applies to plugins that will be maintained.

### Cross-cutting findings

1. **Common drift (all nine).** The Bootstrap wrappers' parent is `com.jwebmp:jwebmp-builder:0.0.0_0-SNAPSHOT` and they depend on `${project.groupId}:jwebmp-bootstrap`. Neither exists in the reactor. The maintained module is `com.jwebmp.plugins:bootstrap` under parent `com.jwebmp:parent`. The Bootstrap wrappers import `com.jwebmp.core.plugins.jquery.JQueryPageConfigurator`; that class now lives at `com.jwebmp.plugins.jquery.JQueryPageConfigurator` in `JWebMP/plugins/jquery`. They also use `javax.validation` and `com.jwebmp.guicedinjection.*`. The #153, #154, #155 and #156 sources use parent `com.guicedee:dev-kit:2.0.0-SNAPSHOT` and `com.guicedee.servlets:guiced-servlets`/`guiced-websockets`. The reactor now uses `guiced.net` coordinates, and `GuicedEE/client` provides the `com.guicedee.client.*` packages.
2. **Licence mismatch.** The GedMarc repos for #107, #108, #110, #113, #115, #155 and #156 carry GPL-3.0 (GitHub API `license.spdx_id`, local `LICENSE`). `jweb-mpinterception` and `ipgeography` have no LICENSE file; `jweb-mpinterception` has GPL-3.0 headers in its test file. The maintained `JWebMP/Bootstrap` is Apache-2.0. Any future move of this code into the JWebMP organization needs a deliberate licensing decision by the copyright holder.
3. **Caveat on the replacement.** `JWebMP/plugins/bootstrap` (5.3.8, ng-bootstrap 20, Angular 21 per its README; last commit `cd9cc5f`, 2026-11-29) declares `BSSelectSizes` with Bootstrap 4 class names (`custom-select`, `custom-select-sm`, `custom-select-lg`) and `BSFormCustomControls.Custom_Switch`. Bootstrap 5 uses `form-select` and `form-switch`. The supported replacement for select and switch should be verified against Bootstrap 5 markup in the Bootstrap qualification (#177), not assumed.
4. **Naming.** Wrapper POMs link `GedMarc/Bootstrap-Select` style URLs, and the QuickForms `@PluginInformation` points at `GedMarc/JWebMP-BSQuickForms4`. This is stale copy-paste metadata, not evidence of live upstream tracking.

---

## #107 Bootstrap Select (`JWebMP/plugins/bootstrap-select`)

**Disposition: Retired (superseded).**

- Canonical owner: none established. Source is [GedMarc/JWebMP-Bootstrap-Select@0fc3f62](https://github.com/GedMarc/JWebMP-Bootstrap-Select/commit/0fc3f62324825c21f894ccc69d1e84b677f94279), not archived, GPL-3.0. No JWebMP-org repository exists (`gh repo list JWebMP`, 63 repos).
- Wrapper evidence: last commit 2019-02-09 ("The Website API Brings out many things...."). `pom.xml` artifact `com.jwebmp:jwebmp-bootstrap-select`; parent `jwebmp-builder:0.0.0_0-SNAPSHOT`. `bower.json` depends on `bootstrap-select: "*"`. The committed `jar-resources/.../bower_components/bootstrap-select` (243 tracked files) is **1.12.2** (2017-01). Its `bower.json` requires `jquery >=1.8` and Bootstrap. `module-info` requires `java.validation`; no Vert.x, Java 25 or Angular hooks. Tests are three plain unit tests, with no build evidence.
- Upstream library: [snapappointments/bootstrap-select](https://github.com/snapappointments/bootstrap-select), owned by another project (not archived, MIT). npm latest stable 1.13.18 (2020-06-26); `1.14.0-beta3` released 2022-04-20, which is also the last commit (`939e94b`). The README says "Now with Bootstrap 5 support", but only in the beta line. A new user issue (#2891, 2026-11-12) shows it is read, not that it is maintained. Peer deps: jQuery 1.9.1 - 3, Bootstrap >=3.0.0. No support policy found.
- Target vs. upstream: wrapper targets Bootstrap 3 and jQuery. Upstream stable also targets Bootstrap 3/4. The wrapper bundles a version that is five years older than the latest upstream stable.
- Superseded by: Angular Material `select` in `JWebMP/plugins/angular-material` (`MatSelect`; commit `0523220` "Qualify Angular Material select rendering", merged 2026-12-08, module in the `jwebmp` profile) and the Bootstrap 5 module `com.jwebmp.plugins.bootstrap.select.BSSelect` (see caveat 3).
- Reactor/BOM: not in the `jwebmp` profile, not in the BOM.
- A missing recent commit is not the basis here. The basis is a wrapper that bundles a Bootstrap 3-era library, cannot build against the current reactor, and has maintained replacements. Nothing is said about upstream abandonment.

**Proposed ticket comment**

> Maintenance audit (#327): Retired as superseded, no transfer proposed.
> Evidence: wrapper `GedMarc/JWebMP-Bootstrap-Select@0fc3f62` (last commit 2019-02-09, GPL-3.0) bundles bootstrap-select 1.12.2 (2017) for Bootstrap 3 + jQuery. It does not build against the current reactor (parent `jwebmp-builder`, dep `jwebmp-bootstrap`, `com.jwebmp.core.plugins.jquery`, `javax.validation`). Upstream snapappointments/bootstrap-select is not archived; its last release is 1.14.0-beta3 (2022-04-20) and it is an independent project, so we make no claim about it. Supported replacements: Angular Material `MatSelect` (JWebMP/AngularMaterial, qualified 2026-12-08) and the Bootstrap 5 module's `BSSelect` (class naming needs checking under #177). Not in the `jwebmp` profile or BOM. Proposed: record under Retired in `docs/jwebmp-plugin-pins.md` and close this qualification as not applicable.

---

## #108 Bootstrap Switch (`JWebMP/plugins/bootstrap-switch`)

**Disposition: Retired (superseded).**

- Owner: none established. Source [GedMarc/JWebMP-Bootstrap-Switch@4cde2e4](https://github.com/GedMarc/JWebMP-Bootstrap-Switch/commit/4cde2e48c6b26abf5a107eb02e1de875a7e0dd5f), GPL-3.0, not archived; last commit 2019-02-09.
- Wrapper: bundles bootstrap-switch **3.3.4** (CHANGELOG head); its `bower.json` requires `bootstrap >=2.3.2` and `jquery ~1.9.0`. Depends on `jwebmp-bootstrap` (old coordinates). `module-info` requires `com.jwebmp.plugins.bootstrap` and `java.validation`.
- Upstream: [Bttstrp/bootstrap-switch](https://github.com/Bttstrp/bootstrap-switch), owned by another project, not archived, MIT. Last commit `2b316be` 2021-01-03; last push 2021-10-05; GitHub release v3.3.4 (2017-02-25); npm 3.4.0 (2019-04-13, peer `bootstrap ^4.3.1`) and `4.0.0-alpha.1`. No Bootstrap 5 support found. The Bootstrap 4 wrapper for the same library (`JWebMP/plugins/bootstrap-switch4`) is already listed as retired in the pins doc.
- Replacement: Bootstrap 5 `form-switch` through the maintained `JWebMP/plugins/bootstrap` (`BSCustomSwitchGroup`; caveat 3 about class naming) and Angular Material slide toggles via the AngularForms bindings. `JWebMP/plugins/angular-material` has no slide-toggle class today, so the Bootstrap switch route is the documented one.
- Reactor/BOM: not present. `bsquick-forms` (#115) depends on this artifact.

**Proposed ticket comment**

> Maintenance audit (#327): Retired as superseded, no transfer proposed.
> Evidence: `GedMarc/JWebMP-Bootstrap-Switch@4cde2e4` (last commit 2019-02-09, GPL-3.0) bundles bootstrap-switch 3.3.4 (2017) for Bootstrap 2.3.2+/jQuery 1.9 and does not build against the current reactor. Upstream Bttstrp/bootstrap-switch (independent project) last committed 2021-01-03 and its newest stable (3.4.0) targets Bootstrap 4; no Bootstrap 5 line found. The Bootstrap 4 variant is already retired. Replacement: Bootstrap 5 `form-switch` via JWebMP/Bootstrap (`BSCustomSwitchGroup`, class naming to be verified under #177) and the AngularForms bindings. Not in the `jwebmp` profile or BOM. Proposed: record under Retired and close as not applicable.

---

## #110 Bootstrap Tags Input (`JWebMP/plugins/bootstrap-tags-input`)

**Disposition: Retired (superseded).**

- Owner: none established. Source [GedMarc/JWebMP-Bootstrap-Tags-Input@c029605](https://github.com/GedMarc/JWebMP-Bootstrap-Tags-Input/commit/c029605b064993fd2e8dbf8ddd49643865080fe9), GPL-3.0, last commit 2019-02-09.
- Wrapper: `bower.json` depends on `bootstrap-tagsinput: "*"`; bundled copy is **0.8.0** from the `bootstrap-tagsinput/bootstrap-tagsinput` fork. Its README says "Designed for Bootstrap 2.3.2 and 3".
- Upstream: the npm package `bootstrap-tagsinput` latest is 0.7.1 (2015-11-11) and points at `timschlechter/bootstrap-tagsinput`. That repository path now redirects on GitHub to the unrelated `mdbootstrap/bootstrap-templates`, so the original repository cannot be inspected. The 0.8.0 fork [bootstrap-tagsinput/bootstrap-tagsinput](https://github.com/bootstrap-tagsinput/bootstrap-tagsinput) is not archived; last commit `f9a93ca` 2023-09-26, last push 2024-01-29; Bootstrap 2.3.2/3 only. No Bootstrap 5 support or support policy found. Independent projects; no claim made about them.
- Replacement: Angular Material chips (`JWebMP/plugins/angular-material/.../chips`, module in the `jwebmp` profile), bound through AngularForms. Bootstrap 5 itself has no tags-input component.
- Reactor/BOM: not present.

**Proposed ticket comment**

> Maintenance audit (#327): Retired as superseded, no transfer proposed.
> Evidence: `GedMarc/JWebMP-Bootstrap-Tags-Input@c029605` (2019-02-09, GPL-3.0) wraps bootstrap-tagsinput 0.8.0, "designed for Bootstrap 2.3.2 and 3", and does not build against the current reactor. npm's 0.7.1 points at `timschlechter/bootstrap-tagsinput`, which now redirects to an unrelated repository; the 0.8.0 fork (bootstrap-tagsinput/bootstrap-tagsinput, last commit 2023-09-26) is an independent project with no Bootstrap 5 line. Replacement: Angular Material chips (JWebMP/AngularMaterial) with AngularForms. Not in the `jwebmp` profile or BOM. Proposed: record under Retired and close as not applicable.

---

## #113 Bootstrap Date Time Picker (`JWebMP/plugins/bsdate-time-picker-plugin`)

**Disposition: Retired (superseded).**

- Owner: none established. Source [GedMarc/JWebMP-BSDateTimePickerPlugin@011cc29](https://github.com/GedMarc/JWebMP-BSDateTimePickerPlugin/commit/011cc2992cfc7c5e8879494b1fff91fb4ac28522), GPL-3.0, last commit 2019-02-09 (author "Marc Magon").
- Wrapper: artifact `jwebmp-bootstrap-date-time-picker`, modules `...angularbootstrapdatetimepicker` and `...bs4datetimedropdown`. The `jre11` module-info requires `com.jwebmp.core.angularjs` and `IAngularModule` services from the AngularJS-era core. Depends on `jwebmp-glyphicons`. The bundled `angular-bootstrap-datetimepicker` README says "Native AngularJS datetime picker directive styled by Twitter Bootstrap 3" (`angular ^1.6.3`, `bootstrap ^3.3.7`, `jquery ^2.2.4`). The pins doc already excludes AngularJS-only plugins and retires the Bootstrap 4 Tempus Dominus variant.
- Upstream: [dalelotts/angular-bootstrap-datetimepicker](https://github.com/dalelotts/angular-bootstrap-datetimepicker), another project's repository; GitHub shows it archived by its owner (last push 2024-04-28; last release v4.0.2 2019-11-17). Its npm 4.0.2 targets Angular >=8 and moment, but the wrapper bundles the AngularJS line. Independent project; no claim made about it.
- Replacement: `com.jwebmp.plugins.bootstrap.datepicker.BSDatePicker` and `...timepicker.BSTimePicker` in the maintained Bootstrap 5 module (`@ng-bootstrap/ng-bootstrap`, ng-bootstrap 21.0.0 released 2026-06-22, repo `ng-bootstrap/ng-bootstrap` last commit 2026-06-22). Verify rendering under #177.
- Reactor/BOM: not present.

**Proposed ticket comment**

> Maintenance audit (#327): Retired as superseded (AngularJS-only plus Bootstrap 3), no transfer proposed.
> Evidence: `GedMarc/JWebMP-BSDateTimePickerPlugin@011cc29` (2019-02-09, GPL-3.0) bundles the AngularJS 1.x `angular-bootstrap-datetimepicker` (Bootstrap 3, jQuery 2) and requires `com.jwebmp.core.angularjs`; AngularJS-only plugins are excluded and the Bootstrap 4 sibling is retired. Upstream dalelotts/angular-bootstrap-datetimepicker is an independent project (shown archived by its owner on GitHub, last release v4.0.2 2019-11-17). Replacement: `BSDatePicker`/`BSTimePicker` in JWebMP/Bootstrap (ng-bootstrap). Not in the `jwebmp` profile or BOM. Proposed: record under Retired and close as not applicable.

---

## #115 Bootstrap Quick Forms (`JWebMP/plugins/bsquick-forms`)

**Disposition: Retired (superseded).** Board status: Blocked.

- Owner: none established. Source [GedMarc/JWebMP-BSQuickForms@0de8ba4](https://github.com/GedMarc/JWebMP-BSQuickForms/commit/0de8ba46d3d7806e76760dc5d3c683247a693fea), GPL-3.0, last commit 2019-01-27 ("module-info removal of import statements"); no later commits at all.
- Wrapper: 5 Java files (`BSQuickForm`, `QuickFormsPageConfigurator`, two action annotations, exclusions module) with no tests. It depends on `jwebmp-bootstrap-switch` (#108, retired), `jwebmp-smart-wizard` (retired in the pins doc), `jwebmp-angular-pretty-checkboxes`, and `jwebmp-quickforms` (#155). It uses `com.jwebmp.logger.LogFactory`, `com.jwebmp.core.utilities.StaticStrings` and `javax.validation`, none of which exist in the current stack. The pins doc retires `bsquick-forms4` because it "explicitly implements the Bootstrap 4 form API"; this earlier sibling predates that split and targets the older Bootstrap 3 form API.
- Upstream library: none (JWebMP-authored feature, no external library).
- Replacement: Bootstrap 5 forms (`BSForm`, `BSFormGroup`, `BSInput` in JWebMP/Bootstrap) plus JWebMP/AngularForms (last commit `7330ac0` 2026-12-08, `qualification/angular-forms-contract`). The "annotated form" behaviour named in the issue has no maintained equivalent. Treat that as new optional work seeded by #155/#156, not as a reason to keep this wrapper.
- Reactor/BOM: not present. The "Vert.x-backed fixture" acceptance cannot be met without rewriting against a new base, so this candidate is a rewrite, not a port.

**Proposed ticket comment**

> Maintenance audit (#327): Retired as superseded, no transfer proposed.
> Evidence: `GedMarc/JWebMP-BSQuickForms@0de8ba4` (last commit 2019-01-27, GPL-3.0, no tests) targets the pre-Bootstrap 4 form API and depends on retired plugins (smart-wizard, bootstrap-switch), the removed `com.jwebmp.logger`/`javax.validation` APIs and the old `jwebmp-bootstrap` coordinates. The Bootstrap 4 sibling `bsquick-forms4` is already retired. Replacement for forms: JWebMP/Bootstrap (Bootstrap 5) + JWebMP/AngularForms. Annotation-driven forms remain only as optional work seeded by QuickForms (#155/#156), which is not a release blocker. Not in the `jwebmp` profile or BOM. Proposed: record under Retired; no unblock needed.

---

## #155 QuickForms (`JWebMP/plugins/quick-forms`)

**Disposition: Unverified (source input only; stays in triage).** Board status: Blocked.

- Owner: [GedMarc/JWebMP-QuickForms@def0489](https://github.com/GedMarc/JWebMP-QuickForms/commit/def048908c22c129af8598b246a5ebfc4b1c03d3), GPL-3.0, not archived, no JWebMP-org equivalent. Last commit 2024-02-04 ("Updates for version 2"), preceded by 2022-06-07.
- Wrapper: Maven `com.jwebmp.plugins.forms:jwebmp-quickforms:2.0.0-SNAPSHOT`, parent `com.guicedee:dev-kit:2.0.0-SNAPSHOT` (not in the reactor). Reflection-based form generation over `Form`/`Input`/`DivSimple` from `jwebmp-core` plus `jwebmp-quickforms-annotations`; extension SPIs `IAnnotationFieldHandler`, `IFormFieldWrapperStart` and `IFormFieldWrapperEnd`. It is not tied to Bootstrap 4 or AngularJS, which makes it the most reusable of this batch. Drift: imports `com.guicedee.guicedinjection.interfaces.IDefaultService` (now `com.guicedee.client.services.IDefaultService`) and `com.guicedee.services.jsonrepresentation...StaticStrings` (now `com.guicedee.modules.services...`). `module-info` uses `jakarta.validation` (current). `@PluginInformation` carries `pluginLastUpdatedDate = "2020/12/16"` and BSQuickForms4 URLs. `src/test` contains only `.gitignore` files; the README is a stub (garbled UTF-16, no usage docs).
- Upstream library: none.
- Maintenance evidence: no releases (GitHub shows 0 releases, tags up to v0.11.7.x only), no support policy, no issues, no tests. A single sweeping "Updates for version 2" commit is not by itself proof of a maintained module. Not retired because there is no direct supported replacement for annotation-driven forms, and policy says QuickForms is source input for optional object-to-form work.
- Reactor/BOM: not present.

**Proposed ticket comment**

> Maintenance audit (#327): Unverified; stays in triage as source input only, not a release blocker.
> Evidence: `GedMarc/JWebMP-QuickForms@def0489` (last commit 2024-02-04, GPL-3.0, 0 releases, no tests, stub README) provides reflection-based object-to-form generation with SPIs (`IAnnotationFieldHandler`, field wrappers). It is not tied to Bootstrap 4 or AngularJS, but its parent (`com.guicedee:dev-kit`) and GuicedEE imports (`guicedinjection.interfaces.IDefaultService`, `services.jsonrepresentation`) predate the current `guiced.net`/`com.guicedee.client` layout, and no maintainer or support policy is recorded. No supported replacement exists, so it is not marked Retired. Proposed: leave the pin as source input for optional object-to-form work on JWebMP/AngularForms; request a canonical owner and a licence decision (GPL-3.0 here vs Apache-2.0 in JWebMP/Bootstrap) before any admission. Not in the `jwebmp` profile or BOM.

---

## #156 QuickForms Annotations (`JWebMP/plugins/quick-forms-annotations`)

**Disposition: Unverified (source input only; stays in triage).** Board status: Backlog.

- Owner: [GedMarc/JWebMP-QuickFormsAnnotations@d9871da](https://github.com/GedMarc/JWebMP-QuickFormsAnnotations/commit/d9871da47c204ec4ab496c79fbf4415e081628b5), GPL-3.0, not archived, last commit 2024-02-04 (same "Updates for version 2" commit date as #155), 0 releases.
- Wrapper: `com.jwebmp.plugins.forms:jwebmp-quickforms-annotations:2.0.0-SNAPSHOT`, module `com.jwebmp.plugins.quickforms.annotations`. Of the 41 main Java files here, all but one (the exclusions stub) are annotation types (`TextField`, `SelectField`, `DatePickerField`, `SwitchField`, `WebForm`, `WizardForm`, `@WebIgnore`...). Dependencies are only `java.lang.annotation`, `jakarta.validation` and `guice-injection` (for the `IGuiceScanModuleExclusions` stub). Annotation names reference Bootstrap-era widgets (switch, date picker, wizard), so the vocabulary needs mapping to Bootstrap 5/AngularForms controls before reuse. `src/test` is empty (`.gitignore` only). The README is a stub.
- Upstream: none.
- Reactor/BOM: not present.

**Proposed ticket comment**

> Maintenance audit (#327): Unverified; stays in triage as source input only.
> Evidence: `GedMarc/JWebMP-QuickFormsAnnotations@d9871da` (last commit 2024-02-04, GPL-3.0, 0 releases, no tests) is a framework-neutral set of annotation types (`TextField`, `SelectField`, `SwitchField`, `DatePickerField`, `WebForm`, `WizardForm`, ...). Behaviour to verify ("annotation defaults and metadata consumption by a representative form") can only be exercised against #155, which is itself unverified; the vocabulary includes Bootstrap-era widgets that need mapping to JWebMP/Bootstrap 5 + AngularForms. No supported replacement, so not Retired. Proposed: keep as source input for optional object-to-form work; request a canonical owner and licence decision before any admission. Not in the `jwebmp` profile or BOM.

---

## #154 JWebMP Interception (`JWebMP/plugins/jweb-mpinterception`)

**Disposition: Retired (superseded by JWebMP/client + JWebMP/vertx).**

- Owner: [GedMarc/JWebMP-JWebMPInterception@652f337](https://github.com/GedMarc/JWebMP-JWebMPInterception/commit/652f337e3f927e6690a33164d856931d5d81fa79), not archived, no licence file; last commit 2024-02-04.
- Wrapper: `com.jwebmp.core:jwebmp-interception`, module `com.jwebmp.interception`. It defines the three SPIs `AjaxCallIntercepter`, `DataCallIntercepter`, `SiteCallIntercepter` and a Guice `JWebMPInterceptionBinder` that builds the three `Set<...>` keys through `ServiceLoader`. It depends on `com.guicedee.servlets:guiced-servlets` and describes itself as "remote access annotations and interfaces to allow multi-jar implementation with JWebSwing". `src/jre8` and `src/jre11` holders are leftovers; one test sits outside `src/` (`test/com/.../AjaxCallIntercepterTest.java`), so it is not on the Maven test path.
- Supersession evidence (this checkout):
  - `JWebMP/client/src/main/java/com/jwebmp/interception/services/` already contains `AjaxCallIntercepter`, `DataCallIntercepter`, `SiteCallIntercepter`, `JWebMPInterceptionBinder` (now an interface holding the three `Key<Set<...>>` constants), `StaticStrings` and `ScriptProvider`. The Ajax interface has an identical signature (`AjaxCallIntercepter<J> extends SiteCallIntercepter<J>`). `JWebMP/client/src/main/java/module-info.java` exports the package and declares `uses` for all three SPIs.
  - `JWebMP/vertx/.../JWebMPVertx.java` runs `AjaxCallIntercepter` and `DataCallIntercepter` implementations from `AjaxCallInterceptorKey` / `DataCallInterceptorKey` on the Vert.x request path. `SiteCallIntercepter` is declared but not invoked there. `JWebMP/core` has the `uses` lines commented out.
  - The plugin module `com.jwebmp.interception` and `com.jwebmp.client` export the same package, `com.jwebmp.interception.services`. This would be a split-package/duplicate-class conflict if both are on the module path.
  - `GuicedEE/client` also owns the Guice binding layer now; the plugin's `IGuiceDefaultBinder` (old `com.guicedee.guicedinjection`) is not the supported hook.
- Consumers: `JWebMP/plugins/sb2-admin-theme` still lists `jwebmp-interception` and `guiced-servlets` in its POM; that plugin needs its own disposition. Not in the `jwebmp` profile or BOM.
- Mapping asked for in the issue ("servlet-era interception to Vert.x hooks, verify order and request isolation"): this is already done in `JWebMP/vertx` through the client SPIs. The remaining work is a test in the Vert.x module for interceptor order and isolation, not a plugin.

**Proposed ticket comment**

> Maintenance audit (#327): Retired as superseded, no transfer proposed.
> Evidence: the SPI this plugin provides (`AjaxCallIntercepter`, `DataCallIntercepter`, `SiteCallIntercepter`, the three `Set<...>` binder keys) already ships in `JWebMP/client` (`com.jwebmp.interception.services`, exported by module `com.jwebmp.client`) and `JWebMP/vertx` `JWebMPVertx` runs Ajax and Data interceptors on the Vert.x path. The plugin duplicates the same package (split-package conflict), depends on servlet-era `guiced-servlets`, has no licence file and has had no change since 2024-02-04. Replacement: `JWebMP/client` + `JWebMP/vertx`. Follow-ups: add an order/isolation test for interceptors in JWebMP/vertx; decide the disposition of `sb2-admin-theme`, which still depends on this artifact. Not in the `jwebmp` profile or BOM. Proposed: record under Retired and close as not applicable.

---

## #153 IP Geography (`JWebMP/plugins/ipgeography`)

**Disposition: Unverified (stays in triage).**

- Owner: [GedMarc/JWebMP-IPGeography@6864556](https://github.com/GedMarc/JWebMP-IPGeography/commit/68645563c7a0fd975b7c7c424941708efc06aa69), not archived, no licence file, last commit 2024-02-04. No JWebMP-org equivalent.
- Wrapper: `com.jwebmp.plugins.security:jwebmp-plugins-ip-geography-security:2.0.0-SNAPSHOT`; parent `com.guicedee:dev-kit`, depends on `com.guicedee.servlets:guiced-websockets`. About 4 Java files. `IPGeographyPageConfigurator` registers the plugin and `GeoBytesDataWSAuth implements IWebSocketAuthDataProvider` returns the JavaScript `$.getJSON('https://json.geoiplookup.io', ...)`, assigning the result to `jw.env.scope.geo`; it also adds `json.geoiplookup.io` to the CSP connect-src. The POM description still says "GeoBytes provider (first 16k free)", so docs and code disagree. `GeoData` is a Jackson model for the geoiplookup.io response. There are no tests (`src/test/java` holds only `.gitignore`), and `ignore.moditect=true`.
- Runtime fit (current reactor):
  - `com.guicedee.guicedservlets.websockets.*` no longer exists. The SPI moved to `GuicedEE/client` (`com.guicedee.client.services.websocket.IWebSocketAuthDataProvider`, still `getJavascriptToPopulate()` and `name()`), so a port is a small import/coordinate change.
  - In this checkout no code invokes `getJavascriptToPopulate()`; the only references are the interface, a `uses IWebSocketAuthDataProvider` in `JWebMP/plugins/angular/src/main/java/module-info.java` and a catalogue string in `JWebMP/website`. The hook may therefore be inert on the Vert.x runtime. This needs the JWebMP/Vert.x maintainers to confirm; I did not find a consumer.
  - `jw.env` still exists in `JWebMP/vertx/.../siteloader.js`, but the snippet also relies on jQuery's `$.getJSON`.
- Upstream service: `json.geoiplookup.io` answered HTTP 200 on 2026-12-09; the geoiplookup.io site describes a free, key-less JSON API with "unlimited requests for personal and project use". That is a third-party service with no stated SLA or support policy found, so service continuity is not established. The call is made from the visitor's browser, which sends visitor IP addresses to a third party. That privacy consequence needs a design decision.
- Reactor/BOM: not present.
- Not marked Retired: no replacement exists, and the provider is live. Not marked Maintained: no maintainer statement, tests or recent maintenance. A missing commit since 2024 is not the reason.

**Proposed ticket comment**

> Maintenance audit (#327): Unverified; stays in triage.
> Evidence: `GedMarc/JWebMP-IPGeography@6864556` (last commit 2024-02-04, no licence file, no tests). It targets the removed `com.guicedee.servlets:guiced-websockets` API; the SPI now lives at `com.guicedee.client.services.websocket.IWebSocketAuthDataProvider`, so a port is small, but I found no code in this checkout that invokes `getJavascriptToPopulate()`, so the hook may be inert on Vert.x (JWebMP/vertx maintainers to confirm). The wrapped provider `json.geoiplookup.io` is up (HTTP 200 on 2026-12-09) but is a third-party service with no support policy found, and the snippet calls it from the visitor's browser (visitor IPs go to that provider); the POM text still claims GeoBytes. Needed to move on: a named owner, a decision on server-side vs browser-side lookup and privacy, and a licence. Otherwise treat as example-only. Not in the `jwebmp` profile or BOM.

---

## Method and limits

- Local: `pom.xml`, `module-info.java`, `bower.json`/bundled `package.json`, README and git logs of each checkout; `JWebMP/client`, `JWebMP/vertx`, `JWebMP/plugins/{bootstrap,angular-material,angular-forms,jquery}`, `GuicedEE/client`, `JWebMP/bom/pom.xml`, the root `pom.xml` `jwebmp` profile, `.gitmodules` and `docs/jwebmp-plugin-pins.md`.
- Remote (read-only): `gh api` for repository metadata/commits/releases of the nine GedMarc repos, the `JWebMP` org repository list and the upstream repositories named above; `https://registry.npmjs.org/<pkg>` for npm versions; one unauthenticated `HEAD` request to `json.geoiplookup.io` and a fetch of its `/api` page; `gh issue view` on the nine issues.
- Not done: no Maven build or compile (the "does not build" statements come from missing coordinates, moved packages and absent artifacts, not from a failed compile); no browser rendering of any widget; no search for third-party downstream consumers; the licence statements are from GitHub metadata and local `LICENSE` files, not legal review.
- Dispositions are recommendations for the project maintainers; the owner of the repositories decides whether to record them.
