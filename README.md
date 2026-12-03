# StudyLens

Java 학습 데이터 분석 기반 개인 맞춤형 퀴즈 및 오답 관리 시스템.

**현재 상태: Stage 03 — 문제 관리·퀴즈·오답 서비스 및 콘솔 UI 구현.** Stage 02 도메인 계약을 유지하면서 F01~F05의 서비스 로직과 입력 흐름을 구현했다. 파일 저장·재시작 복원(F08)은 아직 구현되지 않았으므로 `Main`의 대화형 실행은 Stage 04까지 비활성화한다. 분석·추천(F06~F07)도 아직 구현 전이다.

## 문제와 목표
기존 퀴즈 프로그램은 정오답과 점수만 알려 주어 취약 개념과 반복 오답을 확인하기 어렵다. StudyLens는 Java 학습 문제와 풀이 이력을 관리하고, 규칙 기반 분석과 복습 추천을 제공하는 단일 사용자 콘솔 앱을 목표로 한다. 외부 학습자 모집, 데이터베이스, 외부 API, 머신러닝, GUI는 범위에서 제외한다.

## 핵심 기능 상태

| ID | 기능 | 상태 |
|---|---|---|
| F01 | 문제 등록 | 서비스·콘솔 구현, 파일 통합 전 |
| F02 | 조회 및 검색 | 서비스·콘솔 구현, 파일 통합 전 |
| F03 | 수정 및 논리 삭제 | 서비스·콘솔 구현, 파일 통합 전 |
| F04 | 퀴즈 출제 및 채점 | 서비스·콘솔 구현, 파일 통합 전 |
| F05 | 오답노트 및 재도전 | 서비스·콘솔 구현, 파일 통합 전 |
| F06 | 전체·개념별 학습 분석 | 미구현 |
| F07 | 미해결 오답 복습 추천 | 미구현 |
| F08 | 파일 저장 및 복원 (별도 필수 요건) | Stage 04 예정 |

## 실행 환경
- 기준: Java SE 17 / 개발 JDK 21 LTS. 강의 지정 버전이 있으면 우선 확인.
- JDK 표준 라이브러리만 사용. 외부 의존성, 빌드 도구 없음.
- 소스 및 TSV: UTF-8. 기본 패키지 사용. 모든 명령은 저장소 루트에서 실행.
- 초기 골격은 개발 Mac(OpenJDK 21.0.13.0.3) 및 작업용 Linux/JDK 21에서 `--release 17` 컴파일/기동 확인. Stage 02는 작업용 Linux/JDK 21에서 검증했으며 Mac 재검증 및 실제 JDK 17 런타임 검증은 별도 필요.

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

현재 `Main` 실행은 선택된 모드와 Stage 04 통합 전 안내만 출력하고 종료한다. `runtime/` 파일은 생성하지 않는다. Stage 03 기능은 `Stage03Test`의 임시 저장소 대역으로 검증하며, 실제 대화형 실행은 안전 저장과 로드를 연결한 뒤 활성화한다.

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
초기 검증, Stage 02 도메인 테스트 D01~D18, Stage 03 서비스·콘솔 테스트 S301~S318은 `docs/test-results.md`에 기록한다. Stage 03 테스트는 시스템 임시 디렉터리의 저장소 대역만 사용하고 `runtime/live/` 및 `runtime/demo/`에 접근하지 않는다. 계획된 TC01~TC30은 파일·분석 통합 전이므로 아직 NOT RUN이다.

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

## 제출
공개 GitHub 저장소 및 발표자료 PDF 링크를 학생 결과보고서에 기록한다. 설문과 과제 제출은 별도 수행한다. 발표 PDF와 최종 보고서는 아직 제작 전이다.
