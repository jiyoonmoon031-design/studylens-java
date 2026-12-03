import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Collections;
import java.util.Locale;

/** 순수 분석 알고리즘 테스트. 외부 파일이나 실제 사용자 데이터에 접근하지 않는다. */
public final class Stage05Test {
    private static final AnalyticsService SERVICE = new AnalyticsService();
    private static final Instant BASE = Instant.parse("2026-11-01T13:00:00Z");
    private static final List<String> TOPICS = List.of("BASIC", "LOOP", "OOP", "INHERIT", "COLLECTION", "EXCEPTION_IO");
    private static int passed;
    private static int failed;
    private static int nextId;

    private static void test(String name, Runnable action) {
        try {
            nextId = 0;
            action.run();
            System.out.println("PASS " + name);
            passed++;
        } catch (RuntimeException | AssertionError error) {
            failed++;
            System.err.println("FAIL " + name + ": " + error);
        }
    }
    private static void check(boolean condition) {
        if (!condition) throw new AssertionError("unexpected result");
    }
    private static Question question(String id, String topic, boolean active) {
        return new ShortAnswerQuestion(id, topic, 1, "Java question", "Explanation", "Fixture", active, "yes");
    }
    private static Attempt attempt(String id, String topic, boolean correct, int minute) {
        return new Attempt(String.format(Locale.ROOT, "A%06d", ++nextId), id, topic, 1,
                correct ? "yes" : "no", correct, BASE.plusSeconds(60L * minute), 1);
    }
    private static List<Attempt> counts(String id, String topic, int total, int correct) {
        List<Attempt> result = new ArrayList<>();
        for (int i = 0; i < total; i++) result.add(attempt(id, topic, i < correct, i));
        return result;
    }
    private static List<String> ids(List<AnalyticsService.ReviewItem> items) {
        return items.stream().map(AnalyticsService.ReviewItem::questionId).toList();
    }
    private static Map<String, Question> fixtureQuestions() {
        Map<String, Question> result = new HashMap<>();
        result.put("Q051", question("Q051", "EXCEPTION_IO", true));
        result.put("Q041", question("Q041", "COLLECTION", true));
        result.put("Q052", question("Q052", "EXCEPTION_IO", true));
        result.put("Q031", question("Q031", "INHERIT", true));
        result.put("Q053", question("Q053", "EXCEPTION_IO", false));
        return result;
    }
    private static List<Attempt> fixtureAttempts() {
        List<Attempt> a = new ArrayList<>();
        for (int i : new int[] {1, 3, 6}) a.add(attempt("Q051", "EXCEPTION_IO", false, i));
        for (int i : new int[] {2, 8}) a.add(attempt("Q041", "COLLECTION", false, i));
        for (int i : new int[] {1, 5}) a.add(attempt("Q052", "EXCEPTION_IO", false, i));
        for (int i = 0; i < 4; i++) a.add(attempt("Q031", "INHERIT", false, i));
        a.add(attempt("Q031", "INHERIT", true, 4));
        for (int i = 5; i <= 9; i++) a.add(attempt("Q053", "EXCEPTION_IO", false, i));
        return a;
    }
    public static void main(String[] args) {
        test("S501 empty history N/A", () -> {
            AnalyticsService.Summary s = SERVICE.summarize(List.of());
            check(s.attempts() == 0 && s.correct() == 0 && s.accuracyPercent().isEmpty());
            check(SERVICE.weakestTopics(List.of()).isEmpty());
        });
        test("S502 overall 7 of 10 = 70 percent", () -> {
            AnalyticsService.Summary s = SERVICE.summarize(counts("Q001", "BASIC", 10, 7));
            check(s.attempts() == 10 && s.correct() == 7 && s.accuracyPercent().orElseThrow() == 70.0);
        });
        test("S503 all six topics in fixed order; unattempted N/A", () -> {
            Map<String, AnalyticsService.Summary> map = SERVICE.topicStats(counts("Q001", "BASIC", 4, 2));
            check(new ArrayList<>(map.keySet()).equals(TOPICS));
            check(map.get("BASIC").accuracyPercent().orElseThrow() == 50.0);
            check(map.get("OOP").accuracyPercent().isEmpty());
            check(SERVICE.weakestTopics(counts("Q001", "BASIC", 4, 2)).equals(List.of("BASIC")));
        });
        test("S504 exact ties across unequal counts", () -> {
            List<Attempt> a = counts("Q001", "BASIC", 2, 1);
            a.addAll(counts("Q002", "LOOP", 6, 3));
            a.addAll(counts("Q003", "OOP", 3, 2));
            check(SERVICE.weakestTopics(a).equals(List.of("BASIC", "LOOP")));
        });
        test("S505 before rounding not display-rate comparison", () -> {
            List<Attempt> a = counts("Q001", "BASIC", 200, 1);
            a.addAll(counts("Q002", "LOOP", 201, 1));
            Map<String, AnalyticsService.Summary> s = SERVICE.topicStats(a);
            check(String.format(Locale.ROOT, "%.1f", s.get("BASIC").accuracyPercent().orElseThrow())
                    .equals(String.format(Locale.ROOT, "%.1f", s.get("LOOP").accuracyPercent().orElseThrow())));
            check(SERVICE.weakestTopics(a).equals(List.of("LOOP")));
        });
        test("S506 zero percent distinct from no attempts", () -> {
            List<Attempt> a = counts("Q001", "BASIC", 2, 0);
            a.addAll(counts("Q002", "LOOP", 1, 1));
            check(SERVICE.topicStats(a).get("BASIC").accuracyPercent().orElseThrow() == 0);
            check(SERVICE.weakestTopics(a).equals(List.of("BASIC")));
        });
        test("S507 synthetic count fixture 136/200 (not Stage 06 data)", () -> {
            List<Attempt> a = new ArrayList<>();
            int[] totals = {40, 40, 30, 30, 30, 30};
            int[] correct = {38, 34, 24, 18, 15, 7};
            for (int i = 0; i < TOPICS.size(); i++) a.addAll(counts("Q00" + (i+1), TOPICS.get(i), totals[i], correct[i]));
            AnalyticsService.Summary s = SERVICE.summarize(a);
            check(s.attempts() == 200 && s.correct() == 136 && s.accuracyPercent().orElseThrow() == 68.0);
            check(SERVICE.weakestTopics(a).equals(List.of("EXCEPTION_IO")));
        });
        test("S508 TC18 ranking and explanation fields", () -> {
            List<AnalyticsService.ReviewItem> items = SERVICE.recommend(fixtureQuestions(), fixtureAttempts(), 3);
            check(ids(items).equals(List.of("Q051", "Q041", "Q052")));
            check(items.get(0).wrongCount() == 3 && items.get(0).latestWrongAt().equals(BASE.plusSeconds(360)));
        });
        test("S509 history of inactive and resolved questions retained in stats", () -> {
            List<Attempt> a = fixtureAttempts();
            check(SERVICE.summarize(a).attempts() == a.size());
            check(SERVICE.topicStats(a).get("EXCEPTION_IO").attempts() == 10);
            check(!ids(SERVICE.recommend(fixtureQuestions(), a, 3)).contains("Q053"));
        });
        test("S510 retry success removes candidate and keeps old wrong counts", () -> {
            List<Attempt> a = fixtureAttempts();
            a.add(attempt("Q051", "EXCEPTION_IO", true, 10));
            check(ids(SERVICE.recommend(fixtureQuestions(), a, 3)).equals(List.of("Q041", "Q052")));
            check(a.stream().filter(x -> x.getQuestionId().equals("Q051") && !x.isCorrect()).count() == 3);
            a.add(attempt("Q051", "EXCEPTION_IO", false, 11));
            check(SERVICE.recommend(fixtureQuestions(), a, 3).get(0).wrongCount() == 4);
        });
        test("S511 latest timestamp not list insertion order", () -> {
            List<Attempt> a = fixtureAttempts();
            List<String> expected = ids(SERVICE.recommend(fixtureQuestions(), a, 3));
            Collections.reverse(a);
            check(ids(SERVICE.recommend(fixtureQuestions(), a, 3)).equals(expected));
        });
        test("S512 equal timestamp chooses numeric attempt ID", () -> {
            Map<String, Question> q = Map.of("Q001", question("Q001", "BASIC", true));
            Attempt old = new Attempt("A9", "Q001", "BASIC", 1, "no", false, BASE, 0);
            Attempt newer = new Attempt("A10", "Q001", "BASIC", 1, "yes", true, BASE, 0);
            check(SERVICE.recommend(q, List.of(newer, old), 3).isEmpty());
        });
        test("S513 full ties numeric question ID order", () -> {
            Map<String, Question> q = Map.of("Q1000", question("Q1000", "BASIC", true), "Q999", question("Q999", "BASIC", true));
            check(ids(SERVICE.recommend(q, List.of(attempt("Q1000", "BASIC", false, 1), attempt("Q999", "BASIC", false, 1)), 3))
                    .equals(List.of("Q999", "Q1000")));
        });
        test("S514 empty, all-correct and unattempted candidates", () -> {
            Map<String, Question> q = Map.of("Q001", question("Q001", "BASIC", true));
            check(SERVICE.recommend(q, List.of(), 3).isEmpty());
            check(SERVICE.recommend(q, List.of(attempt("Q001", "BASIC", true, 1)), 3).isEmpty());
        });
        test("S515 limit zero, one, max three and negative", () -> {
            Map<String, Question> q = fixtureQuestions();
            List<Attempt> a = fixtureAttempts();
            q.put("Q054", question("Q054", "EXCEPTION_IO", true));
            a.add(attempt("Q054", "EXCEPTION_IO", false, 12));
            check(SERVICE.recommend(q, a, 0).isEmpty());
            check(SERVICE.recommend(q, a, 1).size() == 1);
            check(SERVICE.recommend(q, a, 99).size() == 3);
            try { SERVICE.recommend(q, a, -1); }
            catch (IllegalArgumentException expected) { return; }
            throw new AssertionError("negative limit accepted");
        });
        test("S516 immutable outputs and unmodified inputs", () -> {
            List<Attempt> a = fixtureAttempts();
            Map<String, Question> q = fixtureQuestions();
            List<Attempt> before = List.copyOf(a);
            Map<String, Question> qb = Map.copyOf(q);
            List<AnalyticsService.ReviewItem> items = SERVICE.recommend(q, a, 3);
            check(a.equals(before) && q.equals(qb));
            try { items.clear(); throw new AssertionError("mutable list"); }
            catch (UnsupportedOperationException expected) { /* expected */ }
            try { SERVICE.topicStats(a).clear(); throw new AssertionError("mutable map"); }
            catch (UnsupportedOperationException expected) { /* expected */ }
            try { SERVICE.weakestTopics(a).clear(); throw new AssertionError("mutable weakest"); }
            catch (UnsupportedOperationException expected) { /* expected */ }
        });
        System.out.printf(Locale.ROOT, "Stage 05 tests: %d passed, %d failed%n", passed, failed);
        if (failed != 0) System.exit(1);
    }
}
