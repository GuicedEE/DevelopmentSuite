# Audit B: fullcalendar, fullcalendar-pro, datatables, d3, easy-pie-chart

All five committed and pushed to master with `[skip ci]` subjects and the Co-Authored-By trailer. No force-push, no `--no-verify`. `logs/` and `target/` not committed. Counts below come from a final `mvn -o test` (datatables from `mvn -o verify`, which builds the flattened POM).

| Plugin (ticket) | Pinned commit | Tests / fail / err / skip | Disposition |
|---|---|---|---|
| fullcalendar (#166) | f2c5fd6a048c0d35092f169c213d3e33481c7a96 | 51 / 0 / 0 / 0 | READY-WITH-GAPS |
| fullcalendar-pro (#167) | 6748c0f4cf1e96284ea14386285c36b42a48b88b | 19 / 0 / 0 / 0 | READY-WITH-GAPS |
| datatables (#180) | 1fb8f899fbe7ce5f5994ae6f72adfeb7b493a93f | 46 / 0 / 0 / 0 | READY-WITH-GAPS |
| d3 (#188) | 640e62f69e90d74ce75e6b442b1f798b27ea7604 | 8 / 0 / 0 / 0 | READY |
| easy-pie-chart (#190) | 884347d9c2ddb3ce5ed350a6c0b2d0649720b85d | 30 / 0 / 0 / 0 | READY |

Tests assert generated output (package.json via AngularAppSetup, `renderClassTs()`, AssetManager scripts), module `provides`, NOTICE parity and websocket receiver registration, plus negative and boundary cases. No `jdk8/jdk11/jre*` dirs or obsolete manifests existed in any of the five.

## fullcalendar (#166)
- Versions: 6.1.21 to **6.1.22** (12 packages, all `^6.1.22`, the newest 6.x). FullCalendar 7 not adopted. It is a different architecture (no wrapper mapping), recorded as a blocker.
- Setters: 174 non-fluent setters made generic (`J`); 0 remaining. Raw references became `X<?>`. `INgDataType` holders (EventsList, ResourceItemsList, ResourceItem) cannot be genified because `@NgDataTypeReference` rejects raw generic class literals; they hold no public non-J setters.
- Javadoc gap: 196 undocumented public members to 0. Class Javadoc added.
- Tests 51 (was weak), including component, options, views and the three event types.
- Metadata: pom name and description set, README version text fixed.
- Open defect (not fixed): click, drop, select and similar event handlers throw NPE when `infoObj` is missing from the payload. The date-click handler is null-safe. Cheap to fix but changes handler semantics, so left for the owner.

## fullcalendar-pro (#167)
- Versions: Premium packages (adaptive, resource-daygrid, resource-timegrid, resource-timeline) to **`^6.1.22`**, matching the base plugin.
- NOTICE kept: states a separate Premium licence is required. A test asserts every declared package is listed in NOTICE with `SEE LICENSE IN LICENSE.md`.
- Strengthened from 1 vacuous test to 19: page configurator (5), component behaviour incl. websocket receiver response (11), Angular output (3). The old vacuous test was deleted.
- Defects fixed: plugin name, dependency ids, subtitle, categories, description and download URL in `@PluginInformation` were wrong; pom name and description were wrong.
- Setters: 0 violations. Javadoc gap: all public getters and setters now documented.
- Gap: the 6.x Premium line is tri-licensed; no runtime verification of Premium features was possible without a licence key.

## datatables (#180)
- Versions: stays on **DataTables 2.x**. All 33 declared npm ranges were checked against the registry: every one is at the newest release within its range (core 2.3.8). **DataTables 3.x is blocked**, not adopted. Reasons: it is a whole-ecosystem major (about 30 theme and extension packages must move together), runtime behaviour cannot be verified without a browser or Angular build, and the 3.1.6 core typings lack `stripeClasses` which the wrapper exposes. The previous owner deliberately held 2.x and the existing tests assert it.
- NOTICE kept: SearchPanes (`datatables.net-searchpanes-bs5/-dt`) marked as paid DataTables Plus, jszip as dual-licensed (taken under MIT). New tests assert both statements and that NOTICE and `@TsDependency` list exactly the same 33 packages, all caret ranges, only the three core builds carrying an override.
- Setters: 20 violations (19 SearchPanes options plus the 3 DataTables option setters) to 0 non-exempt. The one remaining flagged by the scanner is `DataTablesSortables.setReference`, an enum (exempt).
- Javadoc gap: 39 undocumented public members to 0.
- Defects fixed in server-side request parsing (`DataTableSearchRequest`):
  - the column and order patterns accepted only a single digit, so tables with 10 or more columns silently lost column criteria; now `\d+`.
  - parsed column criteria were never numbered, so every `getColumnNumber()` was 0; now set from the key.
  - `equals()` on both criteria classes compared an Integer with the criteria object (always false); now compares column numbers.
- Tests 22 to 46: page configurator and NOTICE (9), SearchPanes options rendering (7), search request parsing (8).
- Gap: `NumberFormatException` is thrown for a non-numeric paging value (now asserted by a test, behaviour unchanged).

## d3 (#188)
- Versions: declared `^7.9.0` to **`^7.9.2`**. 7.9.2 is the registry `latest` dist-tag (checked), so the owner decision (use latest) holds. Script `node_modules/d3/dist/d3.min.js` added as an `@NgScript` (it was missing, so the dependency installed but never loaded). Plugin version "7.9.2".
- Tests from 1 to 8: configurator annotations and version, bundle script that defines global `d3`, module `provides`, generated package.json and global script list, classpath-scan exclusion.
- pom: name and description added, angular test dependency and surefire argLine.
- Setters / Javadoc: no public setters; class Javadoc rewritten.

## easy-pie-chart (#190)
- Versions: previous to **3.2.0** (newest). Script path corrected to `node_modules/easy-pie-chart/dist/jquery.easypiechart.min.js`.
- Defects fixed:
  - the feature rendered the call as `easyPieChart();` with no options (core `addFeature()` renders eagerly); the feature now clears queries and re-renders on every `renderJavascript()`.
  - the jQuery dependency was not declared (`requires com.jwebmp.plugins.jquery` and the pom dependency added).
  - `LineCapShap` enum added (Butt, Round, Square; the deprecated `Shape` renders "square").
- Setters: all setters in EasyPieChart, EasyPieChartOptions and EasyPieChartAnimations are generic (0 remaining). Javadoc gap closed.
- Tests 5 to 30: component (14), options (8), page configurator (6), Angular output (2).

## Cross-cutting notes
- Flattened publication POM builds (`mvn -o verify`; the "Error fetching link ... Ignored it" line is ambient flatten-plugin noise).
- Not touched: JWebMP Core, other agents' modules, LICENSE files, the DevSuite superproject.
- Residual quantified gaps: fullcalendar event handlers NPE on missing `infoObj` (not fixed); fullcalendar 7 and DataTables 3 majors not adopted (blockers above); Premium and Plus features untestable without paid licences.
