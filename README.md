# StudyLens

Java 학습 데이터 분석 기반 개인 맞춤형 퀴즈 및 오답 관리 시스템.

**Console 및 Swing GUI, 자체 제작 Java 문제 60개와 합성 학습 이력 200건을 제공한다.** 구현 기준 `08c0aec`에서 macOS 자동화 테스트 164/164 PASS를 확인했으며, Linux 추가 검증 6/6 PASS는 별도 증빙으로 관리한다.

[발표자료 PDF](docs/presentation.pdf) · [최종 검증 증빙](docs/stage07-verification.md) · [전체 시연 화면](screenshots/)

![StudyLens 학습 대시보드](screenshots/01-dashboard.png)

*실제 macOS Swing GUI의 DEMO 화면. 초기 합성 이력에 시연 풀이가 추가된 상태이다.*

## Quick Start

Git과 JDK 17 이상이 설치된 환경에서 실행한다. 검증에 사용한 개발 JDK는 OpenJDK 21이다. GUI 실행에는 그래픽 데스크톱 환경이 필요하다.

### macOS / Linux

```sh
git clone https://github.com/jiyoonmoon031-design/studylens-java.git
cd studylens-java
mkdir -p out
javac --release 17 -encoding UTF-8 -d out src/*.java
java -cp out Main --demo --gui
```

### Windows PowerShell

```powershell
git clone https://github.com/jiyoonmoon031-design/studylens-java.git
Set-Location studylens-java
New-Item -ItemType Directory -Force out | Out-Null
$javaFiles = Get-ChildItem src -Filter *.java | ForEach-Object { $_.FullName }
javac --release 17 -encoding UTF-8 -d out $javaFiles
java -cp out Main --demo --gui
```

### 실행 모드

컴파일 후 저장소 루트에서 다음 명령 중 하나를 선택한다.

| 명령어 | 실행 방식 | 최초 실행 데이터 |
|---|---|---|
| `java -cp out Main --demo --gui` | DEMO GUI | 60문제, 합성 풀이 200건 |
| `java -cp out Main --gui` | LIVE GUI | 60문제, 빈 풀이 이력 |
| `java -cp out Main --demo` | DEMO Console | 60문제, 합성 풀이 200건 |
| `java -cp out Main` | LIVE Console | 60문제, 빈 풀이 이력 |

`--gui --demo` 순서도 허용한다. 그래픽 디스플레이가 없는 서버에서는 콘솔을 사용한다. 콘솔 메뉴 6은 학습 분석, 메뉴 7은 복습 추천이다.

`Main`은 유효한 런타임 파일 또는 초기 시드를 검증한 뒤 실행한다. 재실행 시 저장된 데이터를 복원하며 기존 런타임을 자동 초기화하지 않는다. CLI와 GUI는 동일한 LIVE/DEMO 런타임을 사용하므로 한 번에 한 프로세스만 실행한다.

## 문제와 목표

기존 퀴즈 프로그램은 정오답과 점수만 알려 주어 취약 개념과 반복 오답을 확인하기 어렵다. StudyLens는 Java 학습 문제와 풀이 이력을 관리하고, 규칙 기반 분석과 복습 추천을 제공하는 단일 사용자 Java 앱이다. 콘솔 또는 Swing GUI를 선택하여 실행한다. 외부 학습자 모집, 데이터베이스, 외부 API, 머신러닝은 범위에서 제외한다.

## 핵심 기능

| ID | 기능 | 구현 내용 |
|---|---|---|
| F01 | 문제 등록 | 객관식·단답형 등록 및 고유 ID 발급 |
| F02 | 조회 및 검색 | ID·키워드·개념·난이도 필터 |
| F03 | 수정 및 논리 삭제 | 풀이 이력이 있는 문제의 핵심 필드 보호, 이력 보존 |
| F04 | 퀴즈 출제 및 채점 | 토픽별 무작위 출제, 자동 채점 및 해설 |
| F05 | 오답노트 및 재도전 | 최신 풀이가 오답인 활성 문제 관리 및 재도전 |
| F06 | 전체·개념별 학습 분석 | 정답률 계산 및 취약 개념 식별 |
| F07 | 맞춤형 복습 추천 | 미해결 오답 Top 3 추천 및 재도전 후 순위 갱신 |
| F08 | 파일 저장 및 복원 | UTF-8 TSV, 안전 저장, 재실행 복원 및 LIVE/DEMO 분리 |

모든 기능을 구현했으며, 기능별 검증 근거는 [최종 검증 증빙](docs/stage07-verification.md)에 정리했다. GUI는 대시보드, 문제 관리(등록·수정 폼 포함), 퀴즈, 오답노트, 학습 분석, 복습 추천 화면을 제공한다.

## 실행 환경

- 호환 기준: Java SE 17. 개발 및 전체 macOS 검증 환경: OpenJDK 21.0.13.0.3.
- `--release 17` 컴파일 및 Java 17 대상 바이트코드(major version 61) 확인. 실제 JDK 17 런타임 실행은 미확인이다.
- JDK 표준 라이브러리만 사용한다. 외부 의존성이나 빌드 도구가 필요하지 않다.
- 소스 및 TSV 인코딩은 UTF-8이며, Java 소스는 기본 패키지를 사용한다. 모든 컴파일·실행·테스트 명령은 저장소 루트를 기준으로 한다.
- 설치된 Java 환경은 `java -version`과 `javac -version`으로 확인할 수 있다.

