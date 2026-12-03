import java.io.IOException;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Scanner;

/** 콘솔 입력 및 출력. 도메인 처리나 파일 저장은 서비스에 위임한다. */
public class ConsoleUI {
    private static final int CANCELLED = Integer.MIN_VALUE;
    private static final List<String> TOPICS = List.of(
            "BASIC", "LOOP", "OOP", "INHERIT", "COLLECTION", "EXCEPTION_IO");

    private final Scanner scanner;
    private final QuizService quizService;
    private final AnalyticsService analyticsService;
    private final PrintStream output;
    private boolean inputClosed;

    public ConsoleUI(Scanner scanner, QuizService quizService, AnalyticsService analyticsService) {
        this(scanner, quizService, analyticsService, System.out);
    }

    /** 테스트에서 콘솔 출력을 격리할 수 있도록 출력 대상을 주입하는 보조 생성자. */
    public ConsoleUI(Scanner scanner, QuizService quizService, AnalyticsService analyticsService,
                     PrintStream output) {
        this.scanner = Objects.requireNonNull(scanner);
        this.quizService = Objects.requireNonNull(quizService);
        this.analyticsService = Objects.requireNonNull(analyticsService);
        this.output = Objects.requireNonNull(output);
    }

    /** EOF를 정상 종료로 처리하며 F01~F07 메뉴를 반복 실행한다. */
    public void run() {
        output.println("StudyLens - quiz and review");
        output.println("문제 관리·퀴즈·오답노트·학습 분석·복습 추천");
        while (!inputClosed) {
            showMenu();
            int choice = readInt("선택: ", 0, 7);
            if (choice == CANCELLED) {
                if (!inputClosed) output.println("메인 메뉴에서는 0을 입력하면 종료됩니다.");
                continue;
            }
            if (choice == 0) {
                output.println("StudyLens를 종료합니다.");
                return;
            }

            try {
                switch (choice) {
                    case 1 -> addQuestion();
                    case 2 -> searchQuestions();
                    case 3 -> manageQuestion();
                    case 4 -> runQuiz();
                    case 5 -> reviewWrongAnswers();
                    case 6 -> showAnalytics();
                    case 7 -> showRecommendations();
                    default -> throw new IllegalStateException("처리할 수 없는 메뉴입니다.");
                }
            } catch (IOException error) {
                output.println("저장 실패: 변경을 반영하지 않았습니다. (" + error.getMessage() + ")");
            } catch (IllegalArgumentException | IllegalStateException error) {
                output.println("처리 실패: " + error.getMessage());
            }
        }
        output.println("입력이 종료되어 StudyLens를 종료합니다.");
    }

    private void showMenu() {
        output.println();
        output.println("=== StudyLens ===");
        output.println("1. 문제 등록");
        output.println("2. 문제 검색·조회");
        output.println("3. 문제 수정·비활성화");
        output.println("4. 퀴즈 풀기");
        output.println("5. 오답노트·재도전");
        output.println("6. 학습 분석");
        output.println("7. 맞춤형 복습 추천");
        output.println("0. 종료");
    }

    /** 숫자 형식과 범위를 확인하고, :back 또는 EOF이면 CANCELLED를 반환한다. */
    private int readInt(String prompt, int min, int max) {
        while (!inputClosed) {
            String value = readLine(prompt);
            if (value == null) return CANCELLED;
            try {
                int parsed = Integer.parseInt(value.strip());
                if (parsed >= min && parsed <= max) return parsed;
            } catch (NumberFormatException ignored) {
                // 아래의 공통 안내를 출력하고 다시 입력받는다.
            }
            output.printf(Locale.ROOT, "%d~%d 사이의 숫자를 입력하세요.%n", min, max);
        }
        return CANCELLED;
    }

