# JWebMP plugin porting matrix

Closeout record for [Project 12](https://github.com/orgs/GuicedEE/projects/12) (DevelopmentSuite #76 and #74). Source pins are in [jwebmp-plugin-pins.md](jwebmp-plugin-pins.md); per-candidate evidence is in [jwebmp-maintenance-audit](jwebmp-maintenance-audit/). Environment for every row: Java 25, Maven 4.0.0-rc-7. Each pinned commit was verified to resolve from its canonical `JWebMP` repository URL in `.gitmodules`.

## Accepted ports

All fourteen are in the `jwebmp` profile and `jwebmp-bom` (see DevelopmentSuite 8eb03d5) and licensed Apache-2.0 with a NOTICE.

| Ticket | Plugin | Repository | Pinned commit | Evidence |
| --- | --- | --- | --- | --- |
| #144 | Ionicons | [JWebMP/JWebMP-IoniconsPlugin](https://github.com/JWebMP/JWebMP-IoniconsPlugin) | `60e19e0edd22` | 30 tests; npm-delivered, `npm audit` clean |
| #146 | Pace | [JWebMP/JWebMP-PacePlugin](https://github.com/JWebMP/JWebMP-PacePlugin) | `52c93102b16c` | 17 tests; Vert.x page test |
| #122 | Ion Range Slider | [JWebMP/JWebMP-Ion-Range-Slider](https://github.com/JWebMP/JWebMP-Ion-Range-Slider) | `1084cb24716d` | 19 tests; browser check on jQuery 4.1 + Migrate 4.0.2 |
| #98 | Ng Select | [JWebMP/JWebMP-NgSelect](https://github.com/JWebMP/JWebMP-NgSelect) | `694258578cfb` | 9 tests |
| #100 | Ngx Color Picker | [JWebMP/JWebMP-NgxColorPicker](https://github.com/JWebMP/JWebMP-NgxColorPicker) | `67e2485445af` | 7 tests; Angular 22 peer range declared, not tested |
| JWebMP/Modernizr#1 | Modernizr | [JWebMP/Modernizr](https://github.com/JWebMP/Modernizr) | `6f0fff6ae3ac` | 15 tests; headless Chrome |
| #128 | Leaflet | [JWebMP/JWebMP-Leaflet](https://github.com/JWebMP/JWebMP-Leaflet) | `f5b6ce5d0c7a` | 35 tests; headless Chrome |
| #136 | SimpleBar | [JWebMP/JWebMP-SimpleBar](https://github.com/JWebMP/JWebMP-SimpleBar) | `1e2e0fcf5908` | 15 tests; Angular 22.3.2 production build in Chrome |
| #127 | jsTree | [JWebMP/JWebMP-JSTreePlugin](https://github.com/JWebMP/JWebMP-JSTreePlugin) | `a67fc2c47626` | 41 tests; jQuery 4.0/4.1 with and without Migrate |
| #131 | jQuery UI Layout | [JWebMP/JWebMP-JQLayoutPlugin](https://github.com/JWebMP/JWebMP-JQLayoutPlugin) | `b94aa40b55c3` | 27 tests; Migrate compatibility checked in Chrome |
| #86 | Angular File Upload | [JWebMP/AngularFileUpload](https://github.com/JWebMP/AngularFileUpload) | `3dbc1166a9d1` | 26 tests; Angular 22 scratch app |
| #155 | QuickForms | [JWebMP/JWebMP-QuickForms](https://github.com/JWebMP/JWebMP-QuickForms) | `56972989e4ca` | 34 tests; minimal-slice scope, see ticket |
| #156 | QuickForms Annotations | [JWebMP/JWebMP-QuickFormsAnnotations](https://github.com/JWebMP/JWebMP-QuickFormsAnnotations) | `bcc938f10a60` | 8 tests |
| #153 | IP Geography | [JWebMP/JWebMP-IPGeography](https://github.com/JWebMP/JWebMP-IPGeography) | `0d589791ac2a` | 105 tests; local stub, off by default |
| (consolidation) | DataTables themes | [JWebMP/DataTables](https://github.com/JWebMP/DataTables) | `56cc058303ca` | 22 tests; `-bs5`/`-dt` dependencies and `setTheme()`; browser check |

## Retired or consolidated

Closed as not planned; wrapper repositories archived and pins moved to the retired table. Earlier retirements (Blueimp, AngularJS-only adapters, Bootstrap 4 variants, Bit6, Cordovify, Pintura, Font Awesome wrapper, Servlets) are recorded in the pins file.

| Ticket | Plugin | Reason |
| --- | --- | --- |
| #84 | Angular Animated Change | AngularJS 1.x only |
| #85 | Angular Auto Focus | AngularJS 1.x only |
| #88 | Angular Ion Slider | AngularJS 1.x only |
| #89 | Angular Pretty Checkboxes | AngularJS-only; MatCheckbox |
| #90 | Angular Progress Button Styles | AngularJS-only |
| #93 | Angular Scroll Position | AngularJS-only |
| #94 | Angular Slim Scroll | AngularJS-only |
| #96 | Angular Track Width | AngularJS-only |
| #97 | Angular Zoom-in Animation | AngularJS-only |
| #107 | Bootstrap Select | Bootstrap 2/3-era; superseded |
| #108 | Bootstrap Switch | Bootstrap 3-era; superseded |
| #110 | Bootstrap Tags Input | Bootstrap 3-era; superseded |
| #113 | Bootstrap Date Time Picker | AngularJS + Bootstrap 3 |
| #115 | Bootstrap Quick Forms | Bootstrap 3-era; superseded by QuickForms |
| #154 | JWebMP Interception | Already ships in `JWebMP/client` |
| #121 | D3 Reingold-Tilford Tree | D3 v3 API; supported `d3` is v7 |
| #125 | jQuery Vertical Timeline | Archived Tabletop.js dependency |
| #126 | JQX Widgets | Licence-incompatible, stale copy |
| #132 | Metro Tiles | Dead library (`.live()`) |
| #134 | jQuery UI Themes | Superseded by `jquery-ui` on npm |
| #135 | Malihu Custom Scrollbar | Dormant since 2016; SimpleBar |
| #137 | Spectrum Color Picker | Unmaintained; Ngx Color Picker |
| #138 | X-editable | Deprecated upstream, Bootstrap 3 |
| #139 | BlockUI | Last commit 2014 |
| #140 | Counter Up | Upstream archived |
| #141 | Dynamic Source Code Viewer | Archived code-prettify |
| #142 | FastClick | Obsolete on modern browsers |
| #145 | Linear Gradients | Native CSS gradients |
| #147 | Particles.js | Dormant; tsParticles is the successor |
| #149 | Soft History Change | AngularJS directive, no upstream |
| #150 | Text Input Effects | Licence forbids redistribution |
| #158 | Web Log Appender | Skeleton, no implementation |
| #119 | SB2 Admin Theme | Owner-retired |
| #123 | Image Map Heat Map | Private fork not on npm |
| #124 | JQRuler | Library not on npm |
| #129 | Radial Slider Gem | Private fork not on npm |
| #130 | Vertical Timeline Gem | Private fork not on npm |
| #133 | jQuery UI Themes Nestable | No upstream on npm |
| JWebMP/Moment#2 | Moment | AngularJS `angular-moment` syntax |
| JWebMP/DataTables-DefaultTheme#1 | DataTables Default Theme | Consolidated into `JWebMP/DataTables` |
| JWebMP/DataTables-Bootstrap#2 | DataTables Bootstrap | Consolidated into `JWebMP/DataTables` |

## Not counted

- `JWebMP/Vue` is the separate renderer project (Project 14) and remains an active prototype outside the supported set.
- `prettify` stays in the supported reactor by owner decision.

## Known follow-ups (not blocking acceptance)

- Native-image checks for the fourteen ports.
- Angular-build browser verification for Ionicons, Ng Select and Ngx Color Picker; Angular 22 support of `ngx-color-picker` is a declared peer range only.
- Licence decisions for commercial libraries behind the enterprise/pro modules (see their NOTICE files).
- `JWebMP/Plugins` catalogue entries beyond Angular File Upload and Ngx Color Picker, and the QuickForms out-of-scope annotations listed on #155.
