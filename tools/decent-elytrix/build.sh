#!/usr/bin/env bash
set -euo pipefail
ROOT=$(cd "$(dirname "$0")/../.." && pwd)
BASE=${1:?absolute path to DecentHolograms-2.10.2.jar}
JAVA=${JAVA:-/tmp/air-java/jdk4py/java-runtime/bin/java}
ECJ=${ECJ:-/tmp/jdt/package/server/plugins/org.eclipse.jdt.core.compiler.batch_3.45.0.v20260224-0835.jar}
ASM=${ASM:-/tmp/jdt/package/server/plugins/org.objectweb.asm_9.9.1.jar:/tmp/jdt/package/server/plugins/org.objectweb.asm.tree_9.9.1.jar:/tmp/jdt/package/server/plugins/org.objectweb.asm.tree.analysis_9.9.1.jar}
[[ $(sha256sum "$BASE"|cut -d' ' -f1) == 99bc2b7b0af7846cc45d5800ea0acfae6846d479e048b8e5995c5afa53df27be ]] || { echo 'Unexpected DH jar';exit 1; }
tmp=$(mktemp -d);trap 'rm -rf "$tmp"' EXIT;mkdir -p "$tmp/jar" "$tmp/compiled" "$tmp/patch"
(cd "$tmp/jar" && unzip -q "$BASE")
"$JAVA" -jar "$ECJ" -21 -proc:none -nowarn -encoding UTF-8 -cp "$BASE" -d "$tmp/compiled" $(find "$ROOT/tools/decent-elytrix/test/stubs/org" -name '*.java') $(find "$ROOT/tools/decent-elytrix/src" -name '*.java') "$ROOT/tools/decent-elytrix/test/EventFrameTest.java" "$ROOT/tools/decent-elytrix/test/StyleTest.java" "$ROOT/tools/decent-elytrix/test/HolidayEffectsTest.java"
"$JAVA" -Xverify:all -cp "$tmp/compiled:$BASE" ru.elytrix.decent.EventFrameTest
"$JAVA" -Xverify:all -cp "$tmp/compiled:$BASE" ru.elytrix.decent.StyleTest
"$JAVA" -Xverify:all -cp "$tmp/compiled:$BASE" ru.elytrix.decent.HolidayEffectsTest
"$JAVA" -jar "$ECJ" -21 -proc:none -nowarn -cp "$ASM" -d "$tmp/patch" "$ROOT/tools/decent-elytrix/transform/PatchDecent.java" "$ROOT/tools/decent-elytrix/test/VerifyDecent.java"
"$JAVA" -cp "$tmp/patch:$ASM" PatchDecent "$tmp/jar"
cp -R "$tmp/compiled/ru" "$tmp/jar/"; rm -f "$tmp/jar/ru/elytrix/decent/EventFrameTest.class" "$tmp/jar/ru/elytrix/decent/StyleTest.class" "$tmp/jar/ru/elytrix/decent/HolidayEffectsTest"*.class
mkdir -p "$tmp/jar/elytrix-events"
cp "$ROOT/tools/decent-elytrix/resources/"*.yml "$tmp/jar/elytrix-events/"
sed -i 's/^folia-supported: true/folia-supported: false/' "$tmp/jar/plugin.yml"
(cd "$tmp/jar" && zip -qr "$ROOT/finalbuild/DecentHolograms-Elytrix-TEST4.jar" .)
unzip -t "$ROOT/finalbuild/DecentHolograms-Elytrix-TEST4.jar" | tail -1
"$JAVA" -cp "$tmp/patch:$ASM" VerifyDecent "$ROOT/finalbuild/DecentHolograms-Elytrix-TEST4.jar"
