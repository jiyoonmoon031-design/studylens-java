# StudyLens

Java 학습 데이터 분석 기반 개인 맞춤형 퀴즈 및 오답 관리 시스템.

**현재 상태: Stage 05 — 학습 분석 및 복습 추천 구현.** 기존 파일 저장과 F01~F05 기능에 분석·추천 메뉴를 추가했다. 정식 초기 문제·합성 이력은 Stage 06에서 제작한다.

## 문제와 목표
기존 퀴즈 프로그램은 정오답과 점수만 알려 주어 취약 개념과 반복 오답을 확인하기 어렵다. StudyLens는 Java 학습 문제와 풀이 이력을 관리하고, 규칙 기반 분석과 복습 추천을 제공하는 단일 사용자 콘솔 앱을 목표로 한다. 외부 학습자 모집, 데이터베이스, 외부 API, 머신러닝, GUI는 범위에서 제외한다.

## 핵심 기능 상태

| ID | 기능 | 상태 |
|---|---|---|
| F01 | 문제 등록 | Stage 04 파일 연동 검증, 회귀 대상 |
| F02 | 조회 및 검색 | Stage 04 파일 연동 검증, 회귀 대상 |
| F03 | 수정 및 논리 삭제 | Stage 04 파일 연동 검증, 회귀 대상 |
| F04 | 퀴즈 출제 및 채점 | Stage 04 파일 연동 검증, 회귀 대상 |
| F05 | 오답노트 및 재도전 | Stage 04 파일 연동 검증, 회귀 대상 |
| F06 | 전체·개념별 학습 분석 | 구현, Stage 05 통합 검증 대상 |
| F07 | 미해결 오답 복습 추천 | 구현, Stage 05 통합 검증 대상 |
| F08 | 파일 저장 및 복원 (별도 필수 요건) | Stage 04 통합 검증, 회귀 대상 |

## 실행 환경
- 기준: Java SE 17 / 개발 JDK 21 LTS. 강의 지정 버전이 있으면 우선 확인.
- JDK 표준 라이브러리만 사용. 외부 의존성, 빌드 도구 없음.
- 소스 및 TSV: UTF-8. 기본 패키지 사용. 모든 명령은 저장소 루트에서 실행.
- 초기 골격은 개발 Mac(OpenJDK 21.0.13.0.3) 및 작업용 Linux/JDK 21에서 `--release 17` 컴파일/기동 확인. Stage 02·03은 개발 Mac JDK 21에서도 테스트를 통과했다. 실제 JDK 17 런타임 검증은 별도 필요.

### macOS / Linux
```sh
java -version
javac -version
mkdir -p out
javac --release 17 -encoding UTF-8 -d out src/*.java
java -cp out Main
java -cp out Main --demo
```

### Windows PowerShell
```powershell
java -version
javac -version
New-Item -ItemType Directory -Force out | Out-Null
$javaFiles = Get-ChildItem src -Filter *.java | ForEach-Object { $_.FullName }
javac --release 17 -encoding UTF-8 -d out $javaFiles
java -cp out Main
java -cp out Main --demo
```

`Main`은 유효한 런타임 파일 또는 초기 시드를 검증한 뒤 콘솔을 실행한다. Stage 06 이전에는 정식 `data/questions.tsv` 및 `examples/demo-attempts.tsv`가 없으므로 새 런타임에서 직접 실행하면 시드 누락 오류로 종료하는 것이 정상이다. 임시 시드를 이용하는 Stage 04 smoke 테스트로 기능을 검증한다. 한 번에 한 프로세스만 실행한다.

## 구조
```text
src/                 9개 핵심 Java 클래스
 data/                초기 문제 TSV 헤더 템플릿
 examples/            합성 풀이 TSV 헤더 템플릿
 tools/               데이터 생성 도구 구현 예정
 tests/               DomainTest.java 및 후속 검증 코드/fixture
 docs/                요구사항, 설계, 데이터 사전, 검증 계획 및 기록
 screenshots/         실행 증빙 저장 예정
```
- [요구사항 및 범위](docs/requirements.md)
- [클래스 구조 및 UML](docs/architecture.md)
- [데이터 사전](docs/data-dictionary.md)
- [테스트 계획](docs/test-plan.md)
- [테스트 결과](docs/test-results.md)
- [개발 로그](docs/development-log.md)
- [개발 환경 및 GitHub 게시 절차](docs/setup.md)

