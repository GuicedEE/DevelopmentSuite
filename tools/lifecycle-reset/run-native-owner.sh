#!/usr/bin/env bash
set -euo pipefail

lane=${1:?Specify core, cerial, excel, jcache, mail, kafka, rabbit, ibmmq, or representations}
root=$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)
case "$lane" in
    core)
        fixture=lifecycle-reset
        stage="$root/tools/lifecycle-reset/target"
        entry=com.guicedee.acceptance.reset/com.guicedee.acceptance.reset.ResetProbe
        ;;
    cerial)
        fixture=cerial-reset
        stage="$root/tools/lifecycle-reset/cerial/target"
        entry=com.guicedee.acceptance.cerial/com.guicedee.acceptance.cerial.CerialResetProbe
        ;;
    excel)
        fixture=excel-reset
        stage="$root/tools/lifecycle-reset/excel/target"
        entry=com.guicedee.acceptance.excel/com.guicedee.acceptance.excel.ExcelResetProbe
        ;;
    jcache)
        fixture=jcache-reset
        stage="$root/tools/lifecycle-reset/jcache/target"
        entry=com.guicedee.acceptance.jcache/com.guicedee.acceptance.jcache.JCacheResetProbe
        ;;
    mail)
        fixture=mail-reset
        stage="$root/tools/lifecycle-reset/mail/target"
        entry=com.guicedee.acceptance.mail/com.guicedee.acceptance.mail.MailResetProbe
        ;;
    kafka)
        fixture=kafka-reset
        stage="$root/tools/lifecycle-reset/kafka/target"
        entry=com.guicedee.acceptance.kafka/com.guicedee.acceptance.kafka.KafkaResetProbe
        ;;
    rabbit)
        fixture=rabbit-reset
        stage="$root/tools/lifecycle-reset/rabbit/target"
        entry=com.guicedee.acceptance.rabbit/com.guicedee.acceptance.rabbit.RabbitResetProbe
        ;;
    ibmmq)
        fixture=ibmmq-reset
        stage="$root/tools/lifecycle-reset/ibmmq/target"
        entry=com.guicedee.acceptance.ibmmq/com.guicedee.acceptance.ibmmq.IBMMQResetProbe
        ;;
    representations)
        fixture=representations-reset
        stage="$root/tools/lifecycle-reset/representations/target"
        entry=com.guicedee.acceptance.representations/com.guicedee.acceptance.representations.NativeRepresentationResetProbe
        ;;
    *) echo "Unknown lifecycle probe: $lane" >&2; exit 2 ;;
esac

mkdir -p "${2:?Specify an evidence directory}"
evidence=$(cd "$2" && pwd)
native_image=$(command -v native-image)
scratch=$(mktemp -d)
trap 'rm -rf -- "$scratch"' EXIT
cp "$stage/$fixture.jar" "$scratch/"
cp -r "$stage/modules" "$scratch/"
cd "$scratch"

"$native_image" --version > "$evidence/toolchain.txt"
options=(--no-fallback --features=com.guicedee.nativeimage.GuiceNativeFeature
    --add-opens=io.netty.common/io.netty.util=org.graalvm.nativeimage.builder
    --add-opens=io.netty.common/io.netty.util.internal.svm=org.graalvm.nativeimage.builder
    --initialize-at-run-time=io.netty
    -H:+UnlockExperimentalVMOptions -H:+SharedArenaSupport -H:-UnlockExperimentalVMOptions)
if [[ $lane == cerial ]]; then
    options+=(--enable-native-access=com.fazecast.jSerialComm)
elif [[ $lane == jcache ]]; then
    hazelcast=(modules/hazelcast-all-*.jar)
    mkdir hazelcast-services
    python3 "$root/tools/lifecycle-reset/jcache/hazelcast-native-metadata.py" \
        "${hazelcast[0]}" hazelcast-services/reachability-metadata.json
    cp hazelcast-services/reachability-metadata.json "$evidence/hazelcast-reachability-metadata.json"
    options+=(-H:+UnlockExperimentalVMOptions
        "-H:ConfigurationFileDirectories=$root/GuicedEE/examples/Hazelcast/native-image,$scratch/hazelcast-services"
        -H:-UnlockExperimentalVMOptions)
elif [[ $lane == kafka ]]; then
    options+=(-H:+UnlockExperimentalVMOptions -H:-AOTTrivialInline -H:-UnlockExperimentalVMOptions)
elif [[ $lane == excel ]]; then
    formats="$root/GuicedEE/examples/Representations/Formats/src/main/resources/META-INF/native-image/com.guicedee.examples/representations-example/reachability-metadata.json"
    mkdir poi-metadata
    python3 - "$formats" poi-metadata/reachability-metadata.json <<'PY'
import json
import sys
from pathlib import Path

metadata = json.loads(Path(sys.argv[1]).read_text(encoding="utf-8"))
metadata["reflection"] = [entry for entry in metadata["reflection"]
                          if not entry["type"].startswith("com.guicedee.examples.")]
Path(sys.argv[2]).write_text(json.dumps(metadata, indent=2) + "\n", encoding="utf-8")
PY
    options+=(-H:+UnlockExperimentalVMOptions -H:+AddAllCharsets
        "-H:ConfigurationFileDirectories=$scratch/poi-metadata" -H:-UnlockExperimentalVMOptions)
    cp poi-metadata/reachability-metadata.json "$evidence/poi-reachability-metadata.json"
fi
if compgen -G 'modules/angus-activation-*.jar' >/dev/null; then
    options+=(--add-reads=org.eclipse.angus.activation=org.graalvm.nativeimage
        --add-opens=org.eclipse.angus.activation/org.eclipse.angus.activation.nativeimage=org.graalvm.nativeimage.builder)
fi

# Native Image discovers each module's embedded metadata when the JARs are explicit.
printf -v dependencies ':%s' modules/*.jar
build=("$native_image" "${options[@]}" --module-path "$fixture.jar$dependencies"
    --module "$entry" -o "$evidence/$fixture")
printf '%q ' "${build[@]}" > "$evidence/build-command.txt"
printf '\n' >> "$evidence/build-command.txt"
"${build[@]}" > "$evidence/build.log" 2>&1
shopt -s nullglob
runtime_libraries=("$evidence"/*.so)
sha256sum "$fixture.jar" modules/*.jar "$evidence/$fixture" "${runtime_libraries[@]}" > "$evidence/sha256.txt"

# The broker probes run in the disposable broker network created by the caller.
if [[ $lane == kafka || $lane == mail || $lane == rabbit || $lane == ibmmq ]]; then exit 0; fi

launch=(timeout --kill-after=5 90 "$evidence/$fixture" spi)
if [[ $lane == cerial ]]; then
    launch=(python3 "$root/tools/lifecycle-reset/cerial/run-pty.py" spi "$scratch" "$evidence/$fixture")
fi
printf '%q ' "${launch[@]}" > "$evidence/run-command.txt"
printf '\n' >> "$evidence/run-command.txt"
"${launch[@]}" > "$evidence/run.log" 2>&1
case "$lane" in
    core) grep -E '^RESET_(OK|VERTX_OK)' "$evidence/run.log" ;;
    cerial) grep -E '^CERIAL_(RESET|PTY)_OK' "$evidence/run.log" ;;
    excel) grep '^EXCEL_RESET_OK' "$evidence/run.log" ;;
    jcache) grep '^JCACHE_RESET_OK' "$evidence/run.log" ;;
    representations) grep '^KOTLIN_XML_RESET_OK' "$evidence/run.log" ;;
esac