    private void addQuestion() throws IOException {
        output.println("\n[문제 등록] 언제든 :back을 입력하면 취소됩니다.");
        int type = readInt("유형 (1=MCQ, 2=SHORT): ", 1, 2);
        if (type == CANCELLED) return;
        String topic = readTopic("토픽", null, false);
        if (topic == null) return;
        int difficulty = readInt("난이도 (1~3): ", 1, 3);
        if (difficulty == CANCELLED) return;
        String content = readRequired("문제 내용: ", null);
        if (content == null) return;

        String id = quizService.nextQuestionId();
        Question question;
        if (type == 1) {
            List<String> options = new ArrayList<>();
            for (int index = 1; index <= 4; index++) {
                String option = readRequired("선지 " + index + ": ", null);
                if (option == null) return;
                options.add(option);
            }
            int correct = readInt("정답 번호 (1~4): ", 1, 4);
            if (correct == CANCELLED) return;
            String explanation = readRequired("해설: ", null);
            if (explanation == null) return;
            String source = readRequired("출처: ", null);
            if (source == null) return;
            question = new MultipleChoiceQuestion(id, topic, difficulty, content, explanation,
                    source, true, options, correct);
        } else {
            String answer = readRequired("정답: ", null);
            if (answer == null) return;
            String explanation = readRequired("해설: ", null);
            if (explanation == null) return;
            String source = readRequired("출처: ", null);
            if (source == null) return;
            question = new ShortAnswerQuestion(id, topic, difficulty, content, explanation,
                    source, true, answer);
        }

        quizService.addQuestion(question);
        output.println("등록 완료: " + id);
    }

    private void searchQuestions() {
        output.println("\n[문제 검색] 빈 입력은 전체, :back은 취소입니다.");
        String id = readOptional("ID: ");
        if (id == null) return;
        String keyword = readOptional("문제 내용 키워드: ");
        if (keyword == null) return;
        String topic = readTopic("토픽", null, true);
        if (topic == null) return;
        Integer difficulty = readOptionalDifficulty();
        if (difficulty != null && difficulty == CANCELLED) return;
        Boolean includeInactive = readYesNo("비활성 문제도 표시할까요? (y/N): ", false);
        if (includeInactive == null) return;

        List<Question> result = quizService.search(emptyToNull(id), emptyToNull(keyword),
                emptyToNull(topic), difficulty, includeInactive);
        if (result.isEmpty()) {
            output.println("조건에 맞는 문제가 없습니다.");
            return;
        }
        output.println("검색 결과: " + result.size() + "개");
        for (Question question : result) showQuestion(question, true);
    }

    private void manageQuestion() throws IOException {
        output.println("\n[문제 수정·비활성화] :back은 취소입니다.");
        String id = readRequired("문제 ID: ", null);
        if (id == null) return;
        List<Question> found = quizService.search(id.strip(), null, null, null, true);
        if (found.isEmpty()) {
            output.println("존재하지 않는 문제 ID입니다.");
            return;
        }
        Question current = found.get(0);
        showQuestion(current, true);
        int action = readInt("1=수정, 2=비활성화, 0=취소: ", 0, 2);
        if (action == CANCELLED || action == 0) return;
        if (action == 2) {
            Boolean confirmed = readYesNo("비활성화할까요? (y/N): ", false);
            if (confirmed == null || !confirmed) return;
            quizService.remove(current.getId());
            output.println("비활성화 완료: " + current.getId());
            return;
        }
        editQuestion(current);
    }

    private void editQuestion(Question current) throws IOException {
        boolean attempted = quizService.getAttemptsSnapshot().stream()
                .anyMatch(attempt -> attempt.getQuestionId().equals(current.getId()));
        if (attempted) output.println("풀이 이력이 있어 해설과 출처만 수정할 수 있습니다.");

        Question replacement;
        if (attempted) {
            String explanation = readRequired("해설 [현재값 유지=Enter]: ",
                    current.getExplanation());
            if (explanation == null) return;
            String source = readRequired("출처 [현재값 유지=Enter]: ", current.getSource());
            if (source == null) return;
            replacement = current.editMetadata(explanation, source);
        } else {
            replacement = readFullReplacement(current);
            if (replacement == null) return;
        }
        quizService.edit(current.getId(), replacement);
        output.println("수정 완료: " + current.getId());
    }

