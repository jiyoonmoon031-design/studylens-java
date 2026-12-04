#!/usr/bin/env bash
# Run from project root after javac; use copies of public seeds in a temporary directory.
set -eu
PROJECT=$(pwd -P)
CLASSPATH="$PROJECT/out"
TMP=$(mktemp -d "${TMPDIR:-/tmp}/studylens-s06.XXXXXX")
trap 'rm -rf "$TMP"' EXIT
mkdir -p "$TMP/fixture/data" "$TMP/fixture/examples"
cp "$PROJECT/data/questions.tsv" "$TMP/fixture/data/questions.tsv"
cp "$PROJECT/examples/demo-attempts.tsv" "$TMP/fixture/examples/demo-attempts.tsv"
cd "$TMP/fixture"

printf '6\n7\n0\n' | java -cp "$CLASSPATH" Main > "$TMP/live.log"
grep -Fq 'Loaded: 60 questions, 0 attempts' "$TMP/live.log"
grep -Fq '전체 풀이 0건 / 정답 0건 / 정답률 N/A' "$TMP/live.log"
grep -Fq '추천할 미해결 오답이 없습니다.' "$TMP/live.log"
cp runtime/live/questions.tsv "$TMP/live-questions"
cp runtime/live/attempts.tsv "$TMP/live-attempts"
echo 'PASS M601 fresh LIVE 60 questions and zero attempts'

printf '6\n7\n:back\n0\n' | java -cp "$CLASSPATH" Main --demo > "$TMP/demo.log"
grep -Fq 'Loaded: 60 questions, 200 attempts' "$TMP/demo.log"
grep -Fq '전체 풀이 200건 / 정답 136건 / 정답률 68.0%' "$TMP/demo.log"
grep -Fq '취약 개념: EXCEPTION_IO' "$TMP/demo.log"
echo 'PASS M602 fresh DEMO 200 attempts, 68.0 percent and weakest topic'

# Check each of the six topic rows (without depending on fixed whitespace).
awk '$1=="BASIC" && $2==40 && $3==38 && $4=="95.0%"{a=1}
$1=="LOOP" && $2==40 && $3==34 && $4=="85.0%"{b=1}
$1=="OOP" && $2==30 && $3==24 && $4=="80.0%"{c=1}
$1=="INHERIT" && $2==30 && $3==18 && $4=="60.0%"{d=1}
$1=="COLLECTION" && $2==30 && $3==15 && $4=="50.0%"{e=1}
$1=="EXCEPTION_IO" && $2==30 && $3==7 && $4=="23.3%"{f=1}
END {exit !(a&&b&&c&&d&&e&&f)}' "$TMP/demo.log"
grep -Fq '1. Q051 | EXCEPTION_IO | 누적 오답 3회' "$TMP/demo.log"
grep -Fq '2. Q054 | EXCEPTION_IO | 누적 오답 3회' "$TMP/demo.log"
grep -Fq '3. Q056 | EXCEPTION_IO | 누적 오답 3회' "$TMP/demo.log"
echo 'PASS M603 exact six topic rows and recommendation order'

printf '7\nQ051\n2\n0\n' | java -cp "$CLASSPATH" Main --demo > "$TMP/retry.log"
grep -Fq '정답입니다. 오답노트에서 해결되었습니다.' "$TMP/retry.log"
grep -Fq '[복습 추천 갱신]' "$TMP/retry.log"
grep -Fq '1. Q054 | EXCEPTION_IO | 누적 오답 3회' "$TMP/retry.log"
grep -Fq '3. Q059 | EXCEPTION_IO | 누적 오답 3회' "$TMP/retry.log"
test "$(awk -F '\t' '$2=="Q051" && $6=="false"{n++} END{print n+0}' runtime/demo/attempts.tsv)" -eq 3
test "$(wc -l < runtime/demo/attempts.tsv | tr -d '[:space:]')" -eq 202
echo 'PASS M604 retry persists and immediately updates recommendation'

printf '6\n7\n:back\n0\n' | java -cp "$CLASSPATH" Main --demo > "$TMP/restart.log"
grep -Fq 'Loaded: 60 questions, 201 attempts' "$TMP/restart.log"
grep -Fq '전체 풀이 201건 / 정답 137건 / 정답률 68.2%' "$TMP/restart.log"
if grep -Fq 'Q051 | EXCEPTION_IO | 누적 오답' "$TMP/restart.log"; then
    echo 'FAIL M605 resolved question returned' >&2; exit 1
fi
echo 'PASS M605 restart restores 201 attempts and revised analytics'

cmp runtime/live/questions.tsv "$TMP/live-questions"
cmp runtime/live/attempts.tsv "$TMP/live-attempts"
cmp data/questions.tsv "$PROJECT/data/questions.tsv"
cmp examples/demo-attempts.tsv "$PROJECT/examples/demo-attempts.tsv"
echo 'PASS M606 LIVE and public seed bytes unchanged'
echo 'Stage 06 Main smoke: 6 passed, 0 failed'
