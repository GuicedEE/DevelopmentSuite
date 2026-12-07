#!/usr/bin/env bash
set -euo pipefail

profile=$(cd -- "$(dirname -- "$0")" && pwd)
runtime="${RUNNER_TEMP:?}/symphony-cycle"
downloads=$(mktemp -d)
trap 'rm -rf -- "$downloads"' EXIT

# Refuse to claim an item on runners that cannot enforce the workspace sandbox.
if ! command -v bwrap >/dev/null; then
    sudo apt-get update -qq
    sudo apt-get install -y --no-install-recommends bubblewrap
fi
bwrap --unshare-all --ro-bind / / --dev /dev --proc /proc -- /bin/true
mkdir -p "$runtime/bin"
export PATH="$runtime/bin:$PATH"

download() {
    curl --fail --silent --show-error --location --retry 2 --output "$downloads/$2" "$1"
    printf '%s  %s\n' "$3" "$downloads/$2" | sha256sum --check
}

install_codex_binary() {
    local asset="$1-x86_64-unknown-linux-musl"
    download "https://github.com/openai/codex/releases/download/rust-v0.172.0/$asset.tar.gz" "$asset.tar.gz" "$2"
    tar -xf "$downloads/$asset.tar.gz" -C "$downloads" "$asset"
    install -m 0755 "$downloads/$asset" "$runtime/bin/$1"
}

install_codex_binary codex a2342a8f7f68f088be30620ccfe9cb84162c93a6b56177855961cda3ed6be392
install_codex_binary codex-code-mode-host 20b0a4bcf332415a5997914c943d04af6c3627af0c379fdbf65400550e352bb4
install_codex_binary codex-exec-server 1276ea8882a5c96fbc35fdb57c169198fe95f845dab0be864a8a0bc026efa8d5

download "https://github.com/microsoft/apm/releases/download/v0.39.4/apm-linux-x86_64.tar.gz" apm.tar.gz \
    ecc3662ded71e3edf4ce667433139fded71f00c1a6a29f57e074001d8b3f4948
mkdir "$runtime/apm"
tar -xf "$downloads/apm.tar.gz" -C "$runtime/apm"
apm=$(find "$runtime/apm" -type f -name apm -print -quit)
test -x "$apm"
ln -s "$apm" "$runtime/bin/apm"
codex --version
apm --version

upstream=be10a1b79df723d6d7612b5651c8522704dafb2e
git init --quiet "$runtime/upstream"
git -C "$runtime/upstream" fetch --no-tags --depth=1 https://github.com/openai/symphony.git "$upstream"
git -C "$runtime/upstream" checkout --quiet --detach FETCH_HEAD
test "$(git -C "$runtime/upstream" rev-parse HEAD)" = "$upstream"
git -C "$runtime/upstream" apply "$profile/register-github-projects.patch"
cp "$profile/github_projects.ex" "$runtime/upstream/elixir/lib/symphony_elixir/github_projects_adapter.ex"
(
    cd "$runtime/upstream/elixir"
    mix local.hex --force
    mix local.rebar --force
    mix deps.get --check-locked
    mix build
)
test -x "$runtime/upstream/elixir/bin/symphony"
printf '%s\n' "$runtime/bin" >> "${GITHUB_PATH:?}"
printf 'SYMPHONY_BINARY=%s\n' "$runtime/upstream/elixir/bin/symphony" >> "${GITHUB_ENV:?}"
