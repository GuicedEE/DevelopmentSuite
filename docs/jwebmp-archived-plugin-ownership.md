# JWebMP archived plugin source ownership

> Historical evidence: the archived Bootstrap Angular Forms wrapper is superseded by the maintained Bootstrap and Angular Forms modules and is no longer a DevelopmentSuite pin. See [the retirement decision](https://github.com/GuicedEE/DevelopmentSuite/issues/103) and [supported Bootstrap qualification](https://github.com/GuicedEE/DevelopmentSuite/issues/177).

This review covers Bootstrap Angular Forms, AG Charts Community and AG Charts Enterprise. Bootstrap Angular Forms remains in scope at its archived organization repository. The two archived personal AG Charts repositories each correspond to the same edition at the current organization pin, based on matching Maven coordinates, JPMS module names and shared Java paths. [DevelopmentSuite #69](https://github.com/GuicedEE/DevelopmentSuite/issues/69) · [Baseline `.gitmodules`](https://github.com/GuicedEE/DevelopmentSuite/blob/8232fc302163509a1108da91d8cfca14fe4728c2/.gitmodules) · [Historical catalogue](https://github.com/JWebMP/Plugins/blob/5256fd4ff2387c93659540bd52b4aa33a0b5b248/.gitmodules)

| Product | Canonical DevelopmentSuite gitlink | Maven coordinates and source POM version | Archived repository evidence | Open qualification |
| --- | --- | --- | --- | --- |
| Bootstrap Angular Forms | `JWebMP/plugins/bootstrap-angular` → [JWebMP/BootstrapAngular@eea0a13](https://github.com/JWebMP/BootstrapAngular/commit/eea0a13a2cebcc04258fce85383eda3780b200f4) | `com.jwebmp.plugins:bootstrap-angular-forms` · [`2.0.0-SNAPSHOT`](https://github.com/JWebMP/BootstrapAngular/blob/eea0a13a2cebcc04258fce85383eda3780b200f4/pom.xml) | The [canonical repository](https://github.com/JWebMP/BootstrapAngular) is archived. JPMS module `com.jwebmp.plugins.bootstrap.angular`. | [#103](https://github.com/GuicedEE/DevelopmentSuite/issues/103) |
| AG Charts (Community) | `JWebMP/plugins/agcharts` → [JWebMP/AgCharts@623cbf5](https://github.com/JWebMP/AgCharts/commit/623cbf5b84d86845f28ad8db3dd7a48eb486524f) | `com.jwebmp.plugins:agcharts` · [`2.0.3-SNAPSHOT`](https://github.com/JWebMP/AgCharts/blob/623cbf5b84d86845f28ad8db3dd7a48eb486524f/pom.xml) | [GedMarc/AGCharts@5b6476f](https://github.com/GedMarc/AGCharts/commit/5b6476f325b252aabab5b64f142585088727f019) · [`2.0.0-SNAPSHOT`](https://github.com/GedMarc/AGCharts/blob/5b6476f325b252aabab5b64f142585088727f019/pom.xml). Both refs declare `com.jwebmp.plugins.agcharts`. Of 125 shared Java paths, 14 have identical blobs. | [#159](https://github.com/GuicedEE/DevelopmentSuite/issues/159) |
| AG Charts Enterprise | `JWebMP/plugins/agcharts-enterprise` → [JWebMP/AgCharts-Enterprise@196d8ea](https://github.com/JWebMP/AgCharts-Enterprise/commit/196d8eae3c9995df16e4142820a07fafedc59afd) | `com.jwebmp.plugins:agcharts-enterprise` · [`2.0.3-SNAPSHOT`](https://github.com/JWebMP/AgCharts-Enterprise/blob/196d8eae3c9995df16e4142820a07fafedc59afd/pom.xml) | [GedMarc/AGCharts-Enterprise@43ba008](https://github.com/GedMarc/AGCharts-Enterprise/commit/43ba0081dedca900c69b34f80a504215b3a2cef2) · [`2.0.0-SNAPSHOT`](https://github.com/GedMarc/AGCharts-Enterprise/blob/43ba0081dedca900c69b34f80a504215b3a2cef2/pom.xml). Both refs declare `com.jwebmp.plugins.agchartsenterprise`. Of 35 shared Java paths, 1 has an identical blob. | [#172](https://github.com/GuicedEE/DevelopmentSuite/issues/172) |

Git found independent histories and different source trees for both AG Charts pairs. Count each edition once in the qualification matrix under its organization pin. [Historical catalogue](https://github.com/JWebMP/Plugins/blob/5256fd4ff2387c93659540bd52b4aa33a0b5b248/.gitmodules) · [Baseline gitlinks](https://github.com/GuicedEE/DevelopmentSuite/tree/8232fc302163509a1108da91d8cfca14fe4728c2/JWebMP/plugins)

## Reproduce the source checks

Run the first block in DevelopmentSuite to inspect the mode `160000` gitlinks and their repository URLs. [DevelopmentSuite baseline](https://github.com/GuicedEE/DevelopmentSuite/tree/8232fc302163509a1108da91d8cfca14fe4728c2)

```bash
baseline=8232fc302163509a1108da91d8cfca14fe4728c2
git ls-tree -r "$baseline" -- JWebMP/plugins/bootstrap-angular \
  JWebMP/plugins/agcharts JWebMP/plugins/agcharts-enterprise
git show "$baseline:.gitmodules"
```

In a scratch directory, fetch the five source revisions with their full histories into one Git object store. Inspect each POM and module declaration, then join the production Java paths and count matching blob IDs. `git merge-base` exits with status `1` for each pair. [Historical repository URLs](https://github.com/JWebMP/Plugins/blob/5256fd4ff2387c93659540bd52b4aa33a0b5b248/.gitmodules) · [Canonical repository URLs](https://github.com/GuicedEE/DevelopmentSuite/blob/8232fc302163509a1108da91d8cfca14fe4728c2/.gitmodules)

```bash
bootstrap=eea0a13a2cebcc04258fce85383eda3780b200f4
community_old=5b6476f325b252aabab5b64f142585088727f019
community_pin=623cbf5b84d86845f28ad8db3dd7a48eb486524f
enterprise_old=43ba0081dedca900c69b34f80a504215b3a2cef2
enterprise_pin=196d8eae3c9995df16e4142820a07fafedc59afd

git init --bare ownership-repos.git
cd ownership-repos.git
git fetch --no-tags https://github.com/JWebMP/BootstrapAngular.git "$bootstrap"
git fetch --no-tags https://github.com/GedMarc/AGCharts.git "$community_old"
git fetch --no-tags https://github.com/JWebMP/AgCharts.git "$community_pin"
git fetch --no-tags https://github.com/GedMarc/AGCharts-Enterprise.git "$enterprise_old"
git fetch --no-tags https://github.com/JWebMP/AgCharts-Enterprise.git "$enterprise_pin"

for ref in "$bootstrap" "$community_old" "$community_pin" "$enterprise_old" "$enterprise_pin"; do
  git show "$ref:pom.xml"
  git grep -n -E '^[[:space:]]*(open[[:space:]]+)?module[[:space:]]' \
    "$ref" -- ':(glob)**/module-info.java'
done

java_blobs() {
  git ls-tree -r --format='%(path)%x09%(objectname)' "$1" -- src/main/java |
    awk -F '\t' '$1 ~ /\.java$/' | LC_ALL=C sort -t $'\t' -k1,1
}

compare_sources() {
  git merge-base "$1" "$2" || test "$?" -eq 1 || return 1
  LC_ALL=C join -t $'\t' <(java_blobs "$1") <(java_blobs "$2") |
    awk -F '\t' '$2 == $3 { identical++ }
      END { printf "%d shared Java paths, %d identical blobs\n", NR, identical }'
}

compare_sources "$community_old" "$community_pin"
compare_sources "$enterprise_old" "$enterprise_pin"
```

## Open qualification

- Verify generated Bootstrap Angular form behavior and browser behavior for both AG Charts editions. Record exact revisions, commands, fixtures, observable behavior, negative checks and nonzero test counts. Record blocked fixtures as pending. [#103](https://github.com/GuicedEE/DevelopmentSuite/issues/103) · [#159](https://github.com/GuicedEE/DevelopmentSuite/issues/159) · [#172](https://github.com/GuicedEE/DevelopmentSuite/issues/172)
- Build each plugin and verify artifact resolution through a representative Maven consumer. Verify the effective or flattened publication POM, including `<name>`, `<description>`, edition, packaging, BOM coordinates, documentation and source links, and any applicable relocation or deprecation guidance. Confirm the published JWebMP artifact versions and record the shipped and target upstream versions, version-matched official API documentation, migration references and any API or obsolete-artifact cleanup gaps. [DevelopmentSuite #69](https://github.com/GuicedEE/DevelopmentSuite/issues/69)
- Align the website catalogue and application builder with the canonical names, ownership and upstream documentation links, Maven coordinates, supported versions and applicability. [Website #6](https://github.com/JWebMP/Website/issues/6)

The snapshot versions above come from source POMs. Maven, publication and browser verification remain open in the linked qualification issues.
