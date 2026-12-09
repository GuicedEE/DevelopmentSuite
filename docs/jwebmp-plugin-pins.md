# JWebMP plugin source pins

The [`jwebmp` profile in the DevelopmentSuite POM](../pom.xml) defines the current build. The directories and submodules under [`JWebMP/`](../JWebMP/) are the complete checked-in source inventory. A plugin can be present in the tree while its Vert.x port or compatibility verification is still pending. Track those plugins in [JWebMP Plugin Porting to Vert.x](https://github.com/orgs/GuicedEE/projects/12).

The original source inventory added 82 standalone source pins to DevelopmentSuite baseline `2317dbce2bcdaad9372b15ecad7720e6d3e28894`. The original commit provides the historical gitlinks. Sources are the JWebMP organization, the official Plugins catalogue, and Marc’s public plugin repositories. The table below lists the original additions still pinned in the checkout. The Angular Maven plugin is already tracked as ordinary source under `JWebMP/plugins/angular-maven-plugin`. Source availability is not build or test evidence. Fourteen qualified ports (Ionicons, Pace, Ion Range Slider, Ng Select, Angular Color Picker, Modernizr, Leaflet, Simple Bar, JSTree, jQuery UI Layout, Angular File Upload, QuickForms Annotations, QuickForms and IP Geography) are now in the `jwebmp` profile and the BOM; see [the maintenance audit](jwebmp-maintenance-audit/).

[Inventory](https://github.com/GuicedEE/DevelopmentSuite/issues/66) · [Acceptance matrix](https://github.com/GuicedEE/DevelopmentSuite/issues/67)

## Decisions and open source item

- [`GedMarc/JWebMP-Angular-Auto-Expand`](https://github.com/GedMarc/JWebMP-Angular-Auto-Expand): AngularJS-only, confirmed by Maven dependency or upstream README; excluded.
- [`GedMarc/JWebMP-Angular-UI-Bootstrap`](https://github.com/GedMarc/JWebMP-Angular-UI-Bootstrap): AngularJS-only, confirmed by Maven dependency or upstream README; excluded.
- [`GedMarc/JWebMP-Angular-UI-Select`](https://github.com/GedMarc/JWebMP-Angular-UI-Select): AngularJS-only, confirmed by Maven dependency or upstream README; excluded.
- [`GedMarc/JWebMP-Angular-UI-Sortable`](https://github.com/GedMarc/JWebMP-Angular-UI-Sortable): AngularJS-only, confirmed by Maven dependency or upstream README; excluded.
- [`GedMarc/JWebMP-AngularJS`](https://github.com/GedMarc/JWebMP-AngularJS): AngularJS-only, confirmed by Maven dependency or upstream README; excluded.
- [`GedMarc/JWebMP-GoogleMaps`](https://github.com/GedMarc/JWebMP-GoogleMaps): No default-branch Maven source revision; source pin pending.
- [`GedMarc/JWebMP-TextAngular`](https://github.com/GedMarc/JWebMP-TextAngular): AngularJS-only, confirmed by Maven dependency or upstream README; excluded.
- The JWebMP organization AG Charts pins cover the product lines in the archived GedMarc repositories. [Archived plugin ownership evidence](jwebmp-archived-plugin-ownership.md)
- Only maintained plugins qualify for the supported set. Require a canonical JWebMP owner, a supported upstream/runtime where applicable, and concrete maintenance evidence. An old timestamp alone is not a retirement reason. Track unverified candidates separately; archived, superseded and end-of-life plugins do not enter the reactor, BOM or supported catalogue.
- QuickForms is source input for optional object-to-form work, not a release blocker.
- Parent POMs, package indexes, catalogues, examples, and templates are not plugin source pins.

## Currently pinned additions

| Checkout | Upstream | Commit |
| --- | --- | --- |
| `JWebMP/plugins/angular-file-upload` | [`JWebMP/AngularFileUpload`](https://github.com/JWebMP/AngularFileUpload) | `3dbc1166a9d1d395082f5a5567623646b8409bcb` |
| `JWebMP/plugins/ion-range-slider` | [`JWebMP/JWebMP-Ion-Range-Slider`](https://github.com/JWebMP/JWebMP-Ion-Range-Slider) | `1084cb24716dcf0859257aad58eb14a51160091b` |
| `JWebMP/plugins/ionicons-plugin` | [`JWebMP/JWebMP-IoniconsPlugin`](https://github.com/JWebMP/JWebMP-IoniconsPlugin) | `60e19e0edd22d73cd211032109d61e9d41b0c1fb` |
| `JWebMP/plugins/ipgeography` | [`JWebMP/JWebMP-IPGeography`](https://github.com/JWebMP/JWebMP-IPGeography) | `0d589791ac2acdfec4ba67b069f249149ca68788` |
| `JWebMP/plugins/jq-layout` | [`JWebMP/JWebMP-JQLayoutPlugin`](https://github.com/JWebMP/JWebMP-JQLayoutPlugin) | `b94aa40b55c3f2e230ee9091d7c8c34611c18b0e` |
| `JWebMP/plugins/jstree-plugin` | [`JWebMP/JWebMP-JSTreePlugin`](https://github.com/JWebMP/JWebMP-JSTreePlugin) | `a67fc2c47626fb835e963a99df26a8a5ec46781f` |
| `JWebMP/plugins/leaflet` | [`JWebMP/JWebMP-Leaflet`](https://github.com/JWebMP/JWebMP-Leaflet) | `f5b6ce5d0c7a57ed8b89b4d7dc3f0784e7bcd33b` |
| `JWebMP/plugins/modernizr` | [`JWebMP/Modernizr`](https://github.com/JWebMP/Modernizr) | `6f0fff6ae3ac6699320d8dbb5393337956d47f64` |
| `JWebMP/plugins/ng-select` | [`JWebMP/JWebMP-NgSelect`](https://github.com/JWebMP/JWebMP-NgSelect) | `694258578cfbb68de7bb0a13a71bdbd092432594` |
| `JWebMP/plugins/ngx-color-picker` | [`JWebMP/JWebMP-NgxColorPicker`](https://github.com/JWebMP/JWebMP-NgxColorPicker) | `67e2485445af837b4a440f3039d5c17541650cac` |
| `JWebMP/plugins/pace-plugin` | [`JWebMP/JWebMP-PacePlugin`](https://github.com/JWebMP/JWebMP-PacePlugin) | `52c93102b16cfe18b4084779fd65f1b21cbe78ab` |
| `JWebMP/plugins/quick-forms` | [`JWebMP/JWebMP-QuickForms`](https://github.com/JWebMP/JWebMP-QuickForms) | `56972989e4ca7ddd8c58bbd380646424f27590aa` |
| `JWebMP/plugins/quick-forms-annotations` | [`JWebMP/JWebMP-QuickFormsAnnotations`](https://github.com/JWebMP/JWebMP-QuickFormsAnnotations) | `bcc938f10a602a688807bedeb6f43a1af9bf825a` |
| `JWebMP/plugins/simple-bar` | [`JWebMP/JWebMP-SimpleBar`](https://github.com/JWebMP/JWebMP-SimpleBar) | `1e2e0fcf5908101562c37830f79432d0365b6d59` |
| `JWebMP/plugins/vue` | [`GedMarc/JWebMP-Vue`](https://github.com/GedMarc/JWebMP-Vue) | `a6c4f6626f5e63ae659d4953e06cabc9527123c0` |

## Retired pins (history only)

These repositories are not part of the supported plugin set and are not checked out as submodules. The listed commit IDs are retained only to reproduce earlier DevelopmentSuite revisions.

| Former checkout | Historical upstream | Last pin | Disposition |
| --- | --- | --- | --- |
| `JWebMP/plugins/angular-animate` | [`GedMarc/JWebMP-Angular-Animate`](https://github.com/GedMarc/JWebMP-Angular-Animate) | `0d67326a846ef34c433bcc1f7842d215f1d35af6` | AngularJS ngAnimate only. |
| `JWebMP/plugins/angular-file-upload-jwebmp` | [`GedMarc/JWebMP-AngularFileUpload`](https://github.com/GedMarc/JWebMP-AngularFileUpload) | `62dacd5fc88af2330852f1de73a2e0fbe1e6aa5d` | Uses the AngularJS ng-file-model and ng-files-model directives. |
| `JWebMP/plugins/angular-route` | [`GedMarc/JWebMP-Angular-Route`](https://github.com/GedMarc/JWebMP-Angular-Route) | `f86622e08b635422b23af025c16e704bf247e5d4` | AngularJS ngRoute only. |
| `JWebMP/plugins/angular-sanitize` | [`GedMarc/JWebMP-Angular-Sanitize`](https://github.com/GedMarc/JWebMP-Angular-Sanitize) | `3eab1eedd29b9f9d15ac75f737af9ff465733f54` | AngularJS ngSanitize only. |
| `JWebMP/plugins/angular-touch` | [`GedMarc/JWebMP-Angular-Touch`](https://github.com/GedMarc/JWebMP-Angular-Touch) | `bccc2589d2a1cd574563207d585bbcdfd0230de6` | AngularJS ngTouch only. |
| `JWebMP/plugins/bootstrap-angular` | [`JWebMP/BootstrapAngular`](https://github.com/JWebMP/BootstrapAngular) (archived) | `eea0a13a2cebcc04258fce85383eda3780b200f4` | Previously superseded by maintained Bootstrap and Angular Forms. |
| `JWebMP/plugins/bootstrap-plugin` | [`GedMarc/JWebMP-BootstrapPlugin`](https://github.com/GedMarc/JWebMP-BootstrapPlugin) (archived) | `3d4ed0c6b72aa92b8c704c1039c4b8d7a30b78c6` | Previously superseded by maintained Bootstrap. |
| `JWebMP/plugins/file-upload-jquery` | [`JWebMP/FileUpload-JQuery`](https://github.com/JWebMP/FileUpload-JQuery) | `37c135f88b8f99860f6cd2ec48eb0d432c864830` | Blueimp jQuery File Upload is archived upstream. |
| `JWebMP/plugins/gallery` | [`JWebMP/Gallery`](https://github.com/JWebMP/Gallery) | `8ac371311fb411237c2ad1494bc6f7a3736aa488` | Blueimp Gallery is owner-retired. |
| `JWebMP/plugins/ng-slim-scroll` | [`GedMarc/JWebMP-NgSlimScroll`](https://github.com/GedMarc/JWebMP-NgSlimScroll) | `6bb0efc719f2b0f1a66ffec0e8ad4ae74604c949` | Bundles the AngularJS ngSlimScroll directive. |
| `JWebMP/plugins/servlets` | [`JWebMP/Servlets`](https://github.com/JWebMP/Servlets) (archived) | `238e863126166765ed62f99833c245a6eec5490c` | Previously owner-excluded; the supported connector is JWebMP Vert.x. |
| `JWebMP/plugins/bit6-platform` | [`GedMarc/JWebMP-Bit6Platform`](https://github.com/GedMarc/JWebMP-Bit6Platform) | `0d9fdb9829f70d724ccd204b371746a10e7ad760` | Owner-retired Bit6 integration. |
| `JWebMP/plugins/cordovify` | [`GedMarc/JWebMP-Cordovify`](https://github.com/GedMarc/JWebMP-Cordovify) | `27166284154810a11c4642a077dace22062054a6` | Owner-retired Cordovify integration. |
| `JWebMP/plugins/font-awesome-plugin` | [`GedMarc/JWebMP-FontAwesomePlugin`](https://github.com/GedMarc/JWebMP-FontAwesomePlugin) | `339596a77a04f3bbe0df6888c0f71de094e74000` | Superseded by the maintained [FontAwesome](https://github.com/JWebMP/FontAwesome) and [FontAwesomePro](https://github.com/JWebMP/FontAwesomePro) modules. |
| `JWebMP/plugins/pintura` | [`GedMarc/JWebMP-Pintura`](https://github.com/GedMarc/JWebMP-Pintura) | `f7577227521576f567dfc824852c2deddcac0048` | Owner-retired JWebMP Pintura wrapper. |
| `JWebMP/plugins/blur-admin-theme` | [`GedMarc/JWebMP-BlurAdminTheme`](https://github.com/GedMarc/JWebMP-BlurAdminTheme) | `af0ae8b68c1104a84e69fbaa9f3f3b98b0f6c0aa` | Legacy Blur Admin wrapper advertises Bootstrap 4 support; no maintained Bootstrap 5 path. |
| `JWebMP/plugins/bootstrap-dialog` | [`GedMarc/JWebMP-BootstrapDialog`](https://github.com/GedMarc/JWebMP-BootstrapDialog) | `dcd5bd14dd77bffe898c53809ebe40066c9dcdac` | Legacy dialog wrapper bundles Bootstrap 3 and Bootstrap 4 variants, not Bootstrap 5. |
| `JWebMP/plugins/bootstrap-pro-sidebar` | [`GedMarc/JWebMP-BootstrapProSidebar`](https://github.com/GedMarc/JWebMP-BootstrapProSidebar) | `50cef31a9a50dbdfb5f41b91996b0d592308b103` | Pro Sidebar requires the Bootstrap 4 Java module. |
| `JWebMP/plugins/bootstrap-switch4` | [`GedMarc/JWebMP-Bootstrap-Switch4`](https://github.com/GedMarc/JWebMP-Bootstrap-Switch4) | `f1aa920e3e19ffa31bc630c559b90b98de5d580d` | Bootstrap Switch 4 requires the Bootstrap 4 Java module. |
| `JWebMP/plugins/bootswatch4` | [`GedMarc/JWebMP-Bootswatch4`](https://github.com/GedMarc/JWebMP-Bootswatch4) | `429b2a11b30e258566ffccc67ecdeb2f63ebbe92` | Bootswatch 4 ships Bootstrap 4 theme CSS. |
| `JWebMP/plugins/bs4-date-time-picker-plugin` | [`GedMarc/JWebMP-BS4DateTimePickerPlugin`](https://github.com/GedMarc/JWebMP-BS4DateTimePickerPlugin) | `ba463c801893ae6b1c20a78c59a5f745ead3542d` | Date Time Picker ships the Bootstrap 4 Tempus Dominus adapter. |
| `JWebMP/plugins/bsnya-select` | [`GedMarc/JWebMP-BSNyaSelect`](https://github.com/GedMarc/JWebMP-BSNyaSelect) | `29d2720c1b35292165d05489e62de1db67b7dacc` | Legacy Nya Select is AngularJS-only and bundles a Bootstrap 4 variant. |
| `JWebMP/plugins/bsquick-forms4` | [`GedMarc/JWebMP-BSQuickForms4`](https://github.com/GedMarc/JWebMP-BSQuickForms4) | `9ee45707b0227b541f1ae5adadaca2b96fa8703c` | Quick Forms 4 explicitly implements the Bootstrap 4 form API. |
| `JWebMP/plugins/jweb-swing-smart-wizard-bootstrap4` | [`GedMarc/JWebSwing-SmartWizard-Bootstrap4`](https://github.com/GedMarc/JWebSwing-SmartWizard-Bootstrap4) | `f97974b6b6428625b15d8a2e7aad0cd291b7ba5a` | The Bootstrap 4 SmartWizard variant targets Bootstrap 4. |
| `JWebMP/plugins/minton-theme` | [`GedMarc/JWebMP-MintonTheme`](https://github.com/GedMarc/JWebMP-MintonTheme) | `7c826c5bcddae8a0f1032486415975358f67d859` | Minton requires the Bootstrap 4 Java module. |
| `JWebMP/plugins/smart-wizard` | [`GedMarc/JWebMP-SmartWizard`](https://github.com/GedMarc/JWebMP-SmartWizard) | `561be71d74a9477f3aff5af950bf2ed1a4074374` | The legacy SmartWizard wrapper bundles the Bootstrap 4 alpha-era integration; it is not a Bootstrap 5 wrapper. |
| `JWebMP/plugins/angular-animated-change` | [`GedMarc/JWebMP-Angular-Animated-Change`](https://github.com/GedMarc/JWebMP-Angular-Animated-Change) | `02052f952a696339e55cec5c9316a66f51f9d025` | AngularJS 1.x directive; upstream peers `angular ~1.3`. |
| `JWebMP/plugins/angular-auto-focus` | [`GedMarc/JWebMP-Angular-Auto-Focus`](https://github.com/GedMarc/JWebMP-Angular-Auto-Focus) | `ecea8bd0a3810a7048725e313075af22d1bee9b0` | AngularJS directive derived from AngularJS Material `mdAutofocus` (archived upstream). |
| `JWebMP/plugins/angular-ion-slider` | [`GedMarc/JWebMP-Angular-Ion-Slider`](https://github.com/GedMarc/JWebMP-Angular-Ion-Slider) | `75060ea6d733ae9288717b4b8c4faf03981c2383` | AngularJS ion-slider directive; AngularJS is end-of-life. |
| `JWebMP/plugins/angular-pretty-checkboxes` | [`GedMarc/JWebMP-AngularPrettyCheckboxes`](https://github.com/GedMarc/JWebMP-AngularPrettyCheckboxes) | `5b1bd92348d789e6626e116eab277254ac604fa6` | AngularJS-only; superseded by `MatCheckbox` in the maintained AngularMaterial module. |
| `JWebMP/plugins/angular-progress-button-styles` | [`GedMarc/JWebMP-Angular-Progress-Button-Styles`](https://github.com/GedMarc/JWebMP-Angular-Progress-Button-Styles) | `1c05fb16693290160f3a42c61592981373912ff7` | AngularJS-only progress-button styles. |
| `JWebMP/plugins/angular-scroll-position` | [`GedMarc/JWebMP-Angular-Scroll-Position`](https://github.com/GedMarc/JWebMP-Angular-Scroll-Position) | `01b5b4c0c6729cbfe32dd1b448b745cc08c54138` | AngularJS directive using `scope.$apply`. |
| `JWebMP/plugins/angular-slim-scroll` | [`GedMarc/JWebMP-Angular-SlimScroll`](https://github.com/GedMarc/JWebMP-Angular-SlimScroll) | `03feaa37a8d620a03327e53439c01413c740d2bc` | AngularJS `ui.slimscroll` module. |
| `JWebMP/plugins/angular-track-width` | [`GedMarc/JWebMP-Angular-Track-Width`](https://github.com/GedMarc/JWebMP-Angular-Track-Width) | `d6dff80660614910a0bba56a40a456b52041b4ec` | AngularJS directive snippet. |
| `JWebMP/plugins/angular-zoom-in-animation` | [`GedMarc/JWebMP-Angular-Zoom-In-Animation`](https://github.com/GedMarc/JWebMP-Angular-Zoom-In-Animation) | `c3c2acf46729c2b5a191480de54809004dc9833c` | AngularJS directive using `$timeout` and animate.css. |
| `JWebMP/plugins/d3-reingold-telford-tree` | [`GedMarc/JWebMP-D3ReingoldTelfordTree`](https://github.com/GedMarc/JWebMP-D3ReingoldTelfordTree) | `1bccc6287971aa3dc15725b1af44c5cfe0fb17ec` | Bundled JavaScript uses the removed D3 v3 API; the supported `d3` plugin ships D3 7. |
| `JWebMP/plugins/jqmetro-plugin` | [`GedMarc/JWebMP-JQMetroPlugin`](https://github.com/GedMarc/JWebMP-JQMetroPlugin) | `c6f022d1eb89252af676bc16de5d8bad327d27bc` | MetroJS 0.9.77 (2015) is the only release; code relies on `.live()` removed in jQuery 1.9. |
| `JWebMP/plugins/jquery-uithemes-plugin` | [`GedMarc/JWebMP-JQueryUIThemesPlugin`](https://github.com/GedMarc/JWebMP-JQueryUIThemesPlugin) | `d0c7cbe4003deb8dbbaf414566851c8407e816c9` | Superseded by the supported `jquery-ui` plugin, which depends on npm `jquery-ui` 1.14.x and ships all ThemeRoller themes. |
| `JWebMP/plugins/jquery-vertical-timeline` | [`GedMarc/JWebMP-JQueryVerticalTimeline`](https://github.com/GedMarc/JWebMP-JQueryVerticalTimeline) | `4be271757a9940a05dd85b6b2c022e344d3b8f45` | Depends on Tabletop.js (archived upstream 2023) and assets missing from the checkout. |
| `JWebMP/plugins/jqxwidgets-plugin` | [`GedMarc/JWebMP-JQXWidgetsPlugin`](https://github.com/GedMarc/JWebMP-JQXWidgetsPlugin) | `36db1dd619754e2388844e5e286e4441f96530e0` | Bundles a 2017-2018 copy of proprietary jQWidgets (including widgets the Community licence excludes) under GPL metadata; not licence-compatible with the Apache-2.0 reactor. |
| `JWebMP/plugins/moment` | [`JWebMP/Moment`](https://github.com/JWebMP/Moment) | `136ba2bc946faa5d61f8c7107105b63460e1bb90` | Emits AngularJS `angular-moment` syntax from an archived library; Moment.js is in maintenance mode. |
| `JWebMP/plugins/fastclick` | [`GedMarc/JWebMP-Fastclick`](https://github.com/GedMarc/JWebMP-Fastclick) | `0e9a1334c4d03ea019a922de50ea30c3bdddfcb4` | Wraps AngularJS-only `ng-fastclick`; upstream FastClick is archived and the 300 ms tap delay is gone from modern browsers. |
| `JWebMP/plugins/jqgradient-linear-plugin` | [`GedMarc/JWebMP-JQGradientLinearPlugin`](https://github.com/GedMarc/JWebMP-JQGradientLinearPlugin) | `1a6ef01e43182b6ee491891114a6a19b42ffd648` | `jquery-gradient` is archived (2010); native CSS `linear-gradient()` replaces it. |
| `JWebMP/plugins/particles-js` | [`GedMarc/JWebMP-ParticlesJS`](https://github.com/GedMarc/JWebMP-ParticlesJS) | `68019a277d43e7bb5967f7a478afa90af4d80d22` | particles.js has had no release since 2015; tsParticles is the active successor and has no JWebMP wrapper yet. |
| `JWebMP/plugins/soft-history-change` | [`GedMarc/JWebMP-SoftHistoryChange`](https://github.com/GedMarc/JWebMP-SoftHistoryChange) | `ca420f3901ec4760517a5fd473eb7ff06c985a7d` | Single AngularJS directive with no upstream library and no Back-button handling. |
| `JWebMP/plugins/text-input-effects` | [`GedMarc/JWebMP-TextInputEffects`](https://github.com/GedMarc/JWebMP-TextInputEffects) | `cbee2fc713cb2e312e6348edc9f2a4d65d30125f` | Codrops 2015 demo whose licence forbids redistribution as-is, shipped in a GPL-3.0 jar. |
| `JWebMP/plugins/web-log-appender` | [`GedMarc/JWebMP-WebLogAppender`](https://github.com/GedMarc/JWebMP-WebLogAppender) | `d8f14f2adb825cda1f1d23a5b5119898acd71eba` | Skeleton with no log handler, push code or tests; does not compile against the reactor. |
| `JWebMP/plugins/block-ui` | [`GedMarc/JWebMP-BlockUI`](https://github.com/GedMarc/JWebMP-BlockUI) | `1684eb3dd2e0a672b5ab635245297873f658f9a8` | Last upstream commit 2014; jQuery 4 PRs closed unmerged or left open. |
| `JWebMP/plugins/counter-up` | [`GedMarc/JWebMP-CounterUp`](https://github.com/GedMarc/JWebMP-CounterUp) | `7a37f19d0fa3906d1cdb158a2d5db530285145c0` | Upstream and the fork behind the installed npm package are both archived. |
| `JWebMP/plugins/dynamic-source-code-viewer-plugin` | [`GedMarc/JWebMP-DynamicSourceCodeViewerPlugin`](https://github.com/GedMarc/JWebMP-DynamicSourceCodeViewerPlugin) | `da31061107cd57f90e01baf8f86b91e30e0b5b9b` | Built on the archived Google code-prettify; dependency coordinates no longer exist in the reactor. |
| `JWebMP/plugins/malihu-custom-scroll-bar` | [`GedMarc/JWebMP-MalihuCustomScrollBar`](https://github.com/GedMarc/JWebMP-MalihuCustomScrollBar) | `4082edb7f5bbb0f29610f1612ea5db161e57e482` | Upstream last released 2016 with an unanswered "abandoned?" issue; uses jQuery calls removed in jQuery 4. SimpleBar replaces it. |
| `JWebMP/plugins/spectrum-plugin` | [`GedMarc/JWebMP-SpectrumPlugin`](https://github.com/GedMarc/JWebMP-SpectrumPlugin) | `6827fea3e0422a286692213f76ad3da8d54a7a85` | Author stated in 2019/2020 it is not actively maintained; npm 1.8.1 calls the removed `$.isArray`. `ngx-color-picker` replaces it. |
| `JWebMP/plugins/xeditable` | [`GedMarc/JWebMP-XEditable`](https://github.com/GedMarc/JWebMP-XEditable) | `3d6155bdc879c61c4913872a42e443f5f330e2f2` | Author committed a deprecation notice on 2025-02-11; wrapper ships the Bootstrap 3 build. |
| `JWebMP/plugins/bootstrap-select` | [`GedMarc/JWebMP-Bootstrap-Select`](https://github.com/GedMarc/JWebMP-Bootstrap-Select) | `0fc3f62324825c21f894ccc69d1e84b677f94279` | 2019 jQuery wrapper bundling a Bootstrap 2/3-era library; superseded by the maintained Bootstrap 5 module. |
| `JWebMP/plugins/bootstrap-switch` | [`GedMarc/JWebMP-Bootstrap-Switch`](https://github.com/GedMarc/JWebMP-Bootstrap-Switch) | `4cde2e48c6b26abf5a107eb02e1de875a7e0dd5f` | 2019 jQuery wrapper bundling a Bootstrap 3-era library; superseded by the maintained Bootstrap 5 module. |
| `JWebMP/plugins/bootstrap-tags-input` | [`GedMarc/JWebMP-Bootstrap-Tags-Input`](https://github.com/GedMarc/JWebMP-Bootstrap-Tags-Input) | `c029605b064993fd2e8dbf8ddd49643865080fe9` | 2019 jQuery wrapper; npm package points at a redirected, unrelated repository; superseded by the Bootstrap 5 module. |
| `JWebMP/plugins/bsdate-time-picker-plugin` | [`GedMarc/JWebMP-BSDateTimePickerPlugin`](https://github.com/GedMarc/JWebMP-BSDateTimePickerPlugin) | `011cc2992cfc7c5e8879494b1fff91fb4ac28522` | AngularJS 1.x plus Bootstrap 3 date picker. |
| `JWebMP/plugins/bsquick-forms` | [`GedMarc/JWebMP-BSQuickForms`](https://github.com/GedMarc/JWebMP-BSQuickForms) | `0de8ba46d3d7806e76760dc5d3c683247a693fea` | Bootstrap 3-era quick forms depending on the retired SmartWizard. |
| `JWebMP/plugins/jweb-mpinterception` | [`GedMarc/JWebMP-JWebMPInterception`](https://github.com/GedMarc/JWebMP-JWebMPInterception) | `652f337e3f927e6690a33164d856931d5d81fa79` | The same interceptor SPI already ships in `JWebMP/client` (used by `JWebMP/vertx`); exports the same package as `com.jwebmp.client`. |
| `JWebMP/plugins/sb2-admin-theme` | [`GedMarc/JWebMP-SB2AdminTheme`](https://github.com/GedMarc/JWebMP-SB2AdminTheme) | `ffb24acaafb60e4ae6f7dcae748b2ef466785b02` | Owner-retired SB2 Admin theme; depends on the retired Bootstrap 4 stack and interception plugin. |
| `JWebMP/plugins/jqimage-heat-map-plugin` | [`JWebMP/JWebMP-JQImageHeatMapPlugin`](https://github.com/JWebMP/JWebMP-JQImageHeatMapPlugin) | `f8e6ffb675dbb2cf74a729dbedddb654d3df3cc7` | Bundles a private maphilight fork that is not on npm and depends on the retired Linear Gradients plugin. |
| `JWebMP/plugins/jqruler-plugin` | [`JWebMP/JWebMP-JQRulerPlugin`](https://github.com/JWebMP/JWebMP-JQRulerPlugin) | `9d7615c699b6611e6854cd5b6af0ff5bf2410c34` | RulersGuides.js is not published on npm; dormant since 2017 with unlicensed helper scripts. |
| `JWebMP/plugins/jquery-uithemes-nestable-plugin` | [`JWebMP/JWebMP-JQueryUIThemesNestablePlugin`](https://github.com/JWebMP/JWebMP-JQueryUIThemesNestablePlugin) | `cb82974d09857dfa5f331af3ca8bee9f764ff16a` | 2013 jQuery UI 1.10.2 CSS with per-theme prefixes; no upstream package on npm. |
| `JWebMP/plugins/radial-slider-gem-plugin` | [`JWebMP/JWebMP-RadialSliderGemPlugin`](https://github.com/JWebMP/JWebMP-RadialSliderGemPlugin) | `a117e09aa7e243679aae52ac5d49ab1295e28fed` | Private fork of a 2015 CodyHouse demo that is not published on npm. |
| `JWebMP/plugins/vertical-timeline-gem-plugin` | [`JWebMP/JWebMP-VerticalTimelineGemPlugin`](https://github.com/JWebMP/JWebMP-VerticalTimelineGemPlugin) | `48d546ef428bacbbc9113bd2887d4a20f9fd4cd5` | Private fork of a 2015 CodyHouse demo that is not published on npm. |
| `JWebMP/plugins/data-tables-bootstrap` | [`JWebMP/DataTables-Bootstrap`](https://github.com/JWebMP/DataTables-Bootstrap) | `3877b022e78d83ab73c1a923bb5121d25b2deb33` | Consolidated into `JWebMP/DataTables`, which now declares the `-bs5` dependencies and Bootstrap theme imports. |
| `JWebMP/plugins/data-tables-default-theme` | [`JWebMP/DataTables-DefaultTheme`](https://github.com/JWebMP/DataTables-DefaultTheme) | `0043b547fe7c054a7dac5ec5b2b238898c3e73a5` | Consolidated into `JWebMP/DataTables`, which now selects the default theme with `setTheme(DataTables)`. |