## 데이터 및 출처
Java 수업 범위를 참고하여 새로 제작하는 문제 60개(객관식 42, 단답형 18), 고정 seed 42의 합성 풀이 200건, 사용자 본인의 실제 풀이 기록을 구분한다. 문제 및 합성 이력의 완성본은 아직 없다. `*.template.tsv`는 헤더만 포함하는 설계용 템플릿이다. `runtime/live/`와 `runtime/demo/`의 데이터는 Git에 포함하지 않는다. 강의자료 원문, 시험 원문, 학번, 실제 개인 풀이 데이터는 게시하지 않는다.

## 검증 상태
초기 검증, Stage 02 도메인 테스트 D01~D18, Stage 03 서비스·콘솔 테스트 S301~S318은 `docs/test-results.md`에 기록한다. Stage 03 테스트는 시스템 임시 디렉터리의 저장소 대역만 사용하고 `runtime/live/` 및 `runtime/demo/`에 접근하지 않는다. Stage 04 실제 저장소 테스트와 Main smoke 테스트는 아래 명령으로 검증한다. 전체 TC01~TC30 인수 테스트는 정식 데이터와 분석 기능 통합 후 진행한다.

### 도메인 단위 테스트 (macOS/Linux)
```sh
mkdir -p out
javac --release 17 -encoding UTF-8 -Xlint:all -Werror -d out src/*.java tests/DomainTest.java
java -cp out DomainTest
```
기대: `Domain tests: 18 passed, 0 failed`. 실패 시 종료 코드 1.

### Stage 03 서비스·콘솔 테스트 (macOS/Linux)
```sh
mkdir -p out
javac --release 17 -encoding UTF-8 -Xlint:all -Werror -d out \
  src/*.java tests/DomainTest.java tests/Stage03Test.java
java -cp out DomainTest
java -cp out Stage03Test
```
기대: 도메인 `18 passed, 0 failed`, Stage 03 `18 passed, 0 failed`. 임시 fixture를 정리한 뒤 종료하며 라이브·데모 데이터는 변경하지 않는다.

### Stage 04 실제 파일 저장소 및 Main 검증 (macOS/Linux)
```sh
mkdir -p out
javac --release 17 -encoding UTF-8 -Xlint:all -Werror -d out src/*.java tests/*.java
java -cp out DomainTest
java -cp out Stage03Test
java -cp out Stage04Test
bash tests/stage04-smoke.sh
```
기대: Domain 18/18, Stage 03 18/18, Stage 04 22/22, Main smoke 7/7. 테스트는 실제 사용 데이터가 아닌 임시 디렉터리의 소규모 fixture를 사용한다. 자세한 기록과 제한은 [Stage 04 구현·검증 메모](docs/stage04.md) 참조.

### Stage 05 학습 분석 및 추천 테스트 (macOS/Linux)
```sh
mkdir -p out
javac --release 17 -encoding UTF-8 -Xlint:all -Werror -d out src/*.java tests/*.java
java -cp out DomainTest
java -cp out Stage03Test
java -cp out Stage04Test
bash tests/stage04-smoke.sh
java -cp out Stage05Test
bash tests/stage05-smoke.sh
```
신규 기대: S501~S516 16/16 및 M501~M505 5/5. 순수 분석과 임시 시드 Main 테스트를 사용한다. 메뉴 6은 전체/개념별 정답률과 취약 개념, 메뉴 7은 최대 3개 추천 및 재도전이다. 세부 알고리즘은 [Stage 05 메모](docs/stage05.md) 참조.

## 제출
공개 GitHub 저장소 및 발표자료 PDF 링크를 학생 결과보고서에 기록한다. 설문과 과제 제출은 별도 수행한다. 발표 PDF와 최종 보고서는 아직 제작 전이다.
