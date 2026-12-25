#!/usr/bin/env bash
# Compiles the voice code and runs VoicePickerTest on a computer, with stand-in Android classes and a stand-in engine.
#   KOTLIN_LIB=<folder with the Kotlin 2.0 compiler jars, such as a Gradle 8.14 lib folder> JSON_JAR=<org.json jar> ./run-voice-picker-test.sh
set -euo pipefail
here=$(cd "$(dirname "$0")" && pwd); voice=$here/..; repo=$voice/../..
work=$(mktemp -d); trap 'rm -rf "$work"' EXIT
std=$(ls "$KOTLIN_LIB"/kotlin-stdlib-2*.jar)
mkdir -p "$work/out" "$work/bin"
printf '#!/bin/sh\nFAKE_LOG=%s/run/zonos.jsonl exec python3 -I %s/fake_zonos3_server.py "$@"\n' "$work" "$here" > "$work/bin/libzonos3server.so"
printf '#!/bin/sh\nexec python3 -I %s/fake_spk_simple.py "$@"\n' "$here" > "$work/bin/libzonos3spk.so"
chmod +x "$work"/bin/*; mkdir -p "$work/run"
java -cp "$KOTLIN_LIB/*" org.jetbrains.kotlin.cli.jvm.K2JVMCompiler -no-stdlib -no-reflect -nowarn -cp "$std:$JSON_JAR" -d "$work/out" \
  "$here/VoicePickerTest.kt" "$here"/stubs/{android,ui,widgets,view,player,linkify,media,pm,util,alibaba-stub}.kt \
  "$voice"/voices/*.kt "$voice"/zonos/*.kt "$voice"/alibaba/{CosyVoiceServer,VoiceMaster}.kt
java -cp "$work/out:$std:$JSON_JAR" VoicePickerTestKt "$work/run" "$repo" "$work/bin"
