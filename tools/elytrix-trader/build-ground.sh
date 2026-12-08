#!/usr/bin/env bash
set -euo pipefail
ROOT=$(cd "$(dirname "$0")/../.." && pwd)
BASE=${1:-$ROOT/finalbuild/ElytrixTrader-TEST8.jar}
JAVA=${JAVA:-/tmp/air-java/jdk4py/java-runtime/bin/java}
ECJ=${ECJ:-/tmp/jdt/package/server/plugins/org.eclipse.jdt.core.compiler.batch_3.45.0.v20260224-0835.jar}
ASM=${ASM:-/tmp/jdt/package/server/plugins/org.objectweb.asm_9.9.1.jar:/tmp/jdt/package/server/plugins/org.objectweb.asm.tree_9.9.1.jar:/tmp/jdt/package/server/plugins/org.objectweb.asm.tree.analysis_9.9.1.jar}
[[ $(sha256sum "$BASE"|cut -d' ' -f1) == 789924ee337145401a705c0bdad26c14033b21829d79b9c03d4a0a2a0352cc51 ]] || exit 1
tmp=$(mktemp -d);trap 'rm -rf "$tmp"' EXIT;mkdir -p "$tmp/jar" "$tmp/patch"; (cd "$tmp/jar" && unzip -q "$BASE")
"$JAVA" -jar "$ECJ" -21 -proc:none -nowarn -cp "$ASM" -d "$tmp/patch" "$ROOT/tools/elytrix-trader/test9/"*.java
"$JAVA" -cp "$tmp/patch:$ASM" PatchGround "$tmp/jar"
(cd "$tmp/jar" && zip -qr "$ROOT/finalbuild/ElytrixTrader-TEST9.jar" .)
unzip -t "$ROOT/finalbuild/ElytrixTrader-TEST9.jar" | tail -1
"$JAVA" -cp "$tmp/patch:$ASM" VerifyGround "$ROOT/finalbuild/ElytrixTrader-TEST9.jar"
