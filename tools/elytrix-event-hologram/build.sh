#!/usr/bin/env bash
set -euo pipefail
ROOT=$(cd "$(dirname "$0")/../.." && pwd)
JAVA=${JAVA:-/tmp/air-java/jdk4py/java-runtime/bin/java}
ECJ=${ECJ:-/tmp/jdt/package/server/plugins/org.eclipse.jdt.core.compiler.batch_3.45.0.v20260224-0835.jar}
tmp=$(mktemp -d);trap 'rm -rf "$tmp"' EXIT;mkdir -p "$tmp/classes" "$tmp/jar"
"$JAVA" -jar "$ECJ" -21 -proc:none -nowarn -encoding UTF-8 -d "$tmp/classes" $(find "$ROOT/tools/elytrix-event-hologram/test/stubs" -name '*.java') $(find "$ROOT/tools/elytrix-event-hologram/src" -name '*.java') "$ROOT/tools/elytrix-event-hologram/test/EventTest.java"
"$JAVA" -Xverify:all -cp "$tmp/classes" EventTest
cp -R "$tmp/classes/ru" "$tmp/jar/";cp "$ROOT/tools/elytrix-event-hologram/plugin.yml" "$tmp/jar/"
(cd "$tmp/jar" && zip -qr "$ROOT/finalbuild/ElytrixEvents-Hologram-TEST1/ElytrixEventsHologram.jar" .)
unzip -t "$ROOT/finalbuild/ElytrixEvents-Hologram-TEST1/ElytrixEventsHologram.jar" | tail -1
