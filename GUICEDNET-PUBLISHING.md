# Guiced Maven publishing

Guiced publishes Maven artifacts to maven.guiced.net. Maven Central release workflows and downstream GitHub Packages destinations are also available. The guiced.net Maven downloads are public.

- https://maven.guiced.net/releases/
- https://maven.guiced.net/snapshots/

All writes use a private SSH tunnel to the upload-validation gateway. Uploads must be within an approved project Maven namespace, at most 100 MiB per file, and binary JARs must contain an explicit modular class descriptor. POMs, metadata, signatures and checksum files are accepted, as are sources and Javadoc JARs.

## Local publishing on Angeloft

After a failed suite deployment with `./deploy.sh`, run `./deploy.sh -r` to
resume the failed stage and continue through the remaining stages. For a failed
Maven reactor, Maven resumes from its saved list of remaining projects. Repeat
any extra Maven options after `--`. Use `./deploy.sh -r --dry-run` to preview the
commands or `./deploy.sh --github -r` to resume a downstream GitHub Packages deployment.

Both launchers default to eight Maven workers per reactor, including when
resuming. Override the count with `./deploy.sh -T 4` in Bash or
`./deploy.ps1 -T 4` in PowerShell. The deployment stages still run in order.

The installed `~/bin/mvn-guicednet` command opens and closes a private SSH connection automatically. It reads the existing publisher credential only over the verified SSH connection and supplies it to the Maven settings entry `guicednet` through an environment variable.

```bash
mvn-guicednet --connection-test
mvn-guicednet -f GuicedEE/cdi/pom.xml -DskipTests
mvn-guicednet -f ActivityMaster/core/pom.xml -DskipTests
mvn-guicednet -f JWebMP/core/pom.xml -DskipTests
mvn-guicednet -f EntityAssist/EntityAssist/pom.xml -DskipTests
```

### JWebMP, Entity Assist and Activity Master

`deploy-guicednet-family.py` is the equivalent of `deploy-guicednet.py` for the other three families. It publishes one family per run, only to maven.guiced.net, through the same private tunnel. It uses the same SSH key, known-hosts file and DPAPI-protected publisher credential (`~/.ssh/guiced-maven-publisher.credential.xml`) as the GuicedEE launcher and never prompts. Run it from PowerShell.

| Family | Stages | Namespace probe |
| --- | --- | --- |
| `jwebmp` | `JWebMP/bom`, `JWebMP/parent`, then the `jwebmp` reactor profile | `com/jwebmp` |
| `entityassist` | the `entityassist` reactor profile | `com/entityassist` |
| `activity-master` | the `activity-master` reactor profile (BOM, parent and modules) | `com/activity-master` |

```powershell
python deploy-guicednet-family.py jwebmp --connection-test    # tunnel + credential check, uploads nothing
python deploy-guicednet-family.py jwebmp --dry-run            # print the Maven commands
python deploy-guicednet-family.py jwebmp                      # publish
python deploy-guicednet-family.py jwebmp -r                   # resume the failed stage
python deploy-guicednet-family.py jwebmp --skip-install -- '-Dsome.option=1'
```

The launcher skips tests, uploads serially (`parallelPut=false`) and defers deployment to the end of each reactor, so a failed stage retries completely. Add `--skip-install` when running applications lock jars in `~/.m2`. Pass extra Maven options after `--`, quoting every `-D` argument in PowerShell. It refuses options that change the repositories or deployment routing. The connection test authenticates the token inside the family's own namespace and expects HTTP 413 for an oversized declaration, so a credential the gateway refuses for that family is caught before any upload.

These are publishing commands: run them only for versions intended for the public repository. Use the Maven Central release workflow or downstream GitHub Packages workflow for those destinations. Maven chooses the guiced.net release or snapshot endpoint by the project's version. Released versions are immutable; do not overwrite an existing release.

Verified Maven group prefixes:

| Family | Allowed groups |
| --- | --- |
| Guiced | `com.guicedee` and subgroups, legacy `guiced.net` |
| ActivityMaster | `com.activity-master` and subgroups |
| JWebMP | `com.jwebmp` and subgroups |
| Entity Assist | `com.entityassist`, `com.entity-assist` and subgroups |

Do not publish proprietary or private artifacts into these public repositories.

## GitHub Actions

See the [Guiced agent workflow](docs/GUICED-AGENT-WORKFLOW.md) for issue pickup, required verification, and PR review.

