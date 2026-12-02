import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** 외부 라이브러리 없이 Stage 02 도메인 계약을 검증하는 테스트 실행기. */
public final class DomainTest {
    private static int passed;
    private static int failed;
    private static final Instant TIME = Instant.parse("2026-12-01T00:00:00Z");
    private static final List<String> OPTIONS = List.of("Animal", "Dog", "Both", "Error");

    private static MultipleChoiceQuestion mcq() {
        return new MultipleChoiceQuestion("Q031", "INHERIT", 2, "실행 결과?", "다형성", "자체 제작", true, OPTIONS, 2);
    }
    private static ShortAnswerQuestion shortQuestion() {
        return new ShortAnswerQuestion("Q032", "INHERIT", 2, "실행 결과?", "다형성", "자체 제작", true, "Dog");
    }
    private static Attempt attempt(String id, String qid, String topic, int difficulty, String answer, Instant time, long duration) {
        return new Attempt(id, qid, topic, difficulty, answer, true, time, duration);
    }
    private static void check(boolean value) {
        if (!value) throw new AssertionError("unexpected result");
    }
    private static void reject(Runnable action) {
        try { action.run(); } catch (IllegalArgumentException expected) { return; }
        throw new AssertionError("expected IllegalArgumentException");
    }
    private static void run(String name, Runnable action) {
        try {
            action.run();
            passed++;
            System.out.println("PASS " + name);
        } catch (RuntimeException | AssertionError error) {
            failed++;
            System.out.println("FAIL " + name + ": " + error);
        }
    }