    private Question readFullReplacement(Question current) {
        String topic = readTopic("토픽", current.getTopic(), false);
        if (topic == null) return null;
        int difficulty = readIntWithDefault("난이도 (1~3)", current.getDifficulty(), 1, 3);
        if (difficulty == CANCELLED) return null;
        String content = readRequired("문제 내용 [현재값 유지=Enter]: ", current.getContent());
        if (content == null) return null;
        String explanation = readRequired("해설 [현재값 유지=Enter]: ",
                current.getExplanation());
        if (explanation == null) return null;
        String source = readRequired("출처 [현재값 유지=Enter]: ", current.getSource());
        if (source == null) return null;

        if (current instanceof MultipleChoiceQuestion mcq) {
            List<String> options = new ArrayList<>();
            for (int index = 0; index < 4; index++) {
                String option = readRequired("선지 " + (index + 1) + " [현재값 유지=Enter]: ",
                        mcq.getOptions().get(index));
                if (option == null) return null;
                options.add(option);
            }
            int correct = readIntWithDefault("정답 번호 (1~4)", mcq.getCorrectIndex(), 1, 4);
            if (correct == CANCELLED) return null;
            return new MultipleChoiceQuestion(current.getId(), topic, difficulty, content,
                    explanation, source, current.isActive(), options, correct);
        }
        ShortAnswerQuestion shortAnswer = (ShortAnswerQuestion) current;
        String answer = readRequired("정답 [현재값 유지=Enter]: ",
                shortAnswer.getCorrectAnswer());
        if (answer == null) return null;
        return new ShortAnswerQuestion(current.getId(), topic, difficulty, content,
                explanation, source, current.isActive(), answer);
    }

    private void runQuiz() throws IOException {
        output.println("\n[퀴즈] 빈 토픽은 전체, :back은 취소입니다.");
        String topic = readTopic("토픽", null, true);
        if (topic == null) return;
        int available = quizService.search(null, null, emptyToNull(topic), null, false).size();
        if (available == 0) {
            output.println("출제 가능한 문제가 없습니다.");
            return;
        }
        int count = readInt("문항 수 (1~" + available + "): ", 1, available);
        if (count == CANCELLED) return;

        List<Question> selected = quizService.selectQuestions(emptyToNull(topic), count);
        int correct = 0;
        for (int index = 0; index < selected.size(); index++) {
            Question question = selected.get(index);
            output.printf(Locale.ROOT, "%n[%d/%d]%n", index + 1, selected.size());
            showQuestion(question, false);
            long started = System.nanoTime();
            String answer = readValidAnswer(question);
            if (answer == null) {
                output.println("퀴즈를 취소했습니다. 현재 문제의 이력은 저장되지 않았습니다.");
                return;
            }
            long duration = Math.max(0, (System.nanoTime() - started) / 1_000_000_000L);
            Attempt attempt = quizService.submitAnswer(question.getId(), answer, duration);
            if (attempt.isCorrect()) {
                correct++;
                output.println("정답입니다.");
            } else {
                output.println("오답입니다.");
            }
            output.println("해설: " + question.getExplanation());
        }
        output.printf(Locale.ROOT, "세션 점수: %d/%d%n", correct, selected.size());
    }

    private void reviewWrongAnswers() throws IOException {
        output.println("\n[오답노트]");
        List<Question> unresolved = quizService.getUnresolved();
        if (unresolved.isEmpty()) {
            output.println("현재 미해결 오답이 없습니다.");
            return;
        }
        for (Question question : unresolved) showQuestion(question, false);
        String id = readRequired("재도전할 문제 ID: ", null);
        if (id == null) return;
        Question selected = unresolved.stream()
                .filter(question -> question.getId().equals(id.strip()))
                .findFirst()
                .orElse(null);
        if (selected == null) {
            output.println("미해결 오답 목록에 없는 ID입니다.");
            return;
        }

        retryQuestion(selected);
    }

