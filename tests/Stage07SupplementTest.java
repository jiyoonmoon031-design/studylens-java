import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.HashSet;

/** Stage 07: checks exact acceptance conditions that earlier tests only partially exercised. */
public final class Stage07SupplementTest {
    private static int passed;
    private static void check(boolean value) { if (!value) throw new AssertionError("Acceptance condition failed"); }
    private static void rejected(Checked action) throws Exception {
        try { action.run(); } catch (IllegalArgumentException | IllegalStateException expected) { return; }
        throw new AssertionError("Expected rejection");
    }
    @FunctionalInterface private interface Checked { void run() throws Exception; }
    private static void test(String id, Checked action) throws Exception {
        action.run(); passed++; System.out.println("PASS " + id);
    }
    public static void main(String[] args) throws Exception {
        Path root = Files.createTempDirectory("studylens-s07-");
        try {
            Path seed = Path.of("data", "questions.tsv");
            FileRepository repo = new FileRepository(root.resolve("case"));
            repo.initialize(seed, null);
            QuizService service = new QuizService(repo); service.load();
            AnalyticsService analytics = new AnalyticsService();
            test("A701 TC10 five unique active questions", () -> {
                for (String topic : List.of("BASIC", "LOOP", "OOP", "INHERIT", "COLLECTION", "EXCEPTION_IO")) {
                    List<Question> selected = service.selectQuestions(topic, 5);
                    Set<String> ids = new HashSet<>();
                    check(selected.size() == 5);
                    for (Question q : selected) { check(q.isActive() && q.getTopic().equals(topic)); ids.add(q.getId()); }
                    check(ids.size() == 5);
                }
            });
            test("A702 TC06-07 and TC11-13 actual grading and historical counts", () -> {
                Question q = service.getQuestionsSnapshot().get("Q001");
                check(q instanceof MultipleChoiceQuestion && ((MultipleChoiceQuestion) q).getCorrectIndex() == 2);
                check(!service.submitAnswer("Q001", "1", 0).isCorrect());
                check(!service.submitAnswer("Q001", "1", 0).isCorrect());
                check(service.getUnresolved().size() == 1);
                check(analytics.recommend(service.getQuestionsSnapshot(), service.getAttemptsSnapshot(), 3).get(0).wrongCount() == 2);
                check(service.submitAnswer("Q001", "2", 0).isCorrect());
                check(service.getUnresolved().isEmpty());
                check(service.getAttemptsSnapshot().stream().filter(a -> !a.isCorrect()).count() == 2);
                check(!service.submitAnswer("Q001", "1", 0).isCorrect());
                check(analytics.recommend(service.getQuestionsSnapshot(), service.getAttemptsSnapshot(), 3).get(0).wrongCount() == 3);
                check(repo.loadAttempts(repo.loadQuestions()).size() == 4);
            });
            test("A703 TC28 missing IDs cannot change state", () -> {
                byte[] q = Files.readAllBytes(repo.getDataDir().resolve("questions.tsv"));
                byte[] a = Files.readAllBytes(repo.getDataDir().resolve("attempts.tsv"));
                check(service.search("Q999999", null, null, null, true).isEmpty());
                rejected(() -> service.remove("Q999999"));
                rejected(() -> service.edit("Q999999", service.getQuestionsSnapshot().get("Q001")));
                rejected(() -> service.submitAnswer("Q999999", "2", 0));
                check(java.util.Arrays.equals(q, Files.readAllBytes(repo.getDataDir().resolve("questions.tsv"))));
                check(java.util.Arrays.equals(a, Files.readAllBytes(repo.getDataDir().resolve("attempts.tsv"))));
            });
            test("A704 TC29 invalid answer and difficulty create no record", () -> {
                int n = service.getAttemptsSnapshot().size();
                for (String a : List.of("", " ", "0", "5")) rejected(() -> service.submitAnswer("Q001", a, 0));
                for (int d : new int[]{0, 4}) rejected(() -> new ShortAnswerQuestion("Q999", "BASIC", d, "Q", "E", "S", true, "A"));
                rejected(() -> new ShortAnswerQuestion("Q999", "BASIC", 1, "", "E", "S", true, "A"));
                check(service.getAttemptsSnapshot().size() == n);
                check(repo.loadAttempts(repo.loadQuestions()).size() == n);
            });
            test("A705 TC30 zero and excess count, no active candidates", () -> {
                rejected(() -> service.selectQuestions("BASIC", 0));
                rejected(() -> service.selectQuestions("BASIC", 11));
                for (Question q : service.getQuestionsSnapshot().values()) if (q.getTopic().equals("BASIC")) service.remove(q.getId());
                int n = service.getAttemptsSnapshot().size();
                rejected(() -> service.selectQuestions("BASIC", 1));
                check(service.getAttemptsSnapshot().size() == n);
            });
            test("A706 TC02 short answer storage blank option columns", () -> {
                String id = service.nextQuestionId();
                service.addQuestion(new ShortAnswerQuestion(id, "OOP", 1, "Stage07 test", "Explanation", "Fixture", true, "Dog"));
                Map<String,Question> loaded = repo.loadQuestions();
                check(loaded.size() == 61 && loaded.get(id) instanceof ShortAnswerQuestion);
                String row = Files.readAllLines(repo.getDataDir().resolve("questions.tsv")).stream().filter(s -> s.startsWith(id + "\t")).findFirst().orElseThrow();
                String[] cols = row.split("\t", -1);
                check(cols.length == 13 && cols[5].isEmpty() && cols[6].isEmpty() && cols[7].isEmpty() && cols[8].isEmpty());
            });
            System.out.printf("Stage 07 supplemental: %d passed, 0 failed%n", passed);
        } finally {
            try (var stream = Files.walk(root)) {
                for (Path path : stream.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(path);
            } catch (IOException e) { System.err.println("Temporary fixture cleanup: " + e.getMessage()); throw e; }
        }
    }
}
