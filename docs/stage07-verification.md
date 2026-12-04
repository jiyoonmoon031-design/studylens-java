# StudyLens — Stage 07 최종 검증 증빙

**기준일:** 2026-12-04 · **기준 소스:** [08c0aec28e0270e40d477115c94b471a23f7da9d](https://github.com/jiyoonmoon031-design/studylens-java/commit/08c0aec28e0270e40d477115c94b471a23f7da9d)

## 1. 검증 범위와 결론

- GitHub 공개 저장소 main의 기준 SHA를 직접 조회했다. Stage 06.5의 Mac 실행 로그에서 기존 145개와 Swing GUI 19개, 총 **164/164 PASS**를 확인했다. Java 21에서 `--release 17 -Xlint:all -Werror`, class major 61 확인.
- Stage 07에서는 원격의 도메인·서비스·저장소·분석 7개 Java 파일 및 두 공개 시드의 Git blob SHA를 Linux 검증용 복사본과 대조하고, 추가 인수 검증 6개(A701~A706)를 Linux OpenJDK 21.0.12.1에서 직접 실행했다. **6/6 PASS**. 따라서 서로 다른 실행 환경의 증빙 합계는 170건(164+6)이다. Mac 한 번의 실행에서 170건을 통과했다는 뜻은 아니다.
- 기존 TC01~TC30의 조건은 아래와 같이 기존 실행 증빙과 추가 테스트로 매핑했다. TC 번호 30개를 독립적인 테스트 30개로 새로 실행한 것은 아니며, 같은 테스트가 여러 조건을 지원한다. 구체적 UI 출력/서비스 조건은 조합 근거로 표시했다.
- 2026-12-04 별도 제출 전 검토 기록에서 공개 기준 소스 `08c0aec`의 clean clone, OpenJDK 21.0.13.0.3, `--release 17`, 경고 0개, 기존 164/164 PASS가 확인되었다고 보고되었다. 추가 6개는 Linux JDK 21에서 수행한 결과이며, Mac에서의 추가 6개 재실행 및 실제 JDK 17 런타임 검증은 이 기록 시점에 미확인이다. 발표자료의 대표 수치는 공개 기준 소스에서 재현된 164/164이다.

## 2. 단계별 실행 증빙

| 테스트 | 환경 및 결과 |
|---|---|
| D01~D18 도메인 | Mac 18/18 |
| S301~S318 서비스/콘솔 | Mac 18/18 |
| S401~S422 저장소 | Mac 22/22 |
| M401~M407 Main | Mac 7/7 |
| S501~S516 분석 | Mac 16/16 |
| M501~M505 분석 통합 | Mac 5/5 |
| 코드형 문항 38개 | Mac 38/38 |
| S601~S615 데이터 | Mac 15/15 |
| M601~M606 정식 시드 실행 | Mac 6/6 |
| G651~G663 Swing | Mac 13/13 |
| G671~G676 Main GUI | Mac 6/6 |
| A701~A706 추가 검증 | Linux JDK 21 6/6 |

Mac 근거: [docs/test-results.md](https://github.com/jiyoonmoon031-design/studylens-java/blob/08c0aec28e0270e40d477115c94b471a23f7da9d/docs/test-results.md), Mac 실행 로그(2026-12-04). 추가 테스트는 `tests/Stage07SupplementTest.java`.

## 3. TC01~TC30 추적성 매트릭스

‘근거 확인’은 연결된 테스트의 실제 PASS와 검증 코드를 확인했음을 뜻한다. 기존 시험의 입력값과 실행 층이 다를 때 추가 시험이나 교차 증거를 명시했다.

| ID | 요구 조건 | 실행 근거 | 판정/관찰 |
|---|---|---|---|
| TC01 | MCQ 등록·ID·저장 | G653, S303/S304 | 근거 확인: 60→61, Q061 파일 로드 |
| TC02 | SHORT 등록·빈 선지 4개 | G654, S409, A706 | 근거 확인: 13열, 네 빈 선지, 61문제 |
| TC03 | 조건 검색·정렬·0건 | S306, G652 | 근거 확인: ID 순, Q999 0건 |
| TC04 | 미풀이 문제 수정·ID 유지 | S307, G654 | 근거 확인: 같은 ID, 여러 줄 수정·복원 |
| TC05 | 풀이 후 수정 제한·논리 삭제 | S308/S310, G655/G658, S415 | 근거 확인: 핵심 필드 잠금, 비활성 출제 제외, 과거 이력 보존 |
| TC06 | MCQ 정답 2·이력·해설 | S311, G656, A702, 수동 Q051 | 근거 확인: true 저장, 수동 해설 출력 |
| TC07 | MCQ 오답 1·이력·해설 | S315, A702, 수동 Q016 | 근거 확인: 입력 1 false 저장; 수동 오답 해설은 Q016 입력 2에서 관찰 |
| TC08 | SHORT ` Dog ` 정답 | G663, D11 | 근거 확인: 공백 제거, true |
| TC09 | SHORT `dog` 오답 | G663, D11 | 근거 확인: 대소문자 구분, false |
| TC10 | 같은 토픽 5문제, 중복 없음 | S310, G659, A701 | 근거 확인: 추가 시험 6개 토픽 각각 5개 유효·고유 ID |
| TC11 | 연속 2회 오답, 미해결 1개 | A702, M502 | 근거 확인: 같은 문제 1개, 누적 2회 |
| TC12 | 재도전 정답·과거 2회 보존 | A702, M504/M505 | 근거 확인: 미해결 제외, 기존 오답 2건 유지 |
| TC13 | 해결 후 다시 오답 | S315, S510, A702 | 근거 확인: 재등장, 누적 3회 |
| TC14 | 7/10 = 70.0% | S502 | 근거 확인: 정확한 집계 |
| TC15 | 136/200=68.0%, 6개 토픽 | S609/S610/S611, M602/M603, G651 | 근거 확인: 정식 합성 시드·EXCEPTION_IO 최저 |
| TC16 | 이력 없음 N/A | S501/S503/S506, M601, G662 | 근거 확인: 0%와 N/A 구별 |
| TC17 | 최저율 동률·반올림 전 비교 | S504/S505 | 근거 확인: 동률 전체, 교차곱 정확 비교 |
| TC18 | 고정 fixture 순위 Q051→Q041→Q052 | S508/S509/S510 | 근거 확인: 해결·비활성 제외, 재도전 후 Q041→Q052. 정식 시드 순위와 다름 |
| TC19 | 오답 수·시각 동률 ID 오름차순 | S513, S512 | 근거 확인: 숫자 ID 오름차순, 최신 이력 동일 시각 ID 규칙 |
| TC20 | 추천 대상 없음 | S514, M501, M601 | 근거 확인: 빈 결과와 안내 |
| TC21 | 첫 LIVE 60개·0건·시드 보호 | M601/M606, S615, G674 | 근거 확인 |
| TC22 | 재시작·필드·통계·escape | S407/S414/S421, G654/G657, M605 | 근거 확인: 한글·개행·백슬래시 왕복, 변경 이력 및 통계 복원 |
| TC23 | DEMO 200건·변경 지속·LIVE 불변 | M602/M604/M605/M606, S615 | 근거 확인: 200→201·68.2%, LIVE 파일 바이트 비교 |
| TC24 | 손상 헤더·열·참조·원본 보호 | S410~S413/S417, M404 | 근거 확인: 검증 실패와 자동 덮어쓰기 금지 |
| TC25 | 저장 실패 시 성공 표시 금지·롤백 | S418/S419/S422, G661 | 근거 확인: 메모리·원본 바이트 보존, GUI 저장 실패 표시 |
| TC26 | abc/-1/99 메뉴 재입력 | S316 | 근거 확인: 범위 안내 및 정상 종료 |
| TC27 | 중복 ID 로드 거부·발급 충돌 방지 | S412, S303/S304 | 근거 확인: 중복 문제·이력 거부, 다음 ID 발급 |
| TC28 | 존재하지 않는 ID·변경 없음 | S312, G652, M503, A703 | 근거 확인: 조회 0건, 추천 오류 안내, 조회/수정/삭제/채점 거부 및 바이트 불변 |
| TC29 | 빈 값·난이도·MCQ 0/5 거부 | D04/D05/D09, S312, G653/G656, A704 | 근거 확인: 정확한 입력값, 이력 미생성, GUI 오류 |
| TC30 | 0/초과/후보 0·취소 | S310/S318, G659/G660, M503, A705 | 근거 확인: 서비스 0·초과·후보 없음 거부, UI 취소/복귀 및 미제출 이력 불변. 단일 UI 실행에서 모든 경계의 연속 출력 검증은 별도 미실행 |

## 4. Stage 07 추가 검증 실제 실행

```text
PASS A701 TC10 five unique active questions
PASS A702 TC06-07 and TC11-13 actual grading and historical counts
PASS A703 TC28 missing IDs cannot change state
PASS A704 TC29 invalid answer and difficulty create no record
PASS A705 TC30 zero and excess count, no active candidates
PASS A706 TC02 short answer storage blank option columns
Stage 07 supplemental: 6 passed, 0 failed
```

공개 시드 SHA-256: questions.tsv `076807985952b327a0686c191d2cc7ce165a84490226d133b636af5da3460ae7`; demo-attempts.tsv `3da7b9cbe519814a24b68dfa33108588529e5d40f5eb0ddeec03eb008b7ff961`.

Linux 검증용 파일 Git blob 대조: Question 4577443, MultipleChoiceQuestion 410fdbb, ShortAnswerQuestion 3199f49, Attempt 4018d52, FileRepository 81d2285, QuizService 5721332, AnalyticsService d84940a, questions.tsv 8594765, demo-attempts.tsv 98a75aa. 추가 시험은 이 파일만 사용하며 사용자 런타임에 접근하지 않는다.

## 5. 수동 시연 및 개선 이력

- 콘솔: 초기 200건/136정답/68.0% → Q016 오답, Q051 정답 → 202건/137정답/67.8%. 추천 Q051·Q054·Q056 → Q054·Q056·Q059. 재실행 202건 로드, Q061 등록 및 복합 검색 성공.
- GUI: 2026-12-04 실제 Mac 실행 캡처 10장. 대시보드 61문제·210건·66.7%·미해결 22개; 이후 분석 61문제·221건·147정답·74오답·66.5%·미해결 23개. DEMO 합성 이력에 시연 중 풀이한 결과이므로 초기 합성 시드 통계와 구분한다.
- GUI 추천 시연: Q054(누적 오답 4회)·Q060·Q059 → Q054 정답(선택 4, CF) → Q060·Q059·Q045. 캡처 순서와 실제 화면 근거에 따른 관찰.
- UI-01: 초기 GUI BoxLayout 정렬 문제 수정, 13개 GUI 시험 재통과. UI-02: Linux POSIX 로캘 headless 오류 한글 깨짐, ASCII 문구 병기 후 G676 재통과. 출처: docs/stage065.md.
- MAC-AWT-001: Mac에서 `Apple AWT : Error AWTView:awtComponent got null peer from CPlatformView` 2회 관찰. 이후 6개 GUI smoke 모두 PASS. 원인 및 재현 여부 미확정, 접근성을 비활성화하지 않음. 기능 실패 관찰 없음. 재발 시 JDK 버전 및 조작 시나리오 기록.
- 최초 BASIC 입력 거부는 이후 정상 입력되어 원인 미확정. GUI 토픽 드롭다운으로 직접 입력 부담을 낮춤. 결함 해결로 단정하지 않음.

## 6. 요구사항 및 평가 근거

| 공지 배점 | 구현·증빙 |
|---|---|
| 핵심 기능 30 | F01~F07 GUI/CLI, F08 저장, TC01~TC23 |
| 객체지향 25 | 10개 애플리케이션 클래스, Question 추상화와 다형성, 컬렉션 |
| 파일/예외 10 | 13/8열 UTF-8 TSV, 안전 저장, TC21~TC30 |
| 테스트/개선 15 | Mac 164건 + Linux 추가 6건, TC 매핑, 개선 기록 |
| 문서화 10 | 공개 repo·README·발표 PDF(게시 후 링크 확인) |
| 시연/설명 10 | 실제 Mac GUI 캡처, 실행 및 재도전 시나리오 |

## 7. 제출 전 검증 절차

1. macOS 개발 환경에서 `stage07-clean-verify.sh`를 실행한다(그래픽 데스크톱 필요). JDK 17이 있으면 `JAVA_HOME=$(/usr/libexec/java_home -v 17) bash ...`로 지정한다. 17이 없으면 JDK 21로 실행하고 실제 17 런타임 미검증을 표시한다.
2. 실제 성공 로그를 `docs/test-results.md`에 추가한다. 자동 성공을 가정하지 않는다.
3. `docs/stage07-verification.md`, `tests/Stage07SupplementTest.java`, `docs/presentation.pdf`를 공개 저장소에 추가하고 Push한다. 비로그인 상태에서 저장소와 발표 PDF 링크를 확인한다.
4. 학생 결과보고서의 이름·학번·학과 및 본인 확인을 작성하고 PDF로 다시 저장한다. 집현캠퍼스에는 결과보고서 PDF 1부만 제출한다. 공개 저장소에 학생 개인정보나 runtime을 올리지 않는다.

**잔여 리스크:** 실제 JDK 17 런타임, Mac에서의 추가 6개 재실행, AWT 관찰 원인 및 전체 강의 교안 대조는 미확인이다. 발표 PDF 링크의 비로그인 접근 여부는 게시 후 확인한다. 설문 완료는 제출자 확인 사항으로, 공개 저장소에는 설문 응답 내용과 학생 식별 정보를 포함하지 않는다. 본 문서는 확인된 증빙 정리이며 미수행 시험을 PASS로 기록하지 않는다.
