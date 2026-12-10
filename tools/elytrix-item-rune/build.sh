#!/usr/bin/env bash
set -euo pipefail
# Builds ElytrixItem fix10 (rune awakening only from player kills)
# on top of fix9 (trap damage removal). Usage: build.sh [fix9.jar]
ROOT=$(cd "$(dirname "$0")/../.." && pwd)
BASE=${1:-$ROOT/finalbuild/ElytrixItem-fix9.jar}
JAVA=${JAVA:-/tmp/pylibs/jdk4py/java-runtime/bin/java}
PLUGINS=${PLUGINS:-/tmp/jdt/node_modules/@vscjava/java-language-server/server/plugins}
ECJ=${ECJ:-$PLUGINS/org.eclipse.jdt.core.compiler.batch_3.45.0.v20260224-0835.jar}
ASM=${ASM:-$PLUGINS/org.objectweb.asm_9.9.1.jar:$PLUGINS/org.objectweb.asm.tree_9.9.1.jar:$PLUGINS/org.objectweb.asm.tree.analysis_9.9.1.jar}
[[ $(sha256sum "$BASE" | cut -d' ' -f1) == 8e90216af12b6e69252bf13d1afd6ec14c302608f7d56f629a77ce2d006f64bc ]] || { echo 'Unexpected ElytrixItem fix9 base'; exit 1; }
tmp=$(mktemp -d); trap 'rm -rf "$tmp"' EXIT
mkdir -p "$tmp/jar" "$tmp/tool"
(cd "$tmp/jar" && unzip -q "$BASE")
"$JAVA" -jar "$ECJ" -21 -proc:none -nowarn -cp "$ASM" -d "$tmp/tool" "$ROOT/tools/elytrix-item-rune/PatchRuneKills.java"
"$JAVA" -cp "$tmp/tool:$ASM" PatchRuneKills "$tmp/jar"
sed -i "s/version: '2.5.7-fix8'/version: '2.5.7-fix10'/" "$tmp/jar/plugin.yml"
grep -q "version: '2.5.7-fix10'" "$tmp/jar/plugin.yml" || { echo 'plugin.yml version bump failed'; exit 1; }
(cd "$tmp/jar" && zip -qr "$ROOT/finalbuild/ElytrixItem-fix10.jar" .)
unzip -t "$ROOT/finalbuild/ElytrixItem-fix10.jar" | tail -1
echo "Built $ROOT/finalbuild/ElytrixItem-fix10.jar"
