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
| c3 | #187 | `53bcc34` | 31 | Blocked |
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
| quick-forms | #269 | `04d3609` | 34 | Done |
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

## Known open items

- **c3:** blocked on an upstream release that supports d3 6 and later (c3 0.7.20 peers on d3 5); d3 stays on the latest release by owner decision.
- **themify-icons:** retired by the owner (no official npm package); removed from the reactor and BOM and the repository archived.
- **Core:** the render-during-construction defect that jquery-ui, jqplot, c3 and easy-pie-chart work around is filed as [JWebMP/Core#16](https://github.com/JWebMP/Core/issues/16).
- **Not verified anywhere:** emitted JavaScript and Angular output in a real browser or production Angular build; the roll-up tickets in the plugin repositories ask for those checks.
- **Javadoc and non-`J` setters:** quantified per module in the audit reports; not hand-written to avoid inventing behaviour.
- **Licensing:** the GPL-3 file headers of the supported modules were replaced with Apache-2.0 (the owner's own copyright lines kept); retired plugins were not touched.
