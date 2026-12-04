# Stage 06.5 — Swing GUI 구현 및 검증

기준: `49d60ad34006e84e2654c39953c86e3ad8a3bdc9` (Stage 06). 학생 Mac 로그에서 기존 145/145 PASS, 60문제/200건 실행, Q016 오답과 Q051 정답 재도전, 202건/137정답/67.8%, 재실행 복원, Q061 등록·복합 검색을 확인했다. 첫 BASIC 입력 거부는 이후 정상 입력이 확인되었으므로 원인 미확정이다.

## 범위 및 실행

- 콘솔을 그대로 유지하고 `Main --gui`, `Main --demo --gui`를 지원한다. `--gui --demo`도 허용한다.
- 신규 `SwingUI`는 Java 표준 Swing만 사용한다. 기존 9개 핵심 클래스와 서비스 API, 문제/이력 스키마 및 시드 원본은 유지한다(Main 진입 옵션만 변경).
- 6개 내비게이션 화면: 대시보드, 문제 관리, 퀴즈, 오답노트, 학습 분석, 복습 추천. 별도 등록·수정 모달 폼을 포함하면 7개 화면이다.
- `JTable`, `JComboBox`, `JSpinner`, `JRadioButton`, `JProgressBar`, `JDialog` 등으로 기존 직접 입력 부담을 줄인다.
- 문제 관리: ID/키워드/토픽/난이도/비활성 필터, 상세 및 정답 표시, MCQ/SHORT 등록·수정, 이력 있는 문제의 핵심 필드 잠금, 논리 삭제 확인.
- 퀴즈: 개념·문항 수 선택, 유효 답안 판정, 저장 후 정답/오답·해설·진행 상태 출력, 제출 중복 방지. 취소 전 제출된 기록은 유지하고 미제출 답안은 저장하지 않는다.
- 통계 및 추천: 기존 AnalyticsService와 QuizService를 호출한다. N/A와 0% 구별, 취약 개념 및 누적 오답 근거, 정답 재도전 후 즉시 갱신. 비활성 문제의 과거 기록은 통계에 포함한다.
- 데이터 보호: 사용자 런타임을 자동 초기화하지 않는다. LIVE와 DEMO는 기존과 동일한 경로를 사용한다. CLI/GUI 동시 실행은 지원하지 않는다. 테스트는 별도 임시 디렉터리에서 실행한다.

## 실제 검증 — Linux OpenJDK 21.0.12.1, Xvfb

GUI 화면 구성 및 이벤트는 실제 JFrame/JDialog와 실제 TSV 저장소에서 검증했다. 별도 스텁 UI나 웹 시안이 아니다. `--release 17 -Xlint:all -Werror` 컴파일 성공.

| 시험 | 결과 |
|---|---|
| G651 DEMO 대시보드 60문제·200건·68.0%, 취약 개념 | PASS |
| G652 복합 검색 및 상세, 0건 처리 | PASS |
| G653 잘못된 등록·취소·유효 MCQ 등록 | PASS |
| G654 SHORT 등록 및 미풀이 문제 여러 줄 수정 | PASS |
| G655 풀이 이력 있는 문제 핵심 필드 잠금 및 메타데이터 수정 | PASS |
| G656 추천 Q051 정답·빈 입력·중복 제출 방지·추천 갱신 | PASS |
| G657 통계 201건/68.2% 및 파일 재로드 | PASS |
| G658 논리 삭제 확인·취소 및 이력 보존 | PASS |
| G659 토픽별 출제 수 경계 및 미제출 취소 | PASS |
| G660 오답노트 재도전 창 닫기 | PASS |
| G661 실제 손상 파일 저장 실패, 메모리/파일 보존 | PASS |
| G662 LIVE 빈 이력 N/A 및 DEMO 분리 | PASS |
| G663 SHORT 대소문자·공백 채점 및 재도전 | PASS |
| G671 Main LIVE GUI 실행 및 창 닫기 | PASS |
| G672 Main DEMO GUI 옵션 순서 1 | PASS |
| G673 Main DEMO GUI 옵션 순서 2 및 복원 | PASS |
| G674 공개 시드 원본 비교 | PASS |
| G675 중복 옵션 오류 및 런타임 미생성 | PASS |
| G676 headless 오류 및 런타임 미생성 | PASS |

신규 GUI 테스트 19/19 PASS. 기존 도메인 18, 실제 저장소 22, 분석 16, 데이터 품질 15, 코드형 문항 38 = 109/109 PASS(변경 전 Swing 작업 기반에서 실행). 최종 패치 검증은 아래 명령을 기준으로 한다.

### 개선 기록

- UI-01: 첫 화면 캡처에서 BoxLayout의 정렬 값이 달라 통계/추천 패널이 오른쪽에 치우쳤다. 컴포넌트 수평 정렬과 크기 제약을 통일하고 화면을 재캡처했으며, GUI 테스트 13개를 재실행하여 통과했다.
- UI-02: Linux POSIX 로캘에서 headless 안내의 한글이 깨져 스모크 검증 문자열이 일치하지 않았다. ASCII 오류 문구를 병기하고 G676을 재검증하여 통과했다.

## 제한 및 최종 검증 방법

작업 컨테이너에서 GitHub clone이 DNS 오류로 실패했다. 기존 패치와 GitHub 원격 blob을 대조하여 Main, QuizService, FileRepository, AnalyticsService 및 네 도메인 클래스의 정확한 기준 파일을 구성했다. ConsoleUI 전체 및 Stage03Test는 작업 컨테이너에 완전 복원하지 못했으므로 로컬 컴파일에는 이전 ConsoleUI 골격이 사용되었으며, 이 골격은 배포 패치에 포함되지 않는다. 기존 145개 전부의 회귀 테스트 및 실제 Mac 화면·JDK 17 런타임 검증은 학생 환경에서 수행해야 한다. 19개 GUI 검증은 실제 기준 서비스 및 정식 시드로 수행했으며 신규 Main GUI 경로를 포함한다. 원격 저장소는 변경하지 않았다. 최종 TC01~TC30은 Stage 07 범위다.

```sh
mkdir -p out
javac --release 17 -encoding UTF-8 -Xlint:all -Werror -d out src/*.java tools/*.java tests/*.java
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
```

목표: 기존 145개 + 신규 19개 = 164개. Mac은 그래픽 데스크톱에 로그인한 터미널에서 실행한다. Linux의 가상 디스플레이 검증은 `xvfb-run -a java -cp out Stage065GuiTest` 및 `xvfb-run -a bash tests/stage065-smoke.sh`로 수행할 수 있다. 테스트는 사용자가 실제 학습에 사용하는 runtime 디렉터리를 읽거나 쓰지 않는다.
