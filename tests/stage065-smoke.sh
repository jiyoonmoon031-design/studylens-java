#!/usr/bin/env bash
# Run from repository root after javac; requires a graphical desktop or Xvfb.
set -eu
PROJECT=$(pwd -P)
CLASSPATH="$PROJECT/out"
TMP=$(mktemp -d "${TMPDIR:-/tmp}/studylens-s065.XXXXXX")
trap 'rm -rf "$TMP"' EXIT
mkdir -p "$TMP/fixture/data" "$TMP/fixture/examples" "$TMP/invalid"
cp "$PROJECT/data/questions.tsv" "$TMP/fixture/data/questions.tsv"
cp "$PROJECT/examples/demo-attempts.tsv" "$TMP/fixture/examples/demo-attempts.tsv"
cd "$TMP/fixture"
touch .stage065-isolated
java -cp "$CLASSPATH" Stage065LaunchTest --gui
echo 'PASS G671 Main LIVE GUI launch and window close'
java -cp "$CLASSPATH" Stage065LaunchTest --gui --demo
echo 'PASS G672 Main DEMO GUI launch with --gui --demo'
java -cp "$CLASSPATH" Stage065LaunchTest --demo --gui
echo 'PASS G673 Main DEMO GUI launch with --demo --gui and runtime restore'
cmp data/questions.tsv "$PROJECT/data/questions.tsv"
cmp examples/demo-attempts.tsv "$PROJECT/examples/demo-attempts.tsv"
echo 'PASS G674 public seeds unchanged'
cd "$TMP/invalid"
set +e
java -cp "$CLASSPATH" Main --gui --gui > "$TMP/invalid.log" 2>&1
CODE=$?
set -e
test "$CODE" -eq 2
grep -Fq 'Usage:' "$TMP/invalid.log"
test ! -e runtime
echo 'PASS G675 duplicate flags rejected without runtime creation'
set +e
java -Djava.awt.headless=true -cp "$CLASSPATH" Main --gui --demo > "$TMP/headless.log" 2>&1
CODE=$?
set -e
test "$CODE" -eq 1
grep -Fq 'GUI requires a graphical desktop.' "$TMP/headless.log"
test ! -e runtime
echo 'PASS G676 headless GUI rejected without runtime creation'
echo 'Stage 06.5 Main GUI smoke: 6 passed, 0 failed'
