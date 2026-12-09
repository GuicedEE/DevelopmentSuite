# JWebMP test-quality evidence matrix

Evidence for [Project 11](https://github.com/orgs/GuicedEE/projects/11) (DevelopmentSuite #65 and #67). Reactor run on DevelopmentSuite master at the commit that adds this file: Java 25, Maven 4.0.0-rc-7, `mvn -o -Pjwebmp-boms,jwebmp test`, run serially. The run executed **3,157 tests with 0 failures and 0 errors** across all 64 modules (4 skipped in total). Per-family detail, version changes, defects fixed and quantified Javadoc and setter gaps are in [jwebmp-test-quality-audit](jwebmp-test-quality-audit/). Retired and consolidated plugins are in [the porting matrix](jwebmp-porting-matrix.md) and their qualification tickets are closed as not planned.

Plugin counts are the executed tests of each module. The status is the board status when this file was written: Done means accepted by the owner; In Review means the evidence is posted and awaits acceptance; In Progress and Blocked have open items listed on the ticket.

| Plugin | Ticket | Commit | Tests | Board status |
| --- | --- | --- | --- | --- |
| agcharts | #159 | `0493e8d` | 22 | Done |
| agcharts-enterprise | #172 | `0d56e45` | 145 | Done |
| aggrid | #170 | `be2bb40` | 29 | Done |
| aggrid-enterprise | #171 | `71d6f1e` | 81 | Done |
| angular | #161 | `131ccfd` | 177 | Done |
| angular-file-upload | #205 | `3dbc116` | 26 | Done |
| angular-forms | #182 | `916920a` | 20 | Done |
| angular-graphql | #199 | `b5b0be4` | 36 | Done |
| angular-material | #181 | `e423567` | 68 | Done |
| angular-maven-plugin | #282 | `in tree` | 84 | In Review |
| bootstrap | #177 | `692ab55` | 231 | Done |
| chartjs | #165 | `83202e1` | 37 | Done |
| d3 | #188 | `640e62f` | 8 | Done |
| datatables | #180 | `f2a7e62` | 46 | Done |
| easing | #164 | `6dd2d3d` | 23 | Done |
| easy-pie-chart | #190 | `884347d` | 30 | Done |
| fontawesome | #162 | `2e510b5` | 24 | Done |
| fontawesome-pro | #163 | `8b65dc2` | 13 | Done |
| fullcalendar | #166 | `2c377f5` | 51 | Done |
| fullcalendar-pro | #167 | `a07f999` | 19 | Done |
| globalize | #178 | `2b39924` | 9 | Done |
| glyph-icons | #189 | `9d37528` | 9 | Done |
| ion-range-slider | #243 | `cfc21cf` | 19 | Done |
| ionicons-plugin | #244 | `e38aba1` | 30 | Done |
| java-generator | #200 | `e33aa9f` | 49 | Done |
| java-generator-client | #201 | `1493539` | 28 | Done |
| jq-layout | #246 | `78d0c19` | 27 | Done |
| jqplot | #192 | `471568e` | 34 | Done |
| jquery | #175 | `a87753b` | 11 | In Review |
| jquery-ui | #176 | `c85ff76` | 84 | In Review |
| jstree-plugin | #255 | `c823495` | 41 | Done |
| leaflet | #258 | `9daa116` | 35 | Done |
| local-storage | #197 | `c6e60f1` | 25 | Done |
| markdown | #174 | `e3f217d` | 41 | Done |
| material-design-icons | #186 | `a783fd4` | 10 | Done |
| material-icons | #185 | `3c28769` | 16 | Done |
| ng-select | #263 | `6942585` | 9 | Done |
| ngx-color-picker | #265 | `67e2485` | 7 | Done |
| pace-plugin | #266 | `e08f9c1` | 17 | Done |
| plus-as-tab | #196 | `c615c72` | 8 | Done |
| prettify | #194 | `90ce6c4` | 34 | In Review |
| prism | #173 | `c30898b` | 24 | Done |
| quick-forms | #269 | `7a991c5` | 35 | Done |
| quick-forms-annotations | #270 | `a058416` | 8 | Done |
| session-storage | #198 | `672857f` | 28 | In Review |
| simple-bar | #273 | `1e2e0fc` | 15 | Done |
| skycons | #191 | `dffff49` | 9 | Done |
| toastr | #193 | `a1dd796` | 15 | In Review |
| tsclient | #160 | `47732e4` | 219 | Done |
| waves-effect | #179 | `49cab1a` | 15 | Done |
| waypoints | #195 | `7cce662` | 6 | Done |
| weather-icons | #183 | `04f5e70` | 14 | Done |
| webawesome | #168 | `176176c` | 537 | Done |
| webawesome-pro | #169 | `76f6dbd` | 83 | Done |

## Browser verification

Real Chrome, local, Windows, Node 26 with `playwright-core` driving the installed Chrome. Two kinds of evidence:

1. **Plugin specs** (`<plugin>/src/test/browser/*.spec.mjs`, harness in [JWebMP/Test-Library `browser/`](https://github.com/JWebMP/Test-Library/tree/master/browser)). A Java test renders a page through the plugin's public API and writes it with `BrowserFixture`, with the npm packages the plugin's `@TsDependency` annotations declare; the spec serves exactly that page with exactly those packages and drives it in Chrome. Run `mvn -o test` then `node JWebMP/testlib/browser/run.mjs <plugin dir>`. All specs passed in one run: **297 specs across 28 plugins, 0 failures**.
2. **Packaged Examples checks** (JWebMP/Examples): the community gallery and data pages (module-path launch of the packaged showcase) and the real Angular production build of the catalog (`ng build`) with its GraphQL, Material, forms and Java-generator interactions. All passed locally at these plugin commits.

The reactor run after these changes: 3,294 tests, 0 failures, 0 errors, 5 skipped (serial `mvn -o -Pjwebmp-boms,jwebmp install`).

| Plugin | Commit | Chrome specs | Defects the browser checks found (all fixed) |
| --- | --- | --- | --- |
| agcharts | `8d12a5c` | 8 | No chart could render (no AG Charts module registered); chart-level `data` was emitted wrapped and ignored; sharing an app with AG Grid gave duplicate boot identifiers (imports now aliased); the generator never rendered `@NgBootConstructorBody` (fixed in Angular `04cacec`) |
| aggrid | `bafa912` | 6 | Deprecated `rowSelection: "multiple"` string replaced by the AG Grid 36 object (warning #306 and an overlay) |
| bootstrap | `38361f9` | 10 | Bootstrap 4 `data-*` attributes rendered (ignored by 5.3.9) now `data-bs-*`; dropdown toggle structure; `BSToast` initialiser bound to a stale id; ~290 class constants renamed to Bootstrap 5 names |
| chartjs | `d71d98f` | 9 | Chart.js 2 `scales` shape (`xAxes`/`yAxes`) was ignored by Chart.js 4; options now emit `scales.x/y/r` |
| d3 | `1d68389` | 5 | none found |
| datatables | `c14c0a2` | 10 | `columnDefs` entries were serialised into the positional `columns` array |
| easing | `3ab8578` | 6 | An `Unset` option threw a TypeError; jquery plugin dependency missing |
| easy-pie-chart | `27287a4` | 9 | Easing was emitted as a string so the chart drew nothing (NaN arc) |
| fontawesome | `7babb2b` | 5 | A null icon threw; legacy icons lacked their free package dependency |
| fullcalendar | `ad0db76` | 17 | Default on-load options were not valid JSON; a bad refresh wiped all events; event click/drop/resize sent UTC instants; event-receive converted the wrong payload; named time zones silently fell back to UTC |
| globalize | `1b40b94` | 8 | none found (1.x runtime only; CLDR loader and the jQuery UI spinner culture path documented as not working) |
| glyph-icons | `6f57b7f` | 3 | none found |
| jqplot | `1ecc92a` | 3 | The window-resize handler called a method that does not exist; the jquery plugin dependency was missing |
| jquery | `1c5b7b2` | 6 | none found |
| jquery-ui | `8098866` | 55 | `setInput` (two variants), `dialogClass`, `tooltipClass`, datepicker, slider ranges, `JQUIMenuItem`, an accordion NPE |
| markdown | `29f7774` | 13 | `setKatex(true)` rendered nothing: `marked-katex-extension` was not declared |
| material-design-icons | `df808ee` | 4 | Some ligatures resolved to blank glyphs in the Outlined theme |
| material-icons | `0f43c6f` | 3 | none found |
| plus-as-tab | `58f11b1` | 14 | Description wrongly claimed the key clicks or submits |
| prettify | `16acfa6` | 14 | Chrome turns the `<?prettify?>` processing instruction into a node, breaking highlighting; non-core language handlers were not loaded |
| prism | `1ccaaab` | 15 | none found (registers no Prism loading; reported) |
| quick-forms | `7a991c5` | 6 | `@EmailField` omitted Angular's `email` validator attribute, so a malformed address left the form valid and the submit button enabled (the template is compiled with Angular's JIT compiler in Chrome) |
| skycons | `0867c0b` | 6 | A per-icon colour was ignored; every icon drew in the default colour |
| toastr | `4b4fbd7` | 11 | Numeric options were emitted as strings (jQuery fell back to 400 ms); jquery dependency missing |
| waves-effect | `cf3dccf` | 12 | A blank or null selector threw and stopped the page script |
| waypoints | `6e3cc0f` | 12 | jquery dependency missing |
| weather-icons | `5622cab` | 5 | none found; every `WeatherIcon` constant draws a glyph from the loaded font |
| webawesome | `de1bddc` | 22 | Ten components emitted attributes renamed or removed in Web Awesome 3.15 |

Not verified in a browser, by design or by rule:

- **Licensed lanes** (`aggrid-enterprise`, `agcharts-enterprise`, `fullcalendar-pro`, `fontawesome-pro`, `webawesome-pro`): need the owner's approved fixtures and keys. `tools/verify-licensed-browser.py` and the `licensed-data` verifier in Examples are the approved runners; they have not been run. `agcharts-enterprise` received the same module-registration fix as `agcharts` from the public package's exports, without a licensed run.
- **Angular-only wrappers:** chartjs (ng2-charts), datatables, aggrid and agcharts wrappers, FullCalendar's Angular wrapper, the `ngb*` Bootstrap components, local-storage and session-storage (a generated `SocketClientService` call) cannot run in a plain fixture; the specs drive the real libraries with the plugin's rendered output and the Examples checks cover the Angular paths they reach. Storage lifetime and isolation across tabs and contexts is proven by the Examples gallery; unsupported-storage and malformed stored-key behaviour in the browser is not.
- **Design items reported, not changed:** toastr `escapeHtml` defaults to false; globalize ships no CLDR loader; about 125 Bootstrap constants name classes with no Bootstrap 5 equivalent (ledger in the bootstrap repo); event setters of 53 Web Awesome sites render inert attributes; `AgGridOptions` flattens `rowSelection` sub-options.
- **Website:** verified locally on 2026-12-09 (Website `8f273bb`): the catalogue now matches the BOM (59 entries, a page each), the Angular build passes and all 439 routes render without page or console errors (`testlib/browser/website-sweep.mjs`). Not verified: the Docker image step, the Java server and event bus (the bundle was served statically), and catalogue upstream versions against the npm registry. The run also found and fixed a generator gap: `@NgBootConstructorBody`, `@NgBootConstructorParameter` and `@NgBootGlobalField` were never rendered (Angular `04cacec`).
- **CI:** the Examples workflow still launches on the classpath and needs the GuicedEE 2.7 snapshots on guiced.net; the checks above were run locally.

## Known open items

- **c3:** retired by owner decision. The last upstream release is 0.7.20 (June 2022) and it peers on d3 5, so it cannot follow d3 on the latest release. #187 is closed as No Action and the plugin is removed from the reactor, the BOM, the examples and the website; the repository is archived.
- **themify-icons:** retired by the owner (no official npm package); removed from the reactor and BOM and the repository archived.
- **jqxwidgets-plugin:** retired by the owner on 2026-12-10. jQWidgets is still maintained (npm `jqwidgets-scripts` 27.2.1) but under its own licence with paid widget families, the vendor now recommends Smart UI, and the plugin is a 2017 code base bundling an old proprietary copy; it was never part of the reactor or BOM and its repository is already archived. Replacements are listed in the plugin pins document.
- **Core:** the render-during-construction defect that jquery-ui, jqplot and easy-pie-chart work around is filed as [JWebMP/Core#16](https://github.com/JWebMP/Core/issues/16).
- **Browser verification:** see the section above; licensed lanes and the Angular-only paths are listed there as not verified.
- **Javadoc and non-`J` setters:** quantified per module in the audit reports; not hand-written to avoid inventing behaviour.
- **FullCalendar licensing:** resolved on 2026-12-10 (`fullcalendar` `4d91eda`): the Apache-2.0 plugin declared `@fullcalendar/adaptive` and `@fullcalendar/scrollgrid` and imported `scrollGridPlugin`, all Premium; they are removed, only the ten MIT Standard packages remain, Premium stays in `full-calendar-pro`, and `FullCalendarLicensingTest` guards the split.
- **Licensing:** the GPL-3 file headers of the supported modules were replaced with Apache-2.0 (the owner's own copyright lines kept); retired plugins were not touched.
