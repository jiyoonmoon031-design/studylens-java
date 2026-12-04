# 테스트 결과 기록

## 2026-12-03 — Stage 01 초기 검증

Linux 검증 환경.

```text
openjdk version "21.0.12.1" 2026-08-18
OpenJDK Runtime Environment (build 21.0.12.1+1-1-deb13u1-Debian)
OpenJDK 64-Bit Server VM (build 21.0.12.1+1-1-deb13u1-Debian, mixed mode, sharing)
```

| ID | 실제 검증 | 결과 |
|---|---|---|
| S01 | 9개 Java 소스, --release 17 -encoding UTF-8 -Xlint:all -Werror | PASS, 컴파일 오류/경고 없음 |
| S02 | Main.class major version 61 | PASS, Java 17 대상 바이트코드 |
| S03 | 일반 모드 기동 | PASS, LIVE / runtime/live 출력, 종료 코드 0 |
| S04 | --demo 기동 | PASS, DEMO / runtime/demo 출력, 종료 코드 0 |
| S05 | --invalid 인자 | PASS, 사용법 출력 및 종료 코드 2 |
| S06 | 초기 골격 실행 후 런타임 디렉터리 미생성 | PASS |
| S07 | 헤더 전용 TSV 열 수 | PASS, 13열/8열 확인 |

실제 출력:

```text
Mode: LIVE
Runtime directory: runtime/live
StudyLens - Stage 01 initial scaffold
Application features are not implemented yet.
Mode: DEMO
Runtime directory: runtime/demo
StudyLens - Stage 01 initial scaffold
Application features are not implemented yet.
Usage: java -cp out Main [--demo]
```

TC01~TC30은 기능 구현 전이므로 모두 NOT RUN. Java 17 실제 런타임 실행, Windows/macOS 환경, 데이터 저장·복원, 문제 60개 및 합성 200건은 아직 검증 전이다. 위 S01~S07은 초기 기동/구조 검증으로만 분류하며 기능 테스트에 합산하지 않는다.

## 2026-12-03 — Stage 01 개발 Mac 검증

macOS 실행 로그: OpenJDK/javac 21.0.13.0.3, `javac --release 17 -encoding UTF-8 -d out src/*.java`, Main LIVE 실행 정상. `main...origin/main`, 218b29e, PUBLIC 확인. GitHub 저장소 및 커밋 26개 파일을 별도 조회하여 확인했다. 비로그인 접근과 JDK 17 런타임은 미확인.

## 2026-12-03 — Stage 02 도메인 테스트 (Linux 검증 환경)

환경: Linux / OpenJDK 21.0.12.1.

```sh
mkdir -p out
javac --release 17 -encoding UTF-8 -Xlint:all -Werror -d out src/*.java tests/DomainTest.java
java -cp out DomainTest
```

실제 출력:

```text
PASS D01 valid MCQ fields
PASS D02 invalid question IDs
PASS D03 topic vocabulary
PASS D04 difficulty boundaries
PASS D05 text validation and LF normalization
PASS D06 invalid option list
PASS D07 invalid correct index
PASS D08 MCQ correct and valid incorrect
PASS D09 MCQ malformed answers
PASS D10 immutable options
PASS D11 short answer whitespace and case
PASS D12 short answer invalid input
PASS D13 polymorphic grading
PASS D14 MCQ copy-on-write
PASS D15 SHORT copy-on-write
PASS D16 Attempt snapshot and zero duration
PASS D17 Attempt ID and metadata validation
PASS D18 Attempt answer/time validation
Domain tests: 18 passed, 0 failed
```

Main LIVE 및 DEMO 초기 기동 정상, Question.class major version 61 확인. 도메인 단위 테스트 18개 모두 PASS; TC01~TC30 전체 기능 테스트는 NOT RUN. Stage 02 Mac 적용·재실행 및 GitHub push는 아직 수행하지 않았다.

## 2026-12-03 — Stage 03 서비스·콘솔 테스트 (로컬 검증 환경)

기준 원격 커밋: `b4849e8d24a4aa21e0cedc0c44e6f0896f489fa1`. 환경: Oracle JDK 24.0.2, Java 17 대상 컴파일. GitHub 연결 권한은 읽기만 가능(`pull=true`, `push=false`)하여 원격 저장소는 수정하지 않았다.

```sh
javac --release 17 -encoding UTF-8 -Xlint:all -Werror -d out \
  src/*.java tests/DomainTest.java tests/Stage03Test.java
java -cp out DomainTest
java -cp out Stage03Test
java -cp out Main
java -cp out Main --demo
```

| 검증 | 결과 |
|---|---|
| Java 17 대상 전체 소스 및 두 테스트 컴파일, lint 경고 0 | PASS |
| Stage 02 도메인 회귀 D01~D18 | 18/18 PASS |
| Stage 03 서비스·콘솔 S301~S318 | 18/18 PASS |
| LIVE/DEMO 기동, Stage 04 전 대화형 메뉴 비활성 안내 | PASS |
| 테스트 중 `runtime/live/`, `runtime/demo/` 미생성·미접근 | PASS |