    /** F05/F07 재도전을 같은 저장·채점 흐름으로 처리한다. */
    private boolean retryQuestion(Question selected) throws IOException {
        showQuestion(selected, false);
        long started = System.nanoTime();
        String answer = readValidAnswer(selected);
        if (answer == null) return false;
        long duration = Math.max(0, (System.nanoTime() - started) / 1_000_000_000L);
        Attempt attempt = quizService.submitAnswer(selected.getId(), answer, duration);
        output.println(attempt.isCorrect() ? "정답입니다. 오답노트에서 해결되었습니다."
                : "오답입니다. 다음에 다시 도전하세요.");
        output.println("해설: " + selected.getExplanation());
        return true;
    }

    private String readValidAnswer(Question question) {
        while (!inputClosed) {
            String answer = readLine("답안: ");
            if (answer == null) return null;
            if (question.isValidAnswer(answer)) return answer;
            output.println(question instanceof MultipleChoiceQuestion
                    ? "1~4 중 하나를 입력하세요."
                    : "빈 답안과 탭은 허용되지 않습니다.");
        }
        return null;
    }

    private void showQuestion(Question question, boolean showAnswer) {
        output.printf(Locale.ROOT, "%s | %s | 난이도 %d | %s%n", question.getId(),
                question.getTopic(), question.getDifficulty(),
                question.isActive() ? "활성" : "비활성");
        output.println("문제: " + question.getContent());
        if (question instanceof MultipleChoiceQuestion mcq) {
            for (int index = 0; index < mcq.getOptions().size(); index++) {
                output.println((index + 1) + ". " + mcq.getOptions().get(index));
            }
            if (showAnswer) output.println("정답: " + mcq.getCorrectIndex());
        } else if (showAnswer) {
            output.println("정답: " + ((ShortAnswerQuestion) question).getCorrectAnswer());
        }
        if (showAnswer) {
            output.println("해설: " + question.getExplanation());
            output.println("출처: " + question.getSource());
        }
    }

    /** F06: 과거 이력의 전체·개념별 정답률과 취약 개념을 출력한다. */
    private void showAnalytics() {
        List<Attempt> attempts = quizService.getAttemptsSnapshot();
        AnalyticsService.Summary summary = analyticsService.summarize(attempts);
        output.println("\n[학습 분석]");
        output.printf(Locale.ROOT, "전체 풀이 %d건 / 정답 %d건 / 정답률 %s%n",
                summary.attempts(), summary.correct(), formatAccuracy(summary));
        output.println("개념             풀이    정답    정답률");
        for (var entry : analyticsService.topicStats(attempts).entrySet()) {
            AnalyticsService.Summary stat = entry.getValue();
            output.printf(Locale.ROOT, "%-15s %6d %6d %8s%n", entry.getKey(),
                    stat.attempts(), stat.correct(), formatAccuracy(stat));
        }
        List<String> weakest = analyticsService.weakestTopics(attempts);
        output.println("취약 개념: " + (weakest.isEmpty() ? "N/A" : String.join(", ", weakest)));
        if (weakest.isEmpty()) output.println("학습 기록이 쌓이면 취약 개념을 분석합니다.");
    }

    private static String formatAccuracy(AnalyticsService.Summary summary) {
        return summary.accuracyPercent().isPresent()
                ? String.format(Locale.ROOT, "%.1f%%", summary.accuracyPercent().getAsDouble())
                : "N/A";
    }

    /** F07: 현재 추천 목록만 선택 가능하며 유효 재도전 저장 뒤 즉시 갱신한다. */
    private void showRecommendations() throws IOException {
        output.println("\n[맞춤형 복습 추천]");
        List<AnalyticsService.ReviewItem> items = printRecommendations();
        if (items.isEmpty()) return;
        String id = readOptional("재도전할 추천 문제 ID (Enter/:back=취소): ");
        if (id == null || id.isEmpty()) return;
        if (items.stream().noneMatch(item -> item.questionId().equals(id))) {
            output.println("추천 목록에 없는 ID입니다.");
            return;
        }
        Question selected = quizService.getQuestionsSnapshot().get(id);
        if (retryQuestion(selected)) {
            output.println("\n[복습 추천 갱신]");
            printRecommendations();
        }
    }