## 구조

```text
src/          애플리케이션 Java 클래스 10개 (ConsoleUI 및 SwingUI 포함)
data/         초기 문제 60개 및 TSV 헤더 템플릿
examples/     합성 풀이 200건 및 TSV 헤더 템플릿
tools/        DemoDataGenerator.java (합성 데이터 생성)
tests/        도메인·서비스·저장소·분석·GUI·데이터 검증 코드와 fixture
docs/         요구사항, 설계, 데이터 사전, 검증 기록 및 발표자료
screenshots/  실제 macOS GUI 시연 화면
```

- [요구사항 및 범위](docs/requirements.md)
- [클래스 구조 및 UML](docs/architecture.md)
- [데이터 사전](docs/data-dictionary.md)
- [테스트 계획](docs/test-plan.md)
- [테스트 결과](docs/test-results.md)
- [개발 로그](docs/development-log.md)
- [개발 환경 및 GitHub 게시 절차](docs/setup.md)

## 데이터 및 출처

새로 제작한 Java 문제 60개(객관식 42, 단답형 18), 고정 seed 42의 합성 풀이 200건(136 정답, 64 오답), 사용자 본인의 실제 풀이 기록을 구분한다. 문항은 Java SE 17 기준으로 일부 강의 자료와 공식 명세를 참고하여 작성했다. 전체 강의 범위와의 일치는 확인되지 않았다. 합성 이력은 기능 검증·시연 자료이며 실제 학습 효과를 증명하지 않는다.

`*.template.tsv`는 헤더만 포함하는 설계용 템플릿이다. `runtime/live/`와 `runtime/demo/`의 데이터는 Git에 포함하지 않는다. 강의자료 원문, 시험 원문, 학번, 실제 개인 풀이 데이터는 게시하지 않는다.

[문항별 출처 및 검증](docs/question-sources.md) · [데이터 제작 기록](docs/stage06.md) · [합성 데이터 재생성 방법](tools/README.md)

## 테스트 및 검증

| 검증 영역 | macOS 실행 결과 |
|---|---:|
| 도메인 클래스 | 18/18 PASS |
| 서비스 및 콘솔 | 18/18 PASS |
| 파일 입출력 및 Main 통합 | 29/29 PASS |
| 학습 분석 및 추천 | 21/21 PASS |
| 코드형 문항·데이터 품질·Main 통합 | 59/59 PASS |
| Swing GUI 및 Main GUI 통합 | 19/19 PASS |
| **합계** | **164/164 PASS** |

구현 기준 `08c0aec`의 macOS OpenJDK 21 전체 검증에서 컴파일 경고 및 테스트 실패는 0건이었다. 추가 인수 검증 A701~A706은 별도의 Linux OpenJDK 21 환경에서 6/6 PASS를 확인했다. 두 환경의 실행 증빙은 총 170건이며, macOS 단일 실행에서 170건을 통과했다는 의미는 아니다. TC01~TC30은 기존 및 추가 시험의 증빙에 매핑했으며, 독립 테스트 30건을 추가 실행한 것은 아니다.

### 전체 테스트 실행 (macOS / Linux)

그래픽 데스크톱 또는 Linux 가상 디스플레이(Xvfb)가 필요하다. 저장소 루트에서 아래 명령을 실행한다. 실패 시 이후 명령의 실행을 중단한다.

```sh
(
set -e
mkdir -p out
javac --release 17 -encoding UTF-8 -Xlint:all -Werror \
  -d out src/*.java tools/*.java tests/*.java
java -cp out DomainTest
java -cp out Stage03Test
java -cp out Stage04Test
bash tests/stage04-smoke.sh
java -cp out Stage05Test
bash tests/stage05-smoke.sh
java -cp out Stage06CodeTest
java -cp out Stage06Test
bash tests/stage06-smoke.sh
java -cp out Stage065GuiTest
bash tests/stage065-smoke.sh
java -cp out Stage07SupplementTest
)
```

기대 결과: 기존 164개 테스트와 추가 6개 테스트가 각각 실패 없이 종료한다. Linux에서 실제 디스플레이가 없다면 GUI 테스트 두 명령을 각각 `xvfb-run -a java -cp out Stage065GuiTest`, `xvfb-run -a bash tests/stage065-smoke.sh`로 실행할 수 있다(Xvfb 설치 필요).

모든 테스트는 격리된 임시 fixture 또는 공개 시드를 사용하며, 실제 학습 이력과 시드 원본을 변경하지 않는다. macOS 전체 검증에서는 AWT 접근성 관련 진단 메시지가 두 차례 발생했으나 모든 테스트가 정상 종료했다. 원인은 미확정이다.

[최종 검증 및 TC 추적성 매트릭스](docs/stage07-verification.md) · [파일 입출력 검증](docs/stage04.md) · [학습 분석 검증](docs/stage05.md) · [GUI 구현 및 검증](docs/stage065.md)

## 제출 자료

- [프로젝트 개요 발표자료 PDF](docs/presentation.pdf)
- [실제 시연 화면 10장](screenshots/)

공개 GitHub 저장소 및 발표자료 PDF 링크를 학생 결과보고서에 기록한다. 설문과 과제 제출은 별도 수행하며, 학생 결과보고서는 공개 저장소에 포함하지 않는다.
