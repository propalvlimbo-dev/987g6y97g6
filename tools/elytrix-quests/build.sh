#!/usr/bin/env bash
set -euo pipefail

# Builds the 1.21.4 test JAR from the original ElytrixQuests JAR.
# Required environment:
#   JAVA  - Java 21+ executable
#   ECJ   - Eclipse JDT batch compiler JAR
#   ASM   - colon-separated ASM core/tree JARs
# Usage: tools/elytrix-quests/build.sh /path/to/ElytrixQuests-1.0.0-heads-fixed.jar
ROOT=$(cd "$(dirname "$0")/../.." && pwd)
HERE="$ROOT/tools/elytrix-quests"
JAVA=${JAVA:-/tmp/pylibs/jdk4py/java-runtime/bin/java}
ECJ=${ECJ:-/tmp/jdt/node_modules/@vscjava/java-language-server/server/plugins/org.eclipse.jdt.core.compiler.batch_3.45.0.v20260224-0835.jar}
ASM=${ASM:-/tmp/jdt/node_modules/@vscjava/java-language-server/server/plugins/org.objectweb.asm_9.9.1.jar:/tmp/jdt/node_modules/@vscjava/java-language-server/server/plugins/org.objectweb.asm.tree_9.9.1.jar}
INPUT=${1:?usage: build.sh /path/to/ElytrixQuests-1.0.0-heads-fixed.jar}
OUTPUT=${2:-"$ROOT/finalbuild/ElytrixQuests-1.21.4-TEST5.jar"}

tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
mkdir -p "$tmp/helper" "$tmp/tools" "$ROOT/finalbuild"

"$JAVA" -jar "$ECJ" -21 -proc:none -nowarn -encoding UTF-8 \
  -cp "$INPUT" -d "$tmp/helper" \
  $(find "$HERE/stubs" -name '*.java' | sort) \
  $(find "$HERE/src" -name '*.java' | sort)

"$JAVA" -jar "$ECJ" -21 -proc:none -nowarn -encoding UTF-8 \
  -cp "$ASM" -d "$tmp/tools" \
  "$HERE/transform/Transform.java" "$HERE/test/VerifyQuestPatch.java"

"$JAVA" -cp "$tmp/tools:$ASM" Transform \
  "$INPUT" "$OUTPUT" "$HERE/resources" \
  "$tmp/helper"

"$JAVA" -cp "$tmp/tools:$ASM" VerifyQuestPatch "$OUTPUT"
echo "Built $OUTPUT"