    private List<AnalyticsService.ReviewItem> printRecommendations() {
        List<AnalyticsService.ReviewItem> items = analyticsService.recommend(
                quizService.getQuestionsSnapshot(), quizService.getAttemptsSnapshot(), 3);
        if (items.isEmpty()) {
            output.println("추천할 미해결 오답이 없습니다.");
            return items;
        }
        output.println("누적 오답 횟수 > 최근 오답 시각 > 문제 ID 순 (최대 3개)");
        for (int index = 0; index < items.size(); index++) {
            AnalyticsService.ReviewItem item = items.get(index);
            output.printf(Locale.ROOT, "%d. %s | %s | 누적 오답 %d회 | 최근 오답(UTC) %s%n",
                    index + 1, item.questionId(), item.topic(), item.wrongCount(), item.latestWrongAt());
        }
        return items;
    }

    private String readTopic(String label, String current, boolean allowAll) {
        String suffix = allowAll ? ", 전체=Enter" : current == null ? "" : ", 현재값=Enter";
        while (!inputClosed) {
            String value = readLine(label + " " + TOPICS + suffix + ": ");
            if (value == null) return null;
            if (value.isBlank()) {
                if (allowAll) return "";
                if (current != null) return current;
            }
            String normalized = value.strip().toUpperCase(Locale.ROOT);
            if (TOPICS.contains(normalized)) return normalized;
            output.println("지원하는 토픽 코드를 입력하세요.");
        }
        return null;
    }

    private Integer readOptionalDifficulty() {
        while (!inputClosed) {
            String value = readLine("난이도 (1~3, 전체=Enter): ");
            if (value == null) return CANCELLED;
            if (value.isBlank()) return null;
            try {
                int parsed = Integer.parseInt(value.strip());
                if (parsed >= 1 && parsed <= 3) return parsed;
            } catch (NumberFormatException ignored) {
                // 아래 안내 후 재입력한다.
            }
            output.println("1~3 또는 빈 값을 입력하세요.");
        }
        return CANCELLED;
    }

    private int readIntWithDefault(String label, int current, int min, int max) {
        while (!inputClosed) {
            String value = readLine(label + " [현재 " + current + ", 유지=Enter]: ");
            if (value == null) return CANCELLED;
            if (value.isBlank()) return current;
            try {
                int parsed = Integer.parseInt(value.strip());
                if (parsed >= min && parsed <= max) return parsed;
            } catch (NumberFormatException ignored) {
                // 아래 안내 후 재입력한다.
            }
            output.printf(Locale.ROOT, "%d~%d 사이의 숫자를 입력하세요.%n", min, max);
        }
        return CANCELLED;
    }

    private Boolean readYesNo(String prompt, boolean defaultValue) {
        while (!inputClosed) {
            String value = readLine(prompt);
            if (value == null) return null;
            if (value.isBlank()) return defaultValue;
            if (value.equalsIgnoreCase("y") || value.equalsIgnoreCase("yes")) return true;
            if (value.equalsIgnoreCase("n") || value.equalsIgnoreCase("no")) return false;
            output.println("y 또는 n을 입력하세요.");
        }
        return null;
    }

    private String readRequired(String prompt, String defaultValue) {
        while (!inputClosed) {
            String value = readLine(prompt);
            if (value == null) return null;
            if (value.isBlank() && defaultValue != null) return defaultValue;
            if (Question.isValidText(value)) return value;
            output.println("빈 값과 탭은 허용되지 않습니다.");
        }
        return null;
    }

    /** 빈 문자열을 보존해야 하는 선택 입력. null은 :back 또는 EOF다. */
    private String readOptional(String prompt) {
        String value = readLine(prompt);
        return value == null ? null : value.strip();
    }

    private String readLine(String prompt) {
        output.print(prompt);
        if (!scanner.hasNextLine()) {
            inputClosed = true;
            output.println();
            return null;
        }
        String value = scanner.nextLine();
        if (value.strip().equalsIgnoreCase(":back")) return null;
        return value;
    }

    private static String emptyToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }
}
