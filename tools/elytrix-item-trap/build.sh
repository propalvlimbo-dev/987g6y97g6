#!/usr/bin/env bash
set -euo pipefail
ROOT=$(cd "$(dirname "$0")/../.." && pwd);BASE=${1:-$ROOT/finalbuild/ElytrixItem-fix8.jar}
JAVA=${JAVA:-/tmp/air-java/jdk4py/java-runtime/bin/java};ECJ=${ECJ:-/tmp/jdt/package/server/plugins/org.eclipse.jdt.core.compiler.batch_3.45.0.v20260224-0835.jar};ASM=${ASM:-/tmp/jdt/package/server/plugins/org.objectweb.asm_9.9.1.jar:/tmp/jdt/package/server/plugins/org.objectweb.asm.tree_9.9.1.jar:/tmp/jdt/package/server/plugins/org.objectweb.asm.tree.analysis_9.9.1.jar}
[[ $(sha256sum "$BASE"|cut -d' ' -f1) == 6d0e4340589f1db99d3e806f247f704b2a4236ed1e8aef37eec3f2b784c8d51f ]] || { echo 'Unexpected ElytrixItem base';exit 1; }
tmp=$(mktemp -d);trap 'rm -rf "$tmp"' EXIT;mkdir -p "$tmp/jar" "$tmp/tool";(cd "$tmp/jar" && unzip -q "$BASE")
"$JAVA" -jar "$ECJ" -21 -proc:none -nowarn -cp "$ASM" -d "$tmp/tool" "$ROOT/tools/elytrix-item-trap/PatchTrapDamage.java"
"$JAVA" -cp "$tmp/tool:$ASM" PatchTrapDamage "$tmp/jar"
(cd "$tmp/jar" && zip -qr "$ROOT/finalbuild/ElytrixItem-fix9.jar" .)
unzip -t "$ROOT/finalbuild/ElytrixItem-fix9.jar" | tail -1
