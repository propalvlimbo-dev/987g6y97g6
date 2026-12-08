#!/usr/bin/env bash
set -euo pipefail
ROOT=$(cd "$(dirname "$0")/../.." && pwd)
JAVA=${JAVA:-/tmp/air-java/jdk4py/java-runtime/bin/java}
ECJ=${ECJ:-/tmp/jdt/package/server/plugins/org.eclipse.jdt.core.compiler.batch_3.45.0.v20260224-0835.jar}
DH=${DH:-/tmp/dh.jar}
tmp=$(mktemp -d);trap 'rm -rf "$tmp"' EXIT;mkdir -p "$tmp/tests" "$tmp/actual" "$tmp/jar"
"$JAVA" -jar "$ECJ" -21 -proc:none -nowarn -encoding UTF-8 -d "$tmp/tests" $(find "$ROOT/tools/elytrix-event-display/test/stubs" -name '*.java') $(find "$ROOT/tools/elytrix-event-display/src" -name '*.java') "$ROOT/tools/elytrix-event-display/test/DisplayTest.java"
"$JAVA" -Xverify:all -cp "$tmp/tests" DisplayTest
# Compile against the supplied DecentHolograms API, not the DH test stubs.
"$JAVA" -jar "$ECJ" -21 -proc:none -nowarn -encoding UTF-8 -cp "$DH" -d "$tmp/actual" $(find "$ROOT/tools/elytrix-event-display/test/stubs/org" -name '*.java') $(find "$ROOT/tools/elytrix-event-display/src" -name '*.java')
cp -R "$tmp/actual/ru" "$tmp/jar/";cp "$ROOT/tools/elytrix-event-display/plugin.yml" "$tmp/jar/"
(cd "$tmp/jar" && zip -qr "$ROOT/finalbuild/ElytrixEvents-Display-TEST2/ElytrixEventsHologram.jar" .)
unzip -t "$ROOT/finalbuild/ElytrixEvents-Display-TEST2/ElytrixEventsHologram.jar" | tail -1

"$JAVA" -jar "$ECJ" -21 -proc:none -nowarn -cp "$DH" -d "$tmp/tests" "$ROOT/tools/elytrix-event-display/test/RealDHConfigTest.java"
"$JAVA" -cp "$tmp/tests:$DH" RealDHConfigTest "$ROOT/finalbuild/ElytrixEvents-Display-TEST2/DecentHolograms/displays/elytrix_event_title.yml" "$ROOT/finalbuild/ElytrixEvents-Display-TEST2/DecentHolograms/displays/elytrix_event_body.yml"
