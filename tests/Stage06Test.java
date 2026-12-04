import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/** 정식 시드 및 합성 데이터 품질 검증. 실제 runtime 디렉터리에 접근하지 않는다. */
public final class Stage06Test {
    private static final List<String> TOPICS = List.of(
            "BASIC", "LOOP", "OOP", "INHERIT", "COLLECTION", "EXCEPTION_IO");
    private static final Path QUESTIONS = Path.of("data", "questions.tsv");
    private static final Path DEMO = Path.of("examples", "demo-attempts.tsv");
    private static int passed;
    private static void check(boolean condition) {
        if (!condition) throw new AssertionError("Stage 06 assertion failed");
    }
    @FunctionalInterface
    private interface Test { void run() throws Exception; }
    private static void run(String name, Test test) throws Exception {
        try { test.run(); } catch (Exception | AssertionError error) {
            System.err.println("FAIL " + name);
            throw error;
        }
        passed++;
        System.out.println("PASS " + name);
    }
    private static List<String> ids(List<AnalyticsService.ReviewItem> items) {
        return items.stream().map(AnalyticsService.ReviewItem::questionId).toList();
    }
    private static void deleteTree(Path root) throws IOException {
        try (Stream<Path> paths = Files.walk(root)) {
            for (Path path : paths.sorted(java.util.Comparator.reverseOrder()).toList()) {
                Files.deleteIfExists(path);
            }
        }
    }
    public static void main(String[] args) throws Exception {
        byte[] originalQuestions = Files.readAllBytes(QUESTIONS);
        byte[] originalDemo = Files.readAllBytes(DEMO);
        Path temp = Files.createTempDirectory("studylens-s06-");
        try {
            FileRepository repository = new FileRepository(temp.resolve("demo"));
            repository.initialize(QUESTIONS, DEMO);
            Map<String, Question> questions = repository.loadQuestions();
            List<Attempt> attempts = repository.loadAttempts(questions);
            AnalyticsService analytics = new AnalyticsService();
            run("S601 exactly 60 active questions and Q001-Q060", () -> {
                check(questions.size() == 60 && questions.values().stream().allMatch(Question::isActive));
                for (int i = 1; i <= 60; i++) check(questions.containsKey(String.format(Locale.ROOT, "Q%03d", i)));
            });
            run("S602 each topic 7 MCQ and 3 SHORT", () -> {
                for (String topic : TOPICS) {
                    List<Question> topicQuestions = questions.values().stream().filter(q -> q.getTopic().equals(topic)).toList();
                    check(topicQuestions.size() == 10);
                    check(topicQuestions.stream().filter(q -> q instanceof MultipleChoiceQuestion).count() == 7);
                    check(topicQuestions.stream().filter(q -> q instanceof ShortAnswerQuestion).count() == 3);
                }
            });
            run("S603 each topic difficulty 3/5/2", () -> {
                int[] targets = {3, 5, 2};
                for (String topic : TOPICS) for (int level = 1; level <= 3; level++) {
                    final int d = level;
                    check(questions.values().stream().filter(q -> q.getTopic().equals(topic)
                            && q.getDifficulty() == d).count() == targets[level - 1]);
                }
            });
            run("S604 unique question content, choices and official references", () -> {
                Set<String> contents = new HashSet<>();
                for (Question q : questions.values()) {
                    check(contents.add(q.getContent()) && !q.getExplanation().isBlank());
                    check(q.getSource().startsWith("자체 제작 | Java SE 17 | https://docs.oracle.com/"));
                    if (q instanceof MultipleChoiceQuestion mcq) check(new HashSet<>(mcq.getOptions()).size() == 4);
                }
            });
            run("S605 grading accepts stored keys and rejects incorrect MCQ keys", () -> {
                for (Question q : questions.values()) {
                    if (q instanceof MultipleChoiceQuestion mcq) {
                        for (int n = 1; n <= 4; n++) {
                            String answer = Integer.toString(n);
                            check(q.isValidAnswer(answer) && q.isCorrect(answer) == (n == mcq.getCorrectIndex()));
                        }
                    } else {
                        String key = ((ShortAnswerQuestion) q).getCorrectAnswer();
                        check(q.isValidAnswer(key) && q.isCorrect(key));
                    }
                }
            });
            run("S606 200 sequential attempt IDs and all 60 questions covered", () -> {
                check(attempts.size() == 200);
                Set<String> covered = new HashSet<>();
                for (int i = 0; i < attempts.size(); i++) {
                    Attempt attempt = attempts.get(i);
                    check(attempt.getId().equals(String.format(Locale.ROOT, "A%06d", i + 1)));
                    covered.add(attempt.getQuestionId());
                }
                check(covered.equals(questions.keySet()));
            });
            run("S607 fixed UTC timestamps and durations 5-60 seconds", () -> {
                for (int i = 0; i < attempts.size(); i++) {
                    Attempt attempt = attempts.get(i);
                    check(attempt.getAnsweredAt().equals(DemoDataGenerator.START.plusSeconds(i * 120L)));
                    check(attempt.getDurationSeconds() >= 5 && attempt.getDurationSeconds() <= 60);
                }
            });
            run("S608 all answers and metadata agree with source questions", () -> {
                for (Attempt attempt : attempts) {
                    Question q = questions.get(attempt.getQuestionId());
                    check(q != null && q.getTopic().equals(attempt.getTopic()) && q.getDifficulty() == attempt.getDifficulty());
                    check(q.isValidAnswer(attempt.getSubmittedAnswer())
                            && q.isCorrect(attempt.getSubmittedAnswer()) == attempt.isCorrect());
                }
            });
            run("S609 total 136/200 correct = 68 percent", () -> {
                AnalyticsService.Summary total = analytics.summarize(attempts);
                check(total.attempts() == 200 && total.correct() == 136 && total.attempts() - total.correct() == 64);
                check(total.accuracyPercent().orElseThrow() == 68.0);
            });
            run("S610 exact distribution by six topics", () -> {
                long[] total = {40, 40, 30, 30, 30, 30};
                long[] correct = {38, 34, 24, 18, 15, 7};
                var stats = analytics.topicStats(attempts);
                for (int i = 0; i < TOPICS.size(); i++) {
                    var s = stats.get(TOPICS.get(i));
                    check(s.attempts() == total[i] && s.correct() == correct[i]);
                }
            });
            run("S611 weakest topic EXCEPTION_IO", () -> check(analytics.weakestTopics(attempts).equals(List.of("EXCEPTION_IO"))));
            run("S612 deterministic top 3 and correct retry recommendation update", () -> {
                List<AnalyticsService.ReviewItem> ranking = analytics.recommend(questions, attempts, 3);
                check(ids(ranking).equals(List.of("Q051", "Q054", "Q056")));
                check(ranking.stream().allMatch(item -> item.wrongCount() == 3));
                Question q = questions.get("Q051");
                List<Attempt> updated = new ArrayList<>(attempts);
                updated.add(new Attempt("A000201", q.getId(), q.getTopic(), q.getDifficulty(), "2", true,
                        DemoDataGenerator.START.plusSeconds(200L * 120), 5));
                check(q.isCorrect("2") && ids(analytics.recommend(questions, updated, 3)).equals(List.of("Q054", "Q056", "Q059")));
                check(updated.stream().filter(a -> a.getQuestionId().equals("Q051") && !a.isCorrect()).count() == 3);
            });
            run("S613 two generator executions byte-identical to published seed", () -> {
                Path first = temp.resolve("first.tsv"), second = temp.resolve("second.tsv");
                DemoDataGenerator.write(QUESTIONS, first);
                DemoDataGenerator.write(QUESTIONS, second);
                check(Arrays.equals(originalDemo, Files.readAllBytes(first)));
                check(Files.mismatch(first, second) == -1);
            });
            run("S614 generator rejects existing output and preserves seed bytes", () -> {
                Path first = temp.resolve("first.tsv");
                try { DemoDataGenerator.write(QUESTIONS, first); throw new AssertionError("existing output overwritten"); }
                catch (FileAlreadyExistsException expected) { /* expected */ }
                check(Arrays.equals(originalDemo, Files.readAllBytes(first)));
                check(Arrays.equals(originalQuestions, Files.readAllBytes(QUESTIONS)));
                check(Arrays.equals(originalDemo, Files.readAllBytes(DEMO)));
            });
            run("S615 LIVE empty history and independent DEMO restart", () -> {
                FileRepository live = new FileRepository(temp.resolve("live"));
                live.initialize(QUESTIONS, null);
                check(live.loadQuestions().size() == 60 && live.loadAttempts(live.loadQuestions()).isEmpty());
                // 새 저장소 객체로 재실행을 모사한다. seed가 없어도 기존 유효 데이터를 복원한다.
                FileRepository restarted = new FileRepository(temp.resolve("demo"));
                restarted.initialize(null, null);
                check(restarted.loadAttempts(restarted.loadQuestions()).size() == 200);
                check(Arrays.equals(originalQuestions, Files.readAllBytes(QUESTIONS)));
                check(Arrays.equals(originalDemo, Files.readAllBytes(DEMO)));
            });
            System.out.printf("Stage 06 data tests: %d passed, 0 failed%n", passed);
        } finally { deleteTree(temp); }
    }
}
