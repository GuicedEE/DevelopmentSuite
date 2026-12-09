# Audit A: aggrid, aggrid-enterprise, agcharts, agcharts-enterprise, chartjs

All five repos committed with `[skip ci]` and the Claude trailer, pushed to master (no force). Test counts are from a final `mvn -o test` (tests/fail/err/skip). No Angular/browser build was available, so runtime rendering of the wrappers is unverified.

| Plugin (ticket) | Commit | Tests | Versions | Non-J setters | Javadoc gap (undocumented / methods; accessors) | Disposition |
|---|---|---|---|---|---|---|
| aggrid (#170) | be2bb40 | 29/0/0/0 (was 12) | ag-grid 35.0.0 -> ^36.3.0 (upgraded) | 2 remaining (final `LocaleText`) | 1011/1468; 946 accessors | READY-WITH-GAPS |
| aggrid-enterprise (#171) | 71d6f1e | 81/0/0/0 | ag-grid-enterprise -> ^36.3.0, ag-charts-enterprise -> ^14.3.0 (upgraded) | 30 fixed, 167 remaining | 447/531; 420 accessors | READY-WITH-GAPS |
| agcharts (#159) | 0493e8d | 22/0/0/0 (was 4) | ag-charts-community 13.1.0 -> ^14.3.0 (upgraded) | 0 | 1601/1672; 1577 accessors | READY-WITH-GAPS |
| agcharts-enterprise (#172) | 0d56e45 | 145/0/0/0 | ag-charts-enterprise -> ^14.3.0 (upgraded) | 0 (5 chart classes made generic) | 525/1563; 515 accessors | READY-WITH-GAPS |
| chartjs (#165) | 83202e1 | 37/0/0/0 (was 1 vacuous) | chart.js ^4.5.1 -> ^4.6.3, ng2-charts ^10 -> ^11 (upgraded) | 318 remaining (of 421) | 190/954; 151 accessors | READY-WITH-GAPS |

## Per-plugin work

**agcharts.** Dependencies are now `ag-charts-community`, `ag-charts-angular`, `ag-charts-locale` at ^14.3.0; `ag-charts-enterprise` is removed from this community module (and from NOTICE and Javadoc explains why). Fixed a real defect class: scatter, bubble, marker series and `AgLocaleOptions` failed Jackson 3 serialisation ("Multiple fields representing property"); each now has one explicit raw-JSON property (`shape`, `localeText`). Adapted AG Charts 14 breaking change: `legend.item.padding` added, `paddingX/Y` deprecated and folded into it. `AgTimeInterval` made generic. New tests: page configurator, component, and an options sweep over all `target/classes` option classes (verified to fail without the fix).

**agcharts-enterprise.** Version bump. Five chart classes (BoxPlot, Histogram, RangeArea, RangeBar, Waterfall) were non-generic; now `<J extends X<J>> extends AgChart<J>`. `module-info` was missing `exports`/`opens` for `options` (broke reflection); fixed. AG Charts 14 heatmap: `colorScale` (`AgColorScale`, `AgColorScaleStop`) added, `colorRange` deprecated and mapped onto it; existing heatmap test updated. New tests: configurator, component, serialisation sweep. NOTICE unchanged (commercial licence wording kept).

**aggrid.** Upgraded to 36.3.0. `AgGrid` now emits `rowData` via the JavaScriptPart serialiser and emits `getRowId` only when a field name is set; `addRowData` is null-tolerant. `HeaderComponentParams` made generic. `AgGridOptionsLegacy` deprecated and its three duplicate `infinite*` properties ignored (they broke serialisation). New tests: component, configurator, options sweep. Note `columnDefs`/`rowData` in `AgGridOptions` are intentionally `@JsonIgnore` (TS component fields).

**aggrid-enterprise.** Upgraded to 36.3.0 and pinned to the same charts version as agcharts-enterprise (a test enforces consistency). `setEnterpriseLicenseKey` is now null/blank safe and escapes quote/backslash. 30 setters across 8 files converted to `J` by a verified script. New tests: configurator (licence injection, version consistency), component, serialisation sweep. NOTICE unchanged.

**chartjs.** Upgraded dependency declarations. Chart.js 2 vs 4 fixes: `horizontalBar` replaced by `type: bar` + `options.indexAxis: y` (BarChart, MixedChart); `plugins` now emitted (legend, title, tooltip mirrored under `options.plugins`, caller map wins); `parsing` no longer forced false. `isDrawable()` null-guarded in 7 chart classes. Vacuous `ChartJSTest` deleted; replaced by configurator, component, serialisation tests and a model sweep (60+ classes); the per-chart-type `ChartTest` now asserts serialised output, and asserts rejection for undrawable random data (previously flaky). README and pom description rewritten (README still listed the old `be.ceau` coordinates and 2.6.0). Flattened publication POM builds (`mvn -o install` success).

## Cross-cutting findings

- **Duplicate ag-charts-enterprise.** `AngularAppSetup.processTsDependencies` uses `putIfAbsent` by package name, so whichever configurator scans first wins. Previously agcharts (community) and aggrid-enterprise both declared it at different versions. Now only the two enterprise modules declare it, at the same ^14.3.0, and a test guards that.
- **Jackson 3 duplicate-property class** (is-getters, `@JsonIgnore` on only one accessor) was present in agcharts, aggrid legacy options, chartjs `parsing`; sweeps now guard all five modules.
- **Pairing.** AG Grid 36 with AG Charts 14 upgraded together. Field-level diff found only three charts-side removals, all adapted. Enum value changes were not verified without a browser/Angular build.
- **npm tarballs** were unpacked into scratch dirs with `--ignore-scripts`; none executed.

## Gaps and blockers (none block release)

- **Setters returning non-`J`:** aggrid-enterprise 167 and chartjs 318, all in final classes or non-generic leaf holders (`implements IFoo<Self>`, nested static holders, concrete chartjs classes like `Tooltips`, `Callbacks`, `Line`, `Point`). Converting changes public signatures in bulk; left for a deliberate API break.
- **Javadoc:** about 3,500 undocumented public accessors across the five modules (aggrid 946, aggrid-enterprise 420, agcharts 1577, agcharts-enterprise 515, chartjs 151). Not hand-written, to avoid inventing behaviour; only new classes carry Javadoc.
- **chartjs residual:** `scales` still uses the Chart.js 2 `xAxes`/`yAxes` array shape and v2 element/tick naming; root-level legend/title emission is kept alongside the new `plugins` copy. Needs a dedicated migration to be accurate for Chart.js 4. No Angular rendering test exists.
- **aggrid-enterprise** retains stale AG Grid options at the field level (not removed, risk of breaking API); `mvn -o install` of aggrid hit a locked `.m2` jar once (environmental, `mvn test` passes).
