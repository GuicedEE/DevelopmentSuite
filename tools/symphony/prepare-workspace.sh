#!/bin/sh
set -eu

# The tracker uses these credentials in the scheduler, not in workspace setup.
unset SYMPHONY_PROJECT_TOKEN SYMPHONY_ACTIONS_TOKEN GH_TOKEN GITHUB_TOKEN GH_ENTERPRISE_TOKEN GITHUB_ENTERPRISE_TOKEN PROJECT_TOKEN DISPATCH_TOKEN

profile=$(CDPATH='' cd -- "$(dirname -- "$0")" && pwd)
git init --quiet

if [ -n "${SYMPHONY_PILOT_SOURCE_URL:-}${SYMPHONY_PILOT_SOURCE_REVISION:-}" ]; then
    case "${SYMPHONY_PILOT_SOURCE_URL:-}" in
        https://github.com/*/*.git) ;;
        *) echo "Expected an approved public GitHub source URL." >&2; exit 1 ;;
    esac
    revision=${SYMPHONY_PILOT_SOURCE_REVISION:?An exact source commit is required}
    case "$revision" in
        *[!0-9a-f]*) echo "Expected a lowercase Git commit ID." >&2; exit 1 ;;
    esac
    test "${#revision}" -eq 40
    git init --quiet source
    git -C source fetch --no-tags --depth=1 -- "$SYMPHONY_PILOT_SOURCE_URL" "$revision"
    git -C source checkout --quiet --detach FETCH_HEAD
    test "$(git -C source rev-parse HEAD)" = "$revision"
fi

for file in apm.yml apm.lock.yaml; do
    if [ -e "$file" ] || [ -L "$file" ]; then
        echo "Workspace already contains $file." >&2
        exit 1
    fi
    cp "$profile/$file" "$file"
done
apm install --only apm --target codex --frozen
cmp apm.lock.yaml "$profile/apm.lock.yaml"
