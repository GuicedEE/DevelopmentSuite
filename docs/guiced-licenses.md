# GuicedEE licensing

GuicedEE-owned modules, examples and integration code use the [Apache License 2.0](../LICENSE).
Keep the complete license at each repository root. Use the following line at the
start of new Java and Kotlin files, including tests and module descriptors.

```java
// SPDX-License-Identifier: Apache-2.0
```

Retain existing copyright and attribution lines. Keep upstream code under its
original terms. The Services root license covers GuicedEE contributions. Individual
libraries have their own notices, source headers and POM declarations.

Run `python -m unittest discover -s tests -p test_guiced_licenses.py` in DevSuite
with the GuicedEE, representation, Guice and benchmark submodules initialized.
The sibling `guicedee-wasi-experiment` checkout is included when present.
Its TeaVM sources retain their upstream terms.
The check reads the working files, including new non-ignored sources. It checks
first-party Java and Kotlin headers, root licenses, Maven declarations and the
website example license. It also verifies Services notices and Maven license declarations against
`tests/guiced_service_notices.json`. Review changes to that inventory against the
corresponding upstream distribution when updating a library.
