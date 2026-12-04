# 테스트
도메인·서비스·실제 파일·분석·정식 데이터 테스트를 외부 라이브러리 없이 실행한다. 테스트 ID와 기대값은 `docs/test-plan.md`를 참조하며, 미구현 기능을 PASS로 기록하지 않는다.

## Stage 02 도메인 테스트

저장소 루트에서 실행:

```sh
mkdir -p out
javac --release 17 -encoding UTF-8 -Xlint:all -Werror -d out src/*.java tests/DomainTest.java
java -cp out DomainTest
```

D01~D18은 도메인 단위 테스트이며 TC01~TC30 통합 기능 테스트와 별도다. 실제 런타임 데이터에 접근하지 않는다. 실패 시 종료 코드 1.

## Stage 03 서비스·콘솔 테스트

```sh
mkdir -p out
javac --release 17 -encoding UTF-8 -Xlint:all -Werror -d out \
  src/*.java tests/DomainTest.java tests/Stage03Test.java
java -cp out DomainTest
java -cp out Stage03Test
```

S301~S318은 문제 등록·검색·수정·논리 삭제, 무작위 출제, 다형성 채점, 최신 오답 판정, 저장 실패 시 롤백, 숫자 입력·`:back`·EOF를 검증한다. `Files.createTempDirectory`로 만든 빈 임시 경로와 메모리 저장소 대역만 사용하며 `runtime/live/` 및 `runtime/demo/`는 읽거나 쓰지 않는다. 종료 시 임시 디렉터리를 정리한다.

## Stage 04 실제 파일 및 Main 검증

```sh
mkdir -p out
javac --release 17 -encoding UTF-8 -Xlint:all -Werror -d out src/*.java tools/*.java tests/*.java
java -cp out DomainTest
java -cp out Stage03Test
java -cp out Stage04Test
bash tests/stage04-smoke.sh
```

S401~S422 및 M401~M407은 실제 TSV 파일과 서비스/프로세스를 격리된 임시 디렉터리에서 검증한다. 실제 저장소를 손상시키지 않고 오류와 원본 보존을 확인한다. `--repository-only`는 S401~S420의 부분 검증용으로, 전체 회귀 검증에는 인자 없이 실행한다. 예상 결과: 22/22 및 7/7. 전체 TC01~TC30 인수 결과와 구분한다.

## Stage 05 분석 및 추천 테스트

```sh
javac --release 17 -encoding UTF-8 -Xlint:all -Werror -d out src/*.java tools/*.java tests/*.java
java -cp out Stage05Test
bash tests/stage05-smoke.sh
```
S501~S516은 인메모리 순수 알고리즘 검증(16개), M501~M505는 임시 파일을 사용하는 실제 Main 메뉴 검증(5개)이다. S316은 메뉴 0~7의 잘못된 숫자 입력 및 EOF를 계속 확인한다. 기대 누적: 86개(기존 65+신규 21), 최종 인수 TC01~TC30은 별도.

## Stage 06 정식 데이터 및 코드 출력 테스트

```sh
javac --release 17 -encoding UTF-8 -Xlint:all -Werror -d out src/*.java tools/*.java tests/*.java
java -cp out Stage06CodeTest
java -cp out Stage06Test
bash tests/stage06-smoke.sh
```
코드형 38개는 실제 Java 출력과 저장된 정답을 비교한다. S601~S615는 시드의 수량·분포·채점·재현성·추천 결과를 검증한다. M601~M606은 정식 시드의 임시 복사본을 사용하는 프로세스 실행 테스트다. 예상 신규 59개, 기존 86개와 합계 145개. 최종 TC01~TC30은 별도이며 실제 런타임 파일은 접근하지 않는다.