The public GuicedEE Maven submodule workflows publish snapshots to [maven.guiced.net/snapshots](https://maven.guiced.net/snapshots/) on pushes to `main`, or to `master` where it is still the default branch. Maven checks each project's version, including individual reactor projects. Snapshot jobs require the `GUICEDNET_PUBLISH_CONFIG` Actions secret in the calling repository. Roll out the reusable workflows in `GuicedEE/Workflows` before the submodule callers.

Manual GuicedEE publish jobs use the same gateway for snapshots or releases. Maven Central releases keep their existing workflow. The reusable workflows also support an optional additional upload to maven.guiced.net from other public repositories. Callers with explicit secret mappings pass the optional `GUICEDNET_PUBLISH_CONFIG` Actions secret to enable it. Guiced callers using `secrets: inherit` receive the secret from their repository.

The encrypted credential bundle contains a dedicated forwarding-only SSH identity, a pinned known-hosts entry, and the project's scoped Maven publisher token. The CI SSH account cannot open shell sessions, forward an arbitrary port, or bypass the upload-validation service. Each of the four CI tokens is restricted to its project family.

GitHub organization-wide secret management returned HTTP 403, so the explicitly authorized encrypted credential was installed and verified at repository level in 83 public OSS caller repositories (33 Guiced, 6 ActivityMaster, 43 JWebMP, 1 Entity Assist), plus the shared Workflows repository for its manual connectivity check. The five JWebMP Pro/Enterprise Java wrappers (WebAwesomePro, FullCalendarPro, FontAwesomePro, AgGridEnterprise and AgCharts-Enterprise) were subsequently explicitly approved for public Maven publishing, and their inspected binary JARs had module descriptors and no detected bundled vendor assets or credential patterns. The three shared workflows were pushed in commit `3347145`; 50 explicit caller updates were pushed using `[skip ci]` to avoid publishing real artifacts. All 33 enrolled Guiced callers inherit the secret.

## Verification

Disposable snapshot POMs were deployed through Maven from Angeloft for all five effective group prefixes and retrieved via public HTTPS. The CI forwarding and namespace isolation checks also passed. The exact reusable BOM workflow publication step executed locally with its dedicated CI identity, published a disposable snapshot, and verified public HTTPS metadata; test artifacts were cleaned up. A GitHub-hosted, manual, no-publish connectivity check also passed: https://github.com/GuicedEE/Workflows/actions/runs/46201710107 (commit `b2b34ce`). It verified private SSH connectivity, scoped authentication and HTTP 413 rejection of an oversized upload declaration. No real project release was published, and no Azure changes were made.


## Maven Central releases

Releases are published to Maven Central after they are on guiced.net, using `publish-guicedee-release.py` (commands `audit`, `prepare`, `run`, `upload`, `status`, `verify`). It signs with the release GPG key, builds four bundles (versioner, boms, services, modules), uploads them to the Central Publisher API with automatic publishing, and re-reads the published bytes from Central.

1. Build and publish the release to guiced.net first. If the install step was skipped, stage the built `flatter.pom`, jar, sources and javadoc into `~/.m2` so Central receives the same bytes.
2. Run `python publish-guicedee-release.py audit`, then `prepare` from PowerShell with `MAVEN_GPG_PASSPHRASE` set (Git Bash has no signing keys).
3. Run `run`, then `verify`. Receipts are written to `target/release-<version>/production/`.

Guiced 2.8.0 was published this way on 22 December 2026: 130 components in four deployments, all verified. See [RELEASE-2.8.0](GuicedEE/RELEASE-2.8.0.md) for the deployment IDs and caveats. If Central reports an organization size quota, stop and wait for the reset, as happened for 2.6.0.

## Website and repository hostnames

- `guiced.net` and `www.guiced.net` are bound to the same Azure Container Apps website as `guicedee.com`, with Azure-managed TLS certificates.
- Public Maven artifacts use `https://maven.guiced.net/releases/` and `https://maven.guiced.net/snapshots/`. Local Maven settings, the reusable workflows and project-generator sources use these URLs; the private publishing tunnel remains unchanged.
- The OCI registry uses the separate TLS name `registry.guiced.net`: read-only port 5443 and publishing port 5444 are still loopback-only. The public HTTPS /v2/ path returns 404. Azure private WireGuard connectivity and image-pull verification must be completed before changing production container image references or GitHub image-publishing workflows.
- The repository hostnames share a free Let's Encrypt certificate with a Certbot renewal timer and an NGINX reload hook. This certificate is independent of the Mail-in-a-Box mail certificate and the Azure website managed certificates.

Legacy apex Maven coordinate redirects are staged in the website NGINX source, but need a reviewed website image deployment before old artifact URLs will work again.
