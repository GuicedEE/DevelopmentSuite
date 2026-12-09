# JWebMP test-quality evidence matrix

Evidence for [Project 11](https://github.com/orgs/GuicedEE/projects/11) (DevelopmentSuite #65 and #67). Reactor run on DevelopmentSuite master at the commit that adds this file: Java 25, Maven 4.0.0-rc-7, `mvn -o -Pjwebmp-boms,jwebmp test`, run serially. The run executed **3,053 tests with 0 failures and 0 errors** across all 64 modules (3 skipped in total). Per-family detail, version changes, defects fixed and quantified Javadoc and setter gaps are in [jwebmp-test-quality-audit](jwebmp-test-quality-audit/). Retired and consolidated plugins are in [the porting matrix](jwebmp-porting-matrix.md) and their qualification tickets are closed as not planned.

Plugin counts are the executed tests of each module. The status is the board status when this file was written: Done means accepted by the owner; In Review means the evidence is posted and awaits acceptance; In Progress and Blocked have open items listed on the ticket.

| Plugin | Ticket | Commit | Tests | Board status |
| --- | --- | --- | --- | --- |
| agcharts | #159 | `0493e8d` | 22 | In Review |
| agcharts-enterprise | #172 | `0d56e45` | 145 | In Review |
| aggrid | #170 | `be2bb40` | 29 | In Review |
| aggrid-enterprise | #171 | `71d6f1e` | 81 | In Review |
| angular | #161 | `dc4c1d6` | 177 | In Review |
| angular-file-upload | #205 | `3dbc116` | 26 | Done |
| angular-forms | #182 | `916920a` | 20 | In Review |
| angular-graphql | #199 | `b5b0be4` | 36 | In Review |
| angular-material | #181 | `e423567` | 68 | In Review |
| angular-maven-plugin | #282 | `02b8ca1` | 59 | In Progress |
| bootstrap | #177 | `f343dfe` | 231 | In Review |
| c3 | #187 | `53bcc34` | 31 | Blocked |
| chartjs | #165 | `83202e1` | 37 | In Review |
| d3 | #188 | `640e62f` | 8 | In Review |
| datatables | #180 | `1fb8f89` | 46 | In Review |
| easing | #164 | `ab95353` | 23 | In Review |
| easy-pie-chart | #190 | `884347d` | 30 | In Review |
| fontawesome | #162 | `98f2627` | 24 | In Review |
| fontawesome-pro | #163 | `a9fc3a1` | 13 | In Review |
| fullcalendar | #166 | `f2c5fd6` | 51 | In Review |
| fullcalendar-pro | #167 | `6748c0f` | 19 | In Review |
| globalize | #178 | `2b39924` | 9 | In Review |
| glyph-icons | #189 | `9d37528` | 9 | In Review |
| ion-range-slider | #243 | `359f103` | 19 | Done |
| ionicons-plugin | #244 | `e38aba1` | 30 | Done |
| java-generator | #200 | `e33aa9f` | 49 | In Review |
| java-generator-client | #201 | `1493539` | 28 | In Review |
| jq-layout | #246 | `54fe52f` | 27 | Done |
| jqplot | #192 | `471568e` | 34 | In Review |
| jquery | #175 | `b807baa` | 9 | In Progress |
| jquery-ui | #176 | `e8d4aba` | 37 | In Progress |
| jstree-plugin | #255 | `88384b7` | 41 | Done |
| leaflet | #258 | `a7deab5` | 35 | Done |
| local-storage | #197 | `283d50c` | 24 | In Review |
| markdown | #174 | `e3f217d` | 41 | In Review |
| material-design-icons | #186 | `a783fd4` | 10 | In Review |
| material-icons | #185 | `3c28769` | 16 | In Review |
| ng-select | #263 | `6942585` | 9 | Done |
| ngx-color-picker | #265 | `67e2485` | 7 | Done |
| pace-plugin | #266 | `9317ca6` | 17 | Done |
| plus-as-tab | #196 | `c615c72` | 8 | In Review |
| prettify | #194 | `efa57dc` | 18 | In Progress |
| prism | #173 | `c30898b` | 24 | In Review |
| quick-forms | #269 | `04d3609` | 34 | Done |
| quick-forms-annotations | #270 | `7026ebc` | 8 | Done |
| session-storage | #198 | `dd4e519` | 20 | In Progress |
| simple-bar | #273 | `1e2e0fc` | 15 | Done |
| skycons | #191 | `dffff49` | 9 | In Review |
| toastr | #193 | `be0b1d6` | 4 | In Progress |
| tsclient | #160 | `47732e4` | 219 | In Review |
| waves-effect | #179 | `49cab1a` | 15 | In Review |
| waypoints | #195 | `7cce662` | 6 | In Review |
| weather-icons | #183 | `04f5e70` | 14 | In Review |
| webawesome | #168 | `176176c` | 537 | In Review |
| webawesome-pro | #169 | `76f6dbd` | 83 | In Review |

## Known open items

- **themify-icons:** retired by the owner (no official npm package); removed from the reactor and BOM and the repository archived.
- **c3:** blocked on an upstream release that supports d3 6 and later (c3 0.7.20 peers on d3 5); d3 stays on the latest release by owner decision.
- **jquery-ui:** the other feature classes probably share the render-during-construction defect that was fixed for accordion and autocomplete; Core's eager render in `addFeature()` is the underlying cause.
- **toastr, prettify, session-storage, jquery, angular-maven-plugin:** defects and unverified behaviour listed on their tickets.
- **Not verified anywhere:** emitted JavaScript and Angular output in a real browser or production Angular build.
- **Javadoc and non-`J` setters:** quantified per module in the audit reports; not hand-written to avoid inventing behaviour.
