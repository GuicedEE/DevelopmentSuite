# Audit E - Project 11 qualification (Angular generator family, java-generator, easing)

All eight modules were committed with subjects ending `[skip ci]` and pushed to `origin master`. Test counts come from a final `mvn -o clean verify` per module (0 failures, 0 errors, 0 skips everywhere).

| Module (ticket) | Final SHA | Tests (run/fail/err/skip) | Disposition |
|---|---|---|---|
| easing (#164) | ab95353 | 23/0/0/0 (was 1) | READY |
| tsclient (#160) | 47732e4 | 219/0/0/0 (was 215) | READY-WITH-GAPS |
| angular (#161) | dc4c1d6 | 177/0/0/0 (was 173) | READY-WITH-GAPS |
| angular-material (#181) | e423567 | 68/0/0/0 (was 2) | READY-WITH-GAPS |
| angular-forms (#182) | 916920a | 20/0/0/0 (was 1) | READY |
| angular-graphql (#199) | b5b0be4 | 36/0/0/0 (was 20) | READY-WITH-GAPS |
| java-generator (#200) | e33aa9f | 49/0/0/0 | READY |
| java-generator-client (#201) | 1493539 | 28/0/0/0 (was 3) | READY |

## Versions (npm checked 2026-12-09)
- **angular / tsclient**: `@angular/build` and `@angular/cli` 22.2.4 -> **22.3.0** (latest), `@angular-devkit/architect` 0.2202.4 -> **0.2203.0** (latest). The pins live in tsclient `AngularToolchainVersions`.
  - Verified in scratch dirs with `--ignore-scripts`: strict peer resolution passes with Angular 22.3.2 and TypeScript 6.0.3, and `npm audit` reports 0 vulnerabilities. 22.2.4 still reports the Vite advisories (1 high, 1 low). The old 22.2.5 WASM peer conflict is gone.
  - `ANGULAR` stays `^22.0.0`, which resolves to 22.3.2 (latest).
  - TypeScript stays `~6.0.0`; latest is 7.0.2, but `@angular/build` 22.3.0 declares the peer range `>=6.0 <6.1`. This is blocked by Angular.
  - Not bumped, with latest in brackets: zone.js ~0.15.0 [0.16.3, peer-allowed by Angular 22], uuid ^11.1.0 [14.0.3, `v4` export confirmed], the karma/jasmine scaffold [@types/jasmine and jasmine-core 7.x], eslint ^9 [10.x]. These are lint/test scaffolding or unvalidated at runtime, and no production build could be run offline. The lint dependency chain also shows moderate `minimatch` advisories regardless of version.
  - `APPLICATION_TOOLCHAIN_STATUS.md` in angular records the new selection.
- **easing**: `jquery.easing` 1.4.1 is already latest (BSD-3-Clause). Enum names were checked against the 1.4.1 source: every `easeIn*`, `easeOut*` and `easeInOut*` constant matches a function it defines.
  - `linear` and `swing` come from jQuery core. `slide`, `fadeIn`, `fadeOut` and `Unset` are not easing functions; they are kept because toastr (`showMethod`) and jq-layout (`fxName`) use them in the same option slot. They are now documented as such.
  - I added the missing `jswing` constant.
  - Dependents toastr, jq-layout, jquery-ui, easy-pie-chart and webawesome only use the Java enum; none of them declares the npm package.
  - The `@NgScript` path is now `node_modules/jquery.easing/jquery.easing.min.js`, the convention the other plugins use. `@angular/build` 22.3 also resolves the old bare form, so the old path was not strictly broken.
- **angular-material**: `@angular/material`, `@angular/cdk` and `@angular/animations` are already latest (22.3.2, MIT). The fonts were Google CDN links; they are now the npm packages `@fontsource/roboto` ^5.3.1 (OFL-1.1) and `material-icons` ^1.13.14 (Apache-2.0), wired through `@NgStyleSheet`. NOTICE is updated, `pluginStatus` is now Released.
- **angular-graphql**: apollo-angular ^14.2.0 (latest 14.2.0) and @apollo/client ^4.2.3 (latest 4.3.9, caret-covered) are fine. `graphql` is ^16.9.0 while latest is 17.1.0; the peer ranges allow 17, but the repo's `angular22-graphql.mjs` validation executes downloaded packages, so I did not run it and did not upgrade.
- **angular-forms, java-generator, java-generator-client**: no npm libraries of their own. NOTICE is correct.
- No jdk8, jdk11, jre or bower leftovers in any of the eight modules.

## Defects found and fixed
- **angular-material**:
  - `MatAccordionPanel` and `MatTablePaginator` rendered bare `disabled`, `expanded`, `hideToggle` and `showFirstLastButtons` attributes even when the value was false. Angular reads a bare attribute as true.
  - `MatProgressBar` only rendered `[value]`, `[bufferValue]` and `[color]` when the text was literally "value", "bufferValue" or "color".
  - `MatInputNative` called `removeAttribute("matInput ")` with a trailing space, so both directives rendered.
  - `MatTable.constructorBody()` emitted `new MatTableDataSource(this.null)` when no data source was set.
  - `MatAutoComplete` threw a NullPointerException without a data provider and rendered `@for (... of null)`.
  - `MatDialog.renderOpenMethod`: the "no result handler" branch was unreachable (it tested a constant) and could throw on a null host. Rewritten to branch on `performWithResult`.
  - `MatIcon` and `MatButton` could not be used as form-field suffixes; they now implement `MatFormFieldChildren`.
- **angular-forms**: `AngularFormMessage.init` threw a NullPointerException unless `setError` was called; it now falls back to the validation it was created with.
- **angular**: the two AssetManager tests were vacuous (silently skipped when no app was found, with `assertTrue(true)`). They are replaced by 8 real tests over annotation fixtures, covering:
  - ordering by `sortOrder`;
  - named duplicates (last value wins, first position kept);
  - `replaces` handling;
  - app stylesheets appended under `public/assets/`;
  - idempotency;
  - the generated `angular.json` `scripts` and `styles` arrays in the build and test targets.

  I also added routing-options rendering tests and toolchain pin tests (the dependency map and the full-tooling pins).

## API and setters
- **Fixed**:
  - angular: `RoutingModuleOptions` is now `<J extends ...>` (2 setters).
  - angular-material: `MatProgressBar` is now self-typed and its 4 subclasses are parameterised (4 setters). `MatDialog` lombok void setters are replaced by explicit `J` setters (4). Lombok `@Setter` void setters on `MatAccordion`, `MatAccordionPanel`, `MatOption`, `MatChipGrid`, `MatAutoComplete` and `MatDialogHeader` are chained (about 19).
  - easing: `JQAnimationsFeature` is now generic with 3 `J` setters.
- **Remaining**: 3 in angular (`AngularRoutingModule.setApp` x2 and `EnvironmentModule.setEnvironmentOptions`) and 4 in tsclient (`*Configuration.setRootComponent`). All are on non-generic leaf or internal holder classes, so I left them.

## Javadoc gap (public methods and constructors without Javadoc, measured by a regex over `src/main`)
| Module | Methods | Constructors | Accessors (get/set/is) |
|---|---|---|---|
| tsclient | 297 of 298 | 21 | 39 of 39 |
| angular | 103 of 194 | 20 | 41 of 60 |
| angular-material | 31 of 82 | 38 | 13 of 62 (the rest are Lombok-generated) |
| angular-forms | 4 | 0 | 0 |
| java-generator | 11 (overrides) | 0 | n/a |
| java-generator-client | 1 | 0 | n/a |
| angular-graphql | 1 | n/a | n/a |
| easing | 4 | 0 | 0 |

Documented this pass: 33 material and 7 forms accessors via script, hand-written docs for the forms API, the java-generator-client API (about 30), the java-generator IO and files API, and the easing accessors. Not done: tsclient (mostly interface default and utility methods) and angular's generator internals.

## Remaining gaps and notes
- **angular-material**: `MatChipAutoComplete` still generates TypeScript that references application-specific members (`staffList`, `staffTimesheetCreateData`). It only compiles in an app that provides them; I documented the limitation in Javadoc and did not redesign it. Several components also lack class-level docs.
- **angular-material**: the mixed `bare` vs `node_modules/` script spellings in other plugins are outside my modules. jquery-ui, bootstrap and popper use bare specifiers, which Angular 22.3 resolves, so nothing is broken.
- **easing**: `JQEasingEffects.Unset` serialises as the string "Unset", which is not a jQuery easing. I left it because dependents may rely on it.
- **angular-graphql**: no strong-negative test of Apollo 4 runtime semantics is possible offline.
- Source files in easing and a few others still carry old GPL-3 header comments while the module is declared Apache-2.0. Not changed; the owner should decide whether to relicense the headers.
- `mvn install` of tsclient failed once on a jar locked by another process. The earlier install had already provided the 22.3.0 constants, and the clean angular run was green against them.
