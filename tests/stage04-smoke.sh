#!/usr/bin/env bash
# Run from the project root after javac. The real runtime is never touched.
set -eu
PROJECT=$(pwd -P)
CLASSPATH="$PROJECT/out"
TMP=$(mktemp -d "${TMPDIR:-/tmp}/studylens-s04.XXXXXX")
trap 'rm -rf "$TMP"' EXIT

mkdir -p "$TMP/fixture/data" "$TMP/fixture/examples" "$TMP/missing"
cp "$PROJECT/data/questions.template.tsv" "$TMP/fixture/data/questions.tsv"
cp "$PROJECT/examples/demo-attempts.template.tsv" "$TMP/fixture/examples/demo-attempts.tsv"
printf 'Q001\tMCQ\tBASIC\t1\tJava type?\tint\tDog\tCar\tCat\t1\tExplanation\tFixture\ttrue\n' >> "$TMP/fixture/data/questions.tsv"
printf 'A000001\tQ001\tBASIC\t1\t2\tfalse\t2026-11-01T00:00:00Z\t12\n' >> "$TMP/fixture/examples/demo-attempts.tsv"
cp "$TMP/fixture/data/questions.tsv" "$TMP/q-seed-before"
cp "$TMP/fixture/examples/demo-attempts.tsv" "$TMP/a-seed-before"

cd "$TMP/fixture"
printf '0\n' | java -cp "$CLASSPATH" Main > "$TMP/live.log"
grep -Fq 'Loaded: 1 questions, 0 attempts' "$TMP/live.log"
grep -Fq 'StudyLens를 종료합니다.' "$TMP/live.log"
cp runtime/live/questions.tsv "$TMP/live-q-before"
cp runtime/live/attempts.tsv "$TMP/live-a-before"
echo 'PASS M401 LIVE initialization and console exit'

printf '0\n' | java -cp "$CLASSPATH" Main --demo > "$TMP/demo.log"
grep -Fq 'Loaded: 1 questions, 1 attempts' "$TMP/demo.log"
cmp runtime/live/questions.tsv "$TMP/live-q-before"
cmp runtime/live/attempts.tsv "$TMP/live-a-before"
cmp data/questions.tsv "$TMP/q-seed-before"
cmp examples/demo-attempts.tsv "$TMP/a-seed-before"
echo 'PASS M402 DEMO isolation and seed preservation'

java -cp "$CLASSPATH" Main --demo < /dev/null > "$TMP/eof.log"
grep -Fq 'Loaded: 1 questions, 1 attempts' "$TMP/eof.log"
grep -Fq '입력이 종료되어 StudyLens를 종료합니다.' "$TMP/eof.log"
echo 'PASS M403 restart and EOF'

printf 'corrupt\n' > runtime/demo/attempts.tsv
cp runtime/demo/attempts.tsv "$TMP/corrupt-before"
if java -cp "$CLASSPATH" Main --demo > "$TMP/corrupt.log" 2>&1; then
  echo 'FAIL M404 corrupt data accepted' >&2; exit 1
fi
grep -Fq '시작 실패:' "$TMP/corrupt.log"
cmp runtime/demo/attempts.tsv "$TMP/corrupt-before"
echo 'PASS M404 corrupt runtime fail closed'

rm runtime/demo/attempts.tsv
if java -cp "$CLASSPATH" Main --demo > "$TMP/partial.log" 2>&1; then
  echo 'FAIL M405 partial runtime accepted' >&2; exit 1
fi
test ! -e runtime/demo/attempts.tsv
grep -Fq '부분 초기화' "$TMP/partial.log"
echo 'PASS M405 partial runtime not recreated'

cd "$TMP/missing"
if java -cp "$CLASSPATH" Main > "$TMP/missing.log" 2>&1; then
  echo 'FAIL M406 missing seed accepted' >&2; exit 1
fi
grep -Fq '초기 문제 데이터 없음' "$TMP/missing.log"
test ! -e runtime
echo 'PASS M406 missing seed does not create runtime'

set +e
java -cp "$CLASSPATH" Main --invalid > "$TMP/args.log" 2>&1
STATUS=$?
set -e
test "$STATUS" -eq 2
grep -Fq 'Usage:' "$TMP/args.log"
test ! -e runtime
echo 'PASS M407 invalid launch argument'
echo 'Stage 04 Main smoke: 7 passed, 0 failed'
