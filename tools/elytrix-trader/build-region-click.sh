#!/usr/bin/env bash
set -euo pipefail
ROOT=$(cd "$(dirname "$0")/../.." && pwd)
BASE=${1:-$ROOT/finalbuild/ElytrixTrader-TEST7.jar}
JAVA=${JAVA:-/tmp/air-java/jdk4py/java-runtime/bin/java}
ECJ=${ECJ:-/tmp/jdt/package/server/plugins/org.eclipse.jdt.core.compiler.batch_3.45.0.v20260224-0835.jar}
JOML=${JOML:-/tmp/joml/BLib.jar}
[[ $(sha256sum "$BASE"|cut -d' ' -f1) == cdbaec47f0230f34473996bcb93962da8b651c63bf97b1fda06f2e36db3009e7 ]] || { echo 'Unexpected TEST7 jar';exit 1; }
tmp=$(mktemp -d);trap 'rm -rf "$tmp"' EXIT;mkdir -p "$tmp/jar" "$tmp/compiled"
(cd "$tmp/jar" && unzip -q "$BASE")
"$JAVA" -jar "$ECJ" -21 -proc:none -nowarn -encoding UTF-8 -cp "$JOML" -d "$tmp/compiled" $(find "$ROOT/tools/elytrix-trader/test/stubs" -name '*.java') "$ROOT/tools/elytrix-trader/src/ru/rooyzee/elytrixtrader/patch/TraderHitbox.java" "$ROOT/tools/elytrix-trader/test/HitboxTest.java"
"$JAVA" -Xverify:all -cp "$tmp/compiled:$JOML" ru.rooyzee.elytrixtrader.patch.HitboxTest
cp "$tmp/compiled/ru/rooyzee/elytrixtrader/patch/TraderHitbox"*.class "$tmp/jar/ru/rooyzee/elytrixtrader/patch/"
(cd "$tmp/jar" && zip -qr "$ROOT/finalbuild/ElytrixTrader-TEST8.jar" .)
unzip -t "$ROOT/finalbuild/ElytrixTrader-TEST8.jar" | tail -1
