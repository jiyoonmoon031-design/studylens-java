#!/usr/bin/env bash
# Run from project root after javac. All fixtures and runtime data are isolated.
set -eu
PROJECT=$(pwd -P)
CLASSPATH="$PROJECT/out"
TMP=$(mktemp -d "${TMPDIR:-/tmp}/studylens-s05.XXXXXX")
trap 'rm -rf "$TMP"' EXIT
mkdir -p "$TMP/fixture/data" "$TMP/fixture/examples"
cp "$PROJECT/data/questions.template.tsv" "$TMP/fixture/data/questions.tsv"
cp "$PROJECT/examples/demo-attempts.template.tsv" "$TMP/fixture/examples/demo-attempts.tsv"
cd "$TMP/fixture"
printf 'Q001\tMCQ\tBASIC\t1\tJava type?\tint\tDog\tCar\tCat\t1\tExplanation\tFixture\ttrue\nQ002\tSHORT\tOOP\t1\tClass name?\t\t\t\t\tDog\tExplanation\tFixture\ttrue\n' >> data/questions.tsv
printf 'A000001\tQ001\tBASIC\t1\t2\tfalse\t2026-11-01T00:00:00Z\t12\nA000002\tQ002\tOOP\t1\tDog\ttrue\t2026-11-01T00:01:00Z\t12\nA000003\tQ001\tBASIC\t1\t3\tfalse\t2026-11-01T00:02:00Z\t12\nA000004\tQ002\tOOP\t1\tCat\tfalse\t2026-11-01T00:03:00Z\t12\n' >> examples/demo-attempts.tsv
cp data/questions.tsv "$TMP/q-seed"
cp examples/demo-attempts.tsv "$TMP/a-seed"
printf '6\n7\n0\n' | java -cp "$CLASSPATH" Main > "$TMP/live.log"
grep -Fq '전체 풀이 0건 / 정답 0건 / 정답률 N/A' "$TMP/live.log"
grep -Fq '취약 개념: N/A' "$TMP/live.log"
grep -Fq '추천할 미해결 오답이 없습니다.' "$TMP/live.log"
cp runtime/live/attempts.tsv "$TMP/live-a"
cp runtime/live/questions.tsv "$TMP/live-q"
echo 'PASS M501 LIVE empty analytics and recommendation'

printf '6\n7\n:back\n0\n' | java -cp "$CLASSPATH" Main --demo > "$TMP/demo.log"
grep -Fq '전체 풀이 4건 / 정답 1건 / 정답률 25.0%' "$TMP/demo.log"
grep -Fq '취약 개념: BASIC' "$TMP/demo.log"
grep -Fq '1. Q001 | BASIC | 누적 오답 2회' "$TMP/demo.log"
grep -Fq '2. Q002 | OOP | 누적 오답 1회' "$TMP/demo.log"
cp runtime/demo/attempts.tsv "$TMP/demo-before"
echo 'PASS M502 DEMO analytics and ordered recommendation'

printf '7\nQ001\n:back\n7\nQ999\n0\n' | java -cp "$CLASSPATH" Main --demo > "$TMP/cancel.log"
grep -Fq '추천 목록에 없는 ID입니다.' "$TMP/cancel.log"
cmp runtime/demo/attempts.tsv "$TMP/demo-before"
echo 'PASS M503 cancelled answer and invalid recommendation ID do not save'

printf '7\nQ001\n1\n0\n' | java -cp "$CLASSPATH" Main --demo > "$TMP/retry.log"
grep -Fq '정답입니다. 오답노트에서 해결되었습니다.' "$TMP/retry.log"
grep -Fq '[복습 추천 갱신]' "$TMP/retry.log"
grep -Fq '1. Q002 | OOP | 누적 오답 1회' "$TMP/retry.log"
test "$(wc -l < runtime/demo/attempts.tsv | tr -d '[:space:]')" -eq 6
# The previously wrong Q001 submissions must remain present after a correct retry.
test "$(awk -F '\t' '$2=="Q001" && $6=="false" {count++} END {print count+0}' runtime/demo/attempts.tsv)" -eq 2
echo 'PASS M504 retry persists and refreshes recommendation; historical errors retained'

printf '6\n7\n:back\n0\n' | java -cp "$CLASSPATH" Main --demo > "$TMP/restart.log"
grep -Fq '전체 풀이 5건 / 정답 2건 / 정답률 40.0%' "$TMP/restart.log"
grep -Fq '1. Q002 | OOP | 누적 오답 1회' "$TMP/restart.log"
if grep -Fq 'Q001 | BASIC | 누적 오답' "$TMP/restart.log"; then
    echo 'FAIL M505 resolved question returned' >&2; exit 1
fi
cmp runtime/live/attempts.tsv "$TMP/live-a"
cmp runtime/live/questions.tsv "$TMP/live-q"
cmp data/questions.tsv "$TMP/q-seed"
cmp examples/demo-attempts.tsv "$TMP/a-seed"
echo 'PASS M505 restart analytics, LIVE/DEMO and source seed isolation'
echo 'Stage 05 Main smoke: 5 passed, 0 failed'
