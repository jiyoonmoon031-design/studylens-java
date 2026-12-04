# 클래스 구조 기준선 — v1.0

9개 핵심 클래스 및 역할을 확정한다. 기본 패키지와 단일 프로세스 앱 유지. Stage 06.5에 SwingUI를 선택적 프레젠테이션 클래스로 추가한다. 코드 골격은 인터페이스 계약을 나타내며 도메인 검증과 기능은 후속 단계에서 구현한다.

```mermaid
classDiagram
    Main ..> ConsoleUI
    Main ..> SwingUI
    SwingUI --> QuizService
    SwingUI --> AnalyticsService
    Main ..> FileRepository
    Main ..> QuizService
    Main ..> AnalyticsService
    ConsoleUI --> QuizService
    ConsoleUI --> AnalyticsService
    QuizService --> FileRepository
    QuizService --> Question
    QuizService --> Attempt
    AnalyticsService ..> Question
    AnalyticsService ..> Attempt
    Question <|-- MultipleChoiceQuestion
    Question <|-- ShortAnswerQuestion
    class Question {
        <<abstract>>
        -String id
        -String topic
        -int difficulty
        -String content
        -String explanation
        -String source
        -boolean active
        +isValidAnswer(String) boolean
        +isCorrect(String) boolean
    }
```

| 클래스 | 책임 | 주요 계약 |
|---|---|---|
| Main | 인자 처리, 실행 경로, 객체 조립 | main(args) |
| ConsoleUI | 메뉴/입력/출력만 수행 | run(), showMenu(), readInt(), showAnalytics() |
| SwingUI (추가) | Swing 화면/이벤트, 공통 서비스 호출 | launch(), navigate(), 화면별 렌더링 및 modal 폼·퀴즈 |
| Question | 공통 문제 속성, 추상 채점 | isValidAnswer(), isCorrect(), deactivate(), editMetadata() |
| MultipleChoiceQuestion | 4개 선지와 정답 번호 | getOptions(), getCorrectIndex(), 채점 재정의 |
| ShortAnswerQuestion | 단답형 정답과 검증 | getCorrectAnswer(), 채점 재정의 |
| Attempt | 불변 풀이 기록 | 생성자, getter |
| QuizService | CRUD, 출제, 답안 제출, 미해결 오답 | load(), addQuestion(), search(), edit(), remove(), selectQuestions(), submitAnswer(), getUnresolved() |
| AnalyticsService | 입력을 수정하지 않는 집계 및 추천 | summarize(), topicStats(), weakestTopics(), recommend() |
| FileRepository | 초기화, 읽기, 쓰기, TSV codec | initialize(), loadQuestions(), loadAttempts(), saveQuestions(), saveAttempts(), encodeField(), decodeField() |

## 설계 결정

1. 캡슐화: 필드는 private, 식별자 불변. Question은 변경 시 새 객체를 만드는 copy-on-write 방식으로 구체화한다. `deactivate()` 및 `editMetadata()`는 새 Question을 반환하며 원본을 변경하지 않는다. 핵심 필드 변경도 동일 ID의 대체 객체로 수행한다. 서비스가 저장에 성공한 뒤 컬렉션을 교체한다.
2. 다형성: QuizService는 `Question.isValidAnswer(answer)` 및 `Question.isCorrect(answer)`를 호출한다. 파일 복원에서만 유형별 생성 분기를 사용한다. MCQ 선지는 List.copyOf 등으로 방어 복사한다.
3. `HashMap<String, Question>`: ID 조회. `ArrayList<Attempt>`: 이력 순회. `ArrayList<Question>`: 무작위 출제 후보. 집계는 별도 `HashMap`과 `Comparator` 사용. 서비스 밖으로는 읽기 전용 스냅샷 반환.
4. AnalyticsService는 UI/파일 I/O와 분리하고 질문·이력 스냅샷을 입력받는다. 결과용 중첩 record(Summary, ReviewItem)는 핵심 클래스 9개와 별개인 단순 값 객체다.
5. IOException은 FileRepository → QuizService → ConsoleUI로 전달되어 사용자 메시지와 재입력/복귀로 처리한다. 초기 데이터 로딩 실패 시 Main에서 안전 종료한다.
6. 외부 인터페이스를 억지로 도입하지 않는다. 상속, 추상 메소드, 다형성 및 컬렉션 활용을 시연한다.

## 개발 순서

Question/MCQ/SHORT/Attempt → QuizService/ConsoleUI → FileRepository → AnalyticsService → 합성 데이터 생성 도구와 테스트. FileRepository 없이 진행하는 초반에는 임시 테스트 fixture를 사용하고, F08 통합 전 기능 완료를 선언하지 않는다.

`src/`의 초기 골격은 미구현 계약에 `UnsupportedOperationException`을 사용한다. 정상적인 제품 동작 중 이 예외가 발생하도록 출시하지 않는다. 정확한 구현 인수 조건은 requirements.md 참조.

## Stage 06.5 UI 추가 결정

기존 ConsoleUI와 서비스 API, TSV 포맷을 수정하지 않는다. Main이 `--gui`에 따라 SwingUI를 선택한다. 데이터 로드 후 Swing 이벤트와 서비스 상태 변경은 EDT에서 직렬화한다. 소규모 로컬 TSV I/O는 기존 동기 서비스 호출을 사용한다. 저장 성공 전에는 성공 표시 또는 다음 문항 이동을 허용하지 않는다. 두 UI는 동일한 저장 경로를 사용하며 동시 실행은 지원하지 않는다.
