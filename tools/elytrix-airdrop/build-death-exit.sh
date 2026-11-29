#!/usr/bin/env bash
set -euo pipefail
ROOT=$(cd "$(dirname "$0")/../.." && pwd)
BASE=${1:-$ROOT/finalbuild/ElytrixAirdrop-TEST23.jar}
JAVA=${JAVA:-/tmp/air-java/jdk4py/java-runtime/bin/java}
ECJ=${ECJ:-/tmp/jdt/package/server/plugins/org.eclipse.jdt.core.compiler.batch_3.45.0.v20260224-0835.jar}
ASM=${ASM:-/tmp/jdt/package/server/plugins/org.objectweb.asm_9.9.1.jar:/tmp/jdt/package/server/plugins/org.objectweb.asm.tree_9.9.1.jar:/tmp/jdt/package/server/plugins/org.objectweb.asm.tree.analysis_9.9.1.jar}
[[ $(sha256sum "$BASE"|cut -d' ' -f1) == ce677cdc58125139306471f4215d28c81235a8c48b18e06ddf564a868d354aeb ]] || { echo 'Unexpected TEST23 jar';exit 1; }
tmp=$(mktemp -d);trap 'rm -rf "$tmp"' EXIT;mkdir -p "$tmp/jar" "$tmp/compiled" "$tmp/patch"
(cd "$tmp/jar" && unzip -q "$BASE")
"$JAVA" -jar "$ECJ" -21 -proc:none -nowarn -encoding UTF-8 -d "$tmp/compiled" $(find "$ROOT/tools/elytrix-airdrop/test/death-stubs" -name '*.java') "$ROOT/tools/elytrix-airdrop/src/ru/rooyzee/elytrixairdrop/patch/FireDeathSpawn.java" "$ROOT/tools/elytrix-airdrop/test/FireDeathSpawnTest.java"
"$JAVA" -Xverify:all -cp "$tmp/compiled" FireDeathSpawnTest
"$JAVA" -jar "$ECJ" -21 -proc:none -nowarn -encoding UTF-8 -cp "$ASM" -d "$tmp/patch" "$ROOT/tools/elytrix-airdrop/transform/PatchDeathExit.java" "$ROOT/tools/elytrix-airdrop/test/DeathPatchTest.java"
"$JAVA" -cp "$tmp/patch:$ASM" PatchDeathExit "$tmp/jar"
cp "$tmp/compiled/ru/rooyzee/elytrixairdrop/patch/FireDeathSpawn.class" "$tmp/jar/ru/rooyzee/elytrixairdrop/patch/"
(cd "$tmp/jar" && zip -qr "$ROOT/finalbuild/ElytrixAirdrop-TEST24.jar" .)
unzip -t "$ROOT/finalbuild/ElytrixAirdrop-TEST24.jar" | tail -1
"$JAVA" -cp "$tmp/patch:$ASM" DeathPatchTest "$ROOT/finalbuild/ElytrixAirdrop-TEST24.jar"
