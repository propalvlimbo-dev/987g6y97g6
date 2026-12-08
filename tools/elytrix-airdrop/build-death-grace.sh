#!/usr/bin/env bash
set -euo pipefail
ROOT=$(cd "$(dirname "$0")/../.." && pwd)
BASE=${1:-$ROOT/finalbuild/ElytrixAirdrop-TEST24.jar}
JAVA=${JAVA:-/tmp/air-java/jdk4py/java-runtime/bin/java}
ECJ=${ECJ:-/tmp/jdt/package/server/plugins/org.eclipse.jdt.core.compiler.batch_3.45.0.v20260224-0835.jar}
ASM=${ASM:-/tmp/jdt/package/server/plugins/org.objectweb.asm_9.9.1.jar:/tmp/jdt/package/server/plugins/org.objectweb.asm.tree_9.9.1.jar:/tmp/jdt/package/server/plugins/org.objectweb.asm.tree.analysis_9.9.1.jar}
[[ $(sha256sum "$BASE"|cut -d' ' -f1) == c79fe1d6a1a4adcf2f30f6f826cb5727b1c67d7cf2b4a40327a49e61a2feccd2 ]] || { echo 'Unexpected TEST24';exit 1; }
tmp=$(mktemp -d);trap 'rm -rf "$tmp"' EXIT;mkdir -p "$tmp/jar" "$tmp/classes" "$tmp/patch"
(cd "$tmp/jar" && unzip -q "$BASE")
"$JAVA" -jar "$ECJ" -21 -proc:none -nowarn -encoding UTF-8 -d "$tmp/classes" "$ROOT/tools/elytrix-airdrop/src/ru/rooyzee/elytrixairdrop/patch/FireDeathGrace.java" "$ROOT/tools/elytrix-airdrop/test/FireDeathGraceTest.java"
"$JAVA" -Xverify:all -cp "$tmp/classes" FireDeathGraceTest
"$JAVA" -jar "$ECJ" -21 -proc:none -nowarn -cp "$ASM" -d "$tmp/patch" "$ROOT/tools/elytrix-airdrop/transform/PatchDeathGrace.java" "$ROOT/tools/elytrix-airdrop/test/DeathGraceBytecodeTest.java" "$ROOT/tools/elytrix-airdrop/test/DeathPatchTest.java"
"$JAVA" -cp "$tmp/patch:$ASM" PatchDeathGrace "$tmp/jar"
cp "$tmp/classes/ru/rooyzee/elytrixairdrop/patch/FireDeathGrace.class" "$tmp/jar/ru/rooyzee/elytrixairdrop/patch/"
(cd "$tmp/jar" && zip -qr "$ROOT/finalbuild/ElytrixAirdrop-TEST25.jar" .)
unzip -t "$ROOT/finalbuild/ElytrixAirdrop-TEST25.jar" | tail -1
"$JAVA" -cp "$tmp/patch:$ASM" DeathGraceBytecodeTest "$ROOT/finalbuild/ElytrixAirdrop-TEST25.jar"
"$JAVA" -cp "$tmp/patch:$ASM" DeathPatchTest "$ROOT/finalbuild/ElytrixAirdrop-TEST25.jar"