Stage 03 실제 출력:

```text
PASS S301 atomic load
PASS S302 immutable snapshots
PASS S303 monotonic question IDs
PASS S304 add and duplicate rejection
PASS S305 question save rollback
PASS S306 filtered ID-ordered search
PASS S307 edit unattempted core fields
PASS S308 attempted question edit protection
PASS S309 logical removal and rollback
PASS S310 random selection constraints
PASS S311 polymorphic submission and attempt IDs
PASS S312 invalid submissions create no attempt
PASS S313 attempt save rollback
PASS S314 unresolved latest-attempt rules
PASS S315 resolve and re-open wrong answer
PASS S316 console numeric validation and EOF
PASS S317 console add and management search
PASS S318 console back cancels without mutation
Stage 03 tests: 18 passed, 0 failed
Temporary fixture directories: 18 (runtime/live and runtime/demo untouched)
```

S301~S318은 시스템 임시 디렉터리의 빈 경로와 메모리 저장소 대역을 사용했다. 테스트 종료 시 생성한 빈 임시 디렉터리를 정리했다. FileRepository의 실제 UTF-8 TSV 저장·로드·원자적 이동은 Stage 04 범위이므로 F01~F05의 영속성 인수 조건과 TC01~TC30은 아직 PASS로 기록하지 않는다. 실제 개발 Mac JDK 21과 실제 JDK 17 런타임 재검증도 남아 있다.

## 2026-12-04 — Stage 04 실제 파일 저장소 테스트 (부분 검증)

기준 원격: `8ee1bb06f65d975c90494645799b413e1ddbdd34`. macOS 로그에서 Stage 02·03 36/36 PASS 및 push 완료 확인. Linux 검증 환경 OpenJDK 21.0.12.1, Java 17 대상 컴파일. 작업 컨테이너에서 전체 원격 Stage 03 소스 복제는 네트워크 제약으로 불가능해 기존 Stage 02 소스와 변경 대상 파일을 기반으로 시험했다. 실제 전체 Stage 03 회귀 및 Main 실행 통합 검증은 Mac에서 수행한다.

| 검증 | 결과 |
|---|---|
| Java 17 대상 컴파일 및 `-Xlint:all -Werror` (로컬 확보 소스) | PASS |
| FileRepository.class major version 61 | PASS |
| D01~D18 도메인 회귀 | 18/18 PASS |
| S401~S420 실제 TSV 파일 저장소 | 20/20 PASS |
| S421~S422 실제 QuizService와 파일 통합 | NOT RUN |
| M401~M407 실제 Main 프로세스 smoke | NOT RUN |
| 실제 JDK 17 런타임 / TC01~TC30 전체 인수 | NOT RUN |

검증 명령: `java -cp out Stage04Test --repository-only`. 새 테스트는 사용자 런타임과 분리된 시스템 임시 디렉터리를 사용한다. S418은 인코딩 불가능한 문자열로 실제 UTF-8 쓰기 실패를 유도하여 기존 바이트 보존과 임시 파일 정리를 확인했다. 원자적 이동 미지원 파일시스템과 OS 전원 장애 복구는 검증하지 않았다. 두 파일의 최초 초기화는 단일 트랜잭션이 아니며, 한 파일만 존재하면 다음 기동을 거부한다. 자세한 재검증은 `docs/stage04.md` 참조.

## 2026-12-04 — Stage 04 Mac integration verification

- Baseline: 8ee1bb0
- Environment: macOS, OpenJDK 21.0.13.0.3
- Java 17 target compilation: PASS
- Compiler warnings: 0 (-Xlint:all -Werror)
- Bytecode major version: 61
- DomainTest: 18/18 PASS
- Stage03Test: 18/18 PASS
- Stage04Test: 22/22 PASS
- Stage04 Main smoke: 7/7 PASS
- Total: 65/65 PASS
- Test data: isolated temporary fixtures
- Actual persistence and restart: PASS
- Write failure and memory rollback: PASS
- LIVE/DEMO isolation: PASS

당시 TC01~TC30 인수 검증은 대기 상태였다. 최종 매핑은 Stage 07 기록 참조.

## 2026-12-04 — Stage 05 analysis unit verification

- Baseline: `ac84d15f5665887edd70bae3f9f42219b8ad8277` (remote main verified).
- Linux OpenJDK 21.0.12.1, `--release 17 -encoding UTF-8 -Xlint:all -Werror`: exact baseline domain models + AnalyticsService + Stage05Test compiled; S501~S516 16/16 PASS.
- S507 is a temporary 200-record count fixture, not the final Stage 06 dataset.
- Full local-repository clone unavailable from the work environment. Console/Main smoke M501~M505 and complete regression remain to be executed on the developer Mac. No remote writes and no real runtime data access. Do not mark TC01~TC30 accepted yet.

