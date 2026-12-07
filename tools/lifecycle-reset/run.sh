#!/usr/bin/env bash
set -euo pipefail

packaging=${1:?Specify jpms or native}
mode=${2:?Specify scan or spi}
target=$(cd "$(dirname "${BASH_SOURCE[0]}")/target" && pwd)
mkdir -p "${3:?Specify an evidence directory}"
evidence=$(cd "$3" && pwd)

case "$packaging/$mode" in
    jpms/scan|jpms/spi)
        launch=(java --module-path "$target/lifecycle-reset.jar:$target/modules"
                -m com.guicedee.acceptance.reset/com.guicedee.acceptance.reset.ResetProbe "$mode")
        ;;
    native/spi)
        launch=("$target/lifecycle-reset" spi)
        ;;
    *) echo "Unsupported packaging and discovery combination: $packaging/$mode" >&2; exit 2 ;;
esac

artifacts=("$target/lifecycle-reset.jar" "$target/modules/"*.jar)
if [[ $packaging == native ]]; then artifacts+=("$target/lifecycle-reset"); fi
sha256sum "${artifacts[@]}" > "$evidence/sha256.txt"
run=$(mktemp -d)
trap 'rm -rf -- "$run"' EXIT
cd "$run"
printf 'timeout 90 %q ' "${launch[0]}" > "$evidence/command.txt"
printf '%q ' "${launch[@]:1}" >> "$evidence/command.txt"
printf '\n' >> "$evidence/command.txt"
timeout --kill-after=5 90 "${launch[@]}" 2>&1 | tee "$evidence/run.log"
grep -Fx "RESET_VERTX_OK verticles=2 timers=2 workers=2 callerOwned=usable" "$evidence/run.log"
grep -Fx "RESET_OK mode=$mode operation=A,B failure=post-startup cleanup=3" "$evidence/run.log"
