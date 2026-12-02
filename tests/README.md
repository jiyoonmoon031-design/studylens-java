# 테스트
`StudyLensTest.java` 및 테스트별 fixture 구현 예정. 테스트 ID와 기대값은 docs/test-plan.md 참조. 미구현 기능을 PASS로 기록하지 않는다.

## Stage 02 도메인 테스트

저장소 루트에서 실행:

```sh
mkdir -p out
javac --release 17 -encoding UTF-8 -Xlint:all -Werror -d out src/*.java tests/DomainTest.java
java -cp out DomainTest
```

D01~D18은 도메인 단위 테스트이며 TC01~TC30 통합 기능 테스트와 별도다. 실제 런타임 데이터에 접근하지 않는다. 실패 시 종료 코드 1.