## 2026-12-04 — Stage 05 Mac integration verification

- Baseline: ac84d15
- Environment: macOS, OpenJDK 21.0.13.0.3
- Patch SHA-256 verification: PASS
- Java 17 target compilation: PASS
- Compiler warnings: 0 (-Xlint:all -Werror)
- Bytecode major version: 61
- DomainTest: 18/18 PASS
- Stage03Test: 18/18 PASS
- Stage04Test: 22/22 PASS
- Stage04 Main smoke: 7/7 PASS
- Stage05Test: 16/16 PASS
- Stage05 Main smoke: 5/5 PASS
- Total: 86/86 PASS
- Overall and topic-level analytics: PASS
- Exact accuracy comparison and ties: PASS
- Personalized review ranking: PASS
- Retry persistence and recommendation refresh: PASS
- Historical attempt preservation: PASS
- LIVE/DEMO isolation: PASS

당시 정식 시드 및 TC01~TC30 인수 검증은 대기 상태였다. 최종 매핑은 Stage 07 기록 참조.

## 2026-12-04 — Stage 06 Mac integration verification

- Baseline: 4e612de
- Environment: macOS, OpenJDK 21.0.13.0.3
- Patch SHA-256 verification: PASS
- Java 17 target compilation: PASS
- Compiler warnings: 0 (-Xlint:all -Werror)
- Bytecode major version: 61
- Previous regression tests: 86/86 PASS
- Stage06CodeTest: 38/38 PASS
- Stage06Test: 15/15 PASS
- Stage06 Main smoke: 6/6 PASS
- Total: 145/145 PASS
- Question dataset: 60 (42 MCQ, 18 SHORT)
- Synthetic attempts: 200 (136 correct, 64 incorrect)
- Overall synthetic accuracy: 68.0%
- Weakest topic: EXCEPTION_IO
- Deterministic generation and byte equality: PASS
- LIVE/DEMO isolation: PASS
- Actual LIVE startup: 60 questions, 0 attempts

Dataset SHA-256:

questions.tsv:
076807985952b327a0686c191d2cc7ce165a84490226d133b636af5da3460ae7

demo-attempts.tsv:
3da7b9cbe519814a24b68dfa33108588529e5d40f5eb0ddeec03eb008b7ff961

당시 TC01~TC30 인수 검증은 대기 상태였다. 최종 매핑은 Stage 07 기록 참조.

## 2026-12-04 — Stage 06.5 Mac integration verification

- Baseline: 49d60ad
- Java 17 target compilation: PASS
- Compiler warnings: 0 (-Xlint:all -Werror)
- Bytecode major version: 61
- Existing regression tests: 145/145 PASS
- Stage065GuiTest: 13/13 PASS
- Stage065 Main GUI smoke: 6/6 PASS
- Total automated tests: 164/164 PASS
- Existing console compatibility: PASS
- GUI registration, search and editing: PASS
- Quiz grading and duplicate submission prevention: PASS
- Analytics refresh and recommendation update: PASS
- Persistence and restart: PASS
- Storage failure protection: PASS
- LIVE/DEMO isolation: PASS
- Public seed integrity: PASS

### Known observation: MAC-AWT-001

Two native macOS AWT diagnostic messages were observed:

Apple AWT : Error AWTView:awtComponent
got null peer from CPlatformView

The automated tests continued and completed successfully.
No functional test failure was observed.
Exact root cause and reproducibility remain unconfirmed.
Track separately during Stage 07.

당시 TC01~TC30 인수 검증은 대기 상태였다. 최종 매핑은 Stage 07 기록 참조.


## 2026-12-04 — 최종 제출 검증 요약 (Stage 07)

- 구현 기준 소스: `08c0aec28e0270e40d477115c94b471a23f7da9d`.
- macOS OpenJDK 21.0.13.0.3, `--release 17 -Xlint:all -Werror`, 바이트코드 major 61, 164/164 PASS. 별도 clean clone 검토에서도 같은 결과가 보고되었다.
- Linux OpenJDK 21.0.12.1 추가 검증 A701~A706: 6/6 PASS. Mac에서 추가 6개가 재실행되었다는 기록은 아직 없다.
- TC01~TC30 조건별 매핑 및 제한: [Stage 07 검증 증빙](stage07-verification.md). 매핑 30개는 추가 30회 실행을 뜻하지 않는다.
- MAC-AWT-001: 접근성 진단 메시지 2회, 기능 테스트 실패 없음, 원인 미확정. 실제 JDK 17 런타임은 미확인.
- [발표 PDF](presentation.pdf) 및 [시연 화면](../screenshots/)은 공개용 증빙이다.