    public static void main(String[] args) {
        run("D01 valid MCQ fields", () -> {
            var q = mcq();
            check(q.getId().equals("Q031") && q.getTopic().equals("INHERIT") && q.getDifficulty() == 2
                    && q.getContent().equals("실행 결과?") && q.getCorrectIndex() == 2 && q.isActive());
        });
        run("D02 invalid question IDs", () -> {
            for (String id : Arrays.asList(null, "", "A001", "Q000", "Q-1", "Q999999999999999999999999"))
                reject(() -> new ShortAnswerQuestion(id, "OOP", 1, "q", "e", "s", true, "a"));
        });
        run("D03 topic vocabulary", () -> {
            for (String topic : List.of("BASIC", "LOOP", "OOP", "INHERIT", "COLLECTION", "EXCEPTION_IO"))
                check(new ShortAnswerQuestion("Q001", topic, 1, "q", "e", "s", true, "a").getTopic().equals(topic));
            reject(() -> new ShortAnswerQuestion("Q001", "OTHER", 1, "q", "e", "s", true, "a"));
            reject(() -> new ShortAnswerQuestion("Q001", null, 1, "q", "e", "s", true, "a"));
        });
        run("D04 difficulty boundaries", () -> {
            for (int d : new int[] {1, 2, 3})
                check(new ShortAnswerQuestion("Q001", "OOP", d, "q", "e", "s", true, "a").getDifficulty() == d);
            for (int d : new int[] {0, 4})
                reject(() -> new ShortAnswerQuestion("Q001", "OOP", d, "q", "e", "s", true, "a"));
        });
        run("D05 text validation and LF normalization", () -> {
            reject(() -> new ShortAnswerQuestion("Q001", "OOP", 1, " ", "e", "s", true, "a"));
            reject(() -> new ShortAnswerQuestion("Q001", "OOP", 1, "q", "e\tbad", "s", true, "a"));
            reject(() -> new ShortAnswerQuestion("Q001", "OOP", 1, "q", "e", null, true, "a"));
            check(new ShortAnswerQuestion("Q001", "OOP", 1, "한글\r\n코드\r끝", "e", "s", true, "a")
                    .getContent().equals("한글\n코드\n끝"));
        });
        run("D06 invalid option list", () -> {
            for (List<String> options : Arrays.asList(null, List.of("a"), List.of("a", "b", "c", "d", "e"),
                    List.of("a", "b", "c", " "), Arrays.asList("a", "b", "c", null), List.of("a", "b", "c", "d\t")))
                reject(() -> new MultipleChoiceQuestion("Q001", "OOP", 1, "q", "e", "s", true, options, 1));
        });
        run("D07 invalid correct index", () -> {
            for (int n : new int[] {0, 5})
                reject(() -> new MultipleChoiceQuestion("Q001", "OOP", 1, "q", "e", "s", true, OPTIONS, n));
        });
        run("D08 MCQ correct and valid incorrect", () -> {
            var q = mcq();
            check(q.isValidAnswer("2") && q.isCorrect("2") && q.isCorrect(" 2 "));
            check(q.isValidAnswer("1") && !q.isCorrect("1"));
        });
        run("D09 MCQ malformed answers", () -> {
            for (String s : Arrays.asList(null, "", " ", "0", "5", "02", "a", "2\t"))
                check(!mcq().isValidAnswer(s) && !mcq().isCorrect(s));
        });
        run("D10 immutable options", () -> {
            var options = new ArrayList<>(OPTIONS);
            var q = new MultipleChoiceQuestion("Q001", "OOP", 1, "q", "e", "s", true, options, 2);
            options.set(1, "Changed");
            check(q.getOptions().get(1).equals("Dog"));
            try { q.getOptions().set(1, "Changed again"); }
            catch (UnsupportedOperationException expected) { return; }
            throw new AssertionError("options list is mutable");
        });
        run("D11 short answer whitespace and case", () -> {
            var q = shortQuestion();
            check(q.isValidAnswer(" Dog ") && q.isCorrect(" Dog "));
            check(q.isValidAnswer("dog") && !q.isCorrect("dog"));
        });
        run("D12 short answer invalid input", () -> {
            for (String s : Arrays.asList(null, "", " ", "Dog\t")) {
                check(!shortQuestion().isValidAnswer(s) && !shortQuestion().isCorrect(s));
                reject(() -> new ShortAnswerQuestion("Q001", "OOP", 1, "q", "e", "s", true, s));
            }
        });
        run("D13 polymorphic grading", () -> {
            List<Question> questions = List.of(mcq(), shortQuestion());
            check(questions.get(0).isCorrect("2") && questions.get(1).isCorrect("Dog"));
        });
        run("D14 MCQ copy-on-write", () -> {
            var original = mcq();
            Question inactive = original.deactivate();
            Question edited = inactive.editMetadata("새 해설", "새 출처");
            check(original.isActive() && !inactive.isActive() && !edited.isActive());
            check(original != inactive && inactive != edited && edited.getId().equals(original.getId()));
            check(edited.getExplanation().equals("새 해설") && edited.getSource().equals("새 출처") && edited.isCorrect("2"));
            check(original.getExplanation().equals("다형성"));
        });
        run("D15 SHORT copy-on-write", () -> {
            var original = shortQuestion();
            Question edited = original.editMetadata("새 해설", "새 출처");
            Question inactive = edited.deactivate();
            check(original.isActive() && edited.isActive() && !inactive.isActive() && inactive.isCorrect("Dog"));
            check(inactive.getId().equals(original.getId()) && original.getSource().equals("자체 제작"));
            reject(() -> original.editMetadata("", "s"));
        });
        run("D16 Attempt snapshot and zero duration", () -> {
            var a = attempt("A000001", "Q031", "INHERIT", 2, " 2 ", TIME, 0);
            check(a.getId().equals("A000001") && a.getQuestionId().equals("Q031") && a.isCorrect());
            check(a.getTopic().equals("INHERIT") && a.getDifficulty() == 2 && a.getAnsweredAt().equals(TIME)
                    && a.getDurationSeconds() == 0 && a.getSubmittedAnswer().equals(" 2 "));
        });
        run("D17 Attempt ID and metadata validation", () -> {
            reject(() -> attempt("Q000001", "Q031", "INHERIT", 2, "2", TIME, 1));
            reject(() -> attempt("A000001", "Q000", "INHERIT", 2, "2", TIME, 1));
            reject(() -> attempt("A000001", "Q031", "UNKNOWN", 2, "2", TIME, 1));
            reject(() -> attempt("A000001", "Q031", "INHERIT", 4, "2", TIME, 1));
        });
        run("D18 Attempt answer/time validation", () -> {
            reject(() -> attempt("A000001", "Q031", "INHERIT", 2, "", TIME, 1));
            reject(() -> attempt("A000001", "Q031", "INHERIT", 2, "2\t", TIME, 1));
            reject(() -> attempt("A000001", "Q031", "INHERIT", 2, "2", null, 1));
            reject(() -> attempt("A000001", "Q031", "INHERIT", 2, "2", TIME, -1));
        });
        System.out.printf("Domain tests: %d passed, %d failed%n", passed, failed);
        if (failed > 0) System.exit(1);
    }
}
