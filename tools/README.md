# 도구 — DemoDataGenerator

저장소 루트에서 실행. 기존 시드를 덮어쓰지 않는 새 임시 파일로 합성 이력을 재생성한다.

```sh
mkdir -p out
javac --release 17 -encoding UTF-8 -Xlint:all -Werror -d out src/*.java tools/*.java
TMP=$(mktemp -d)
java -cp out DemoDataGenerator data/questions.tsv "$TMP/demo-attempts.tsv"
cmp examples/demo-attempts.tsv "$TMP/demo-attempts.tsv"
```

`cmp`가 성공하면 바이트 단위로 동일하다. 임시 디렉터리는 확인 후 삭제할 수 있다. 출력 파일이 이미 있으면 생성기는 오류로 종료하며 덮어쓰지 않는다. 실제 사용자의 `runtime/live` 또는 `runtime/demo`를 생성기 출력 경로로 지정하지 않는다. 고정 seed 42, 6개 토픽별 목표 건수, 2분 간격 UTC 시각, 5~60초 풀이 시간 규칙은 [Stage 06](../docs/stage06.md) 참조.
