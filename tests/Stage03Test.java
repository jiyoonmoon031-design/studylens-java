import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 외부 파일을 건드리지 않고 Stage 03 서비스와 콘솔 흐름을 검증한다. */
public final class Stage03Test {
    @FunctionalInterface
    private interface CheckedAction {
        void run() throws Exception;
    }

    private static final class TemporaryRepository extends FileRepository {
        private Map<String, Question> storedQuestions = new HashMap<>();
        private List<Attempt> storedAttempts = new ArrayList<>();
        private boolean failQuestionSave;
        private boolean failAttemptSave;
        private boolean failAttemptLoad;

        TemporaryRepository(Path directory) {
            super(directory);
        }

        void seedQuestions(Question... questions) {
            storedQuestions = new HashMap<>();
            for (Question question : questions) storedQuestions.put(question.getId(), question);
        }

        void seedAttempts(Attempt... attempts) {
            storedAttempts = new ArrayList<>(List.of(attempts));
        }

        @Override
        public Map<String, Question> loadQuestions() {
            return new HashMap<>(storedQuestions);
        }

        @Override
        public List<Attempt> loadAttempts(Map<String, Question> questions) throws IOException {
            if (failAttemptLoad) throw new IOException("simulated attempt load failure");
            return new ArrayList<>(storedAttempts);
        }

        @Override
        public void saveQuestions(Map<String, Question> questions) throws IOException {
            if (failQuestionSave) throw new IOException("simulated question save failure");
            storedQuestions = new HashMap<>(questions);
        }

        @Override
        public void saveAttempts(List<Attempt> attempts) throws IOException {
            if (failAttemptSave) throw new IOException("simulated attempt save failure");
            storedAttempts = new ArrayList<>(attempts);
        }
    }

    private static final List<Path> TEMPORARY_DIRECTORIES = new ArrayList<>();
    private static final Instant TIME = Instant.parse("2026-12-03T13:00:00Z");
    private static int passed;
    private static int failed;

    private static TemporaryRepository temporaryRepository() throws IOException {
        Path directory = Files.createTempDirectory("studylens-stage03-");
        TEMPORARY_DIRECTORIES.add(directory);
        return new TemporaryRepository(directory);
    }

    private static MultipleChoiceQuestion mcq(String id, String topic, boolean active) {
        return new MultipleChoiceQuestion(id, topic, 2, "Which output? " + id,
                "Polymorphic dispatch", "Self-authored", active,
                List.of("Animal", "Dog", "Both", "Error"), 2);
    }

    private static ShortAnswerQuestion shortQuestion(String id, String topic, boolean active) {
        return new ShortAnswerQuestion(id, topic, 1, "What keyword? " + id,
                "Java keyword", "Self-authored", active, "extends");
    }

    private static Attempt attempt(String id, Question question, String answer, boolean correct,
                                   Instant answeredAt) {
        return new Attempt(id, question.getId(), question.getTopic(), question.getDifficulty(),
                answer, correct, answeredAt, 10);
    }

    private static QuizService loadedService(TemporaryRepository repository) throws IOException {
        QuizService service = new QuizService(repository);
        service.load();
        return service;
    }

    private static void check(boolean condition) {
        if (!condition) throw new AssertionError("unexpected result");
    }

    private static void reject(Class<? extends Throwable> expected, CheckedAction action) {
        try {
            action.run();
        } catch (Throwable actual) {
            if (expected.isInstance(actual)) return;
            throw new AssertionError("expected " + expected.getSimpleName() + " but got " + actual,
                    actual);
        }
        throw new AssertionError("expected " + expected.getSimpleName());
    }

    private static void run(String name, CheckedAction action) {
        try {
            action.run();
            passed++;
            System.out.println("PASS " + name);
        } catch (Exception | AssertionError error) {
            failed++;
            System.out.println("FAIL " + name + ": " + error);
        }
    }

    private static String runUi(QuizService service, String input) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ScannerWithCharset scanner = new ScannerWithCharset(input);
             PrintStream output = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            new ConsoleUI(scanner.scanner(), service, new AnalyticsService(), output).run();
        }
        return bytes.toString(StandardCharsets.UTF_8);
    }

    /** Scanner가 AutoCloseable이지만 테스트 입력 스트림과 함께 간단히 관리하기 위한 래퍼. */
    private static final class ScannerWithCharset implements AutoCloseable {
        private final java.util.Scanner scanner;

        ScannerWithCharset(String input) {
            scanner = new java.util.Scanner(new ByteArrayInputStream(
                    input.getBytes(StandardCharsets.UTF_8)), StandardCharsets.UTF_8);
        }

        java.util.Scanner scanner() {
            return scanner;
        }

        @Override
        public void close() {
            scanner.close();
        }
    }

    public static void main(String[] args) {
        run("S301 atomic load", () -> {
            TemporaryRepository repository = temporaryRepository();
            Question original = mcq("Q001", "OOP", true);
            repository.seedQuestions(original);
            QuizService service = loadedService(repository);
            check(service.getQuestionsSnapshot().size() == 1);

            repository.seedQuestions(shortQuestion("Q002", "INHERIT", true));
            repository.failAttemptLoad = true;
            reject(IOException.class, service::load);
            check(service.getQuestionsSnapshot().containsKey("Q001")
                    && !service.getQuestionsSnapshot().containsKey("Q002"));
        });

        run("S302 immutable snapshots", () -> {
            TemporaryRepository repository = temporaryRepository();
            repository.seedQuestions(mcq("Q001", "OOP", true));
            QuizService service = loadedService(repository);
            reject(UnsupportedOperationException.class,
                    () -> service.getQuestionsSnapshot().clear());
            reject(UnsupportedOperationException.class,
                    () -> service.getAttemptsSnapshot().add(attempt("A000001",
                            mcq("Q001", "OOP", true), "2", true, TIME)));
        });

        run("S303 monotonic question IDs", () -> {
            TemporaryRepository repository = temporaryRepository();
            repository.seedQuestions(mcq("Q001", "OOP", false),
                    shortQuestion("Q010", "INHERIT", true));
            QuizService service = loadedService(repository);
            check(service.nextQuestionId().equals("Q011"));
            repository.seedQuestions(shortQuestion("Q9223372036854775807", "OOP", true));
            service.load();
            reject(IllegalStateException.class, service::nextQuestionId);
        });

        run("S304 add and duplicate rejection", () -> {
            TemporaryRepository repository = temporaryRepository();
            QuizService service = loadedService(repository);
            MultipleChoiceQuestion question = mcq("Q001", "OOP", true);
            service.addQuestion(question);
            check(service.getQuestionsSnapshot().get("Q001") == question
                    && repository.storedQuestions.containsKey("Q001"));
            reject(IllegalArgumentException.class, () -> service.addQuestion(question));
        });

        run("S305 question save rollback", () -> {
            TemporaryRepository repository = temporaryRepository();
            QuizService service = loadedService(repository);
            repository.failQuestionSave = true;
            reject(IOException.class, () -> service.addQuestion(mcq("Q001", "OOP", true)));
            check(service.getQuestionsSnapshot().isEmpty()
                    && repository.storedQuestions.isEmpty());
        });

        run("S306 filtered ID-ordered search", () -> {
            TemporaryRepository repository = temporaryRepository();
            repository.seedQuestions(mcq("Q010", "OOP", true),
                    mcq("Q002", "OOP", true), shortQuestion("Q003", "INHERIT", false));
            QuizService service = loadedService(repository);
            List<Question> result = service.search(null, "OUTPUT", "OOP", 2, false);
            check(result.size() == 2 && result.get(0).getId().equals("Q002")
                    && result.get(1).getId().equals("Q010"));
            check(service.search("Q003", null, null, null, false).isEmpty());
            check(service.search("Q003", null, null, null, true).size() == 1);
        });

        run("S307 edit unattempted core fields", () -> {
            TemporaryRepository repository = temporaryRepository();
            repository.seedQuestions(mcq("Q001", "OOP", true));
            QuizService service = loadedService(repository);
            Question replacement = new ShortAnswerQuestion("Q001", "INHERIT", 3,
                    "Changed content", "Changed explanation", "Changed source", true, "Dog");
            service.edit("Q001", replacement);
            check(service.getQuestionsSnapshot().get("Q001") == replacement);
            reject(IllegalArgumentException.class,
                    () -> service.edit("Q001", shortQuestion("Q002", "OOP", true)));
        });

        run("S308 attempted question edit protection", () -> {
            TemporaryRepository repository = temporaryRepository();
            MultipleChoiceQuestion question = mcq("Q001", "OOP", true);
            repository.seedQuestions(question);
            repository.seedAttempts(attempt("A000001", question, "1", false, TIME));
            QuizService service = loadedService(repository);
            service.edit("Q001", question.editMetadata("New explanation", "New source"));
            check(service.getQuestionsSnapshot().get("Q001").getSource().equals("New source"));
            reject(IllegalStateException.class, () -> service.edit("Q001",
                    new MultipleChoiceQuestion("Q001", "OOP", 2, "Changed content", "e", "s",
                            true, question.getOptions(), question.getCorrectIndex())));
        });

        run("S309 logical removal and rollback", () -> {
            TemporaryRepository repository = temporaryRepository();
            Question question = mcq("Q001", "OOP", true);
            repository.seedQuestions(question);
            QuizService service = loadedService(repository);
            repository.failQuestionSave = true;
            reject(IOException.class, () -> service.remove("Q001"));
            check(service.getQuestionsSnapshot().get("Q001").isActive());
            repository.failQuestionSave = false;
            service.remove("Q001");
            check(!service.getQuestionsSnapshot().get("Q001").isActive()
                    && service.getQuestionsSnapshot().size() == 1);
        });

        run("S310 random selection constraints", () -> {
            TemporaryRepository repository = temporaryRepository();
            repository.seedQuestions(mcq("Q001", "OOP", true), mcq("Q002", "OOP", true),
                    shortQuestion("Q003", "INHERIT", true), mcq("Q004", "OOP", false));
            QuizService service = loadedService(repository);
            List<Question> selected = service.selectQuestions("OOP", 2);
            Set<String> ids = new HashSet<>();
            for (Question question : selected) {
                check(question.isActive() && question.getTopic().equals("OOP"));
                ids.add(question.getId());
            }
            check(ids.size() == 2);
            reject(IllegalArgumentException.class, () -> service.selectQuestions("OOP", 3));
            reject(IllegalArgumentException.class, () -> service.selectQuestions(null, 0));
        });

        run("S311 polymorphic submission and attempt IDs", () -> {
            TemporaryRepository repository = temporaryRepository();
            Question first = mcq("Q001", "OOP", true);
            Question second = shortQuestion("Q002", "INHERIT", true);
            repository.seedQuestions(first, second);
            QuizService service = loadedService(repository);
            Attempt correct = service.submitAnswer("Q001", " 2 ", 0);
            Attempt wrong = service.submitAnswer("Q002", "Extends", 4);
            check(correct.getId().equals("A000001") && correct.isCorrect());
            check(wrong.getId().equals("A000002") && !wrong.isCorrect());
            check(service.getAttemptsSnapshot().size() == 2);
        });

        run("S312 invalid submissions create no attempt", () -> {
            TemporaryRepository repository = temporaryRepository();
            repository.seedQuestions(mcq("Q001", "OOP", true), mcq("Q002", "OOP", false));
            QuizService service = loadedService(repository);
            reject(IllegalArgumentException.class,
                    () -> service.submitAnswer("Q001", "5", 1));
            reject(IllegalArgumentException.class,
                    () -> service.submitAnswer("Q001", "2", -1));
            reject(IllegalStateException.class,
                    () -> service.submitAnswer("Q002", "2", 1));
            reject(IllegalArgumentException.class,
                    () -> service.submitAnswer("Q999", "2", 1));
            check(service.getAttemptsSnapshot().isEmpty());
        });

        run("S313 attempt save rollback", () -> {
            TemporaryRepository repository = temporaryRepository();
            repository.seedQuestions(mcq("Q001", "OOP", true));
            QuizService service = loadedService(repository);
            repository.failAttemptSave = true;
            reject(IOException.class, () -> service.submitAnswer("Q001", "2", 1));
            check(service.getAttemptsSnapshot().isEmpty()
                    && repository.storedAttempts.isEmpty());
        });

        run("S314 unresolved latest-attempt rules", () -> {
            TemporaryRepository repository = temporaryRepository();
            Question first = mcq("Q010", "OOP", true);
            Question second = mcq("Q002", "OOP", true);
            Question inactive = mcq("Q003", "OOP", false);
            repository.seedQuestions(first, second, inactive);
            repository.seedAttempts(
                    attempt("A000001", first, "2", true, TIME),
                    attempt("A000002", first, "1", false, TIME.plusSeconds(1)),
                    attempt("A000003", second, "1", false, TIME.plusSeconds(2)),
                    attempt("A000004", second, "2", true, TIME.plusSeconds(2)),
                    attempt("A000005", inactive, "1", false, TIME.plusSeconds(3)));
            QuizService service = loadedService(repository);
            List<Question> unresolved = service.getUnresolved();
            check(unresolved.size() == 1 && unresolved.get(0).getId().equals("Q010"));
        });

        run("S315 resolve and re-open wrong answer", () -> {
            TemporaryRepository repository = temporaryRepository();
            Question question = mcq("Q001", "OOP", true);
            repository.seedQuestions(question);
            QuizService service = loadedService(repository);
            service.submitAnswer("Q001", "1", 1);
            check(service.getUnresolved().size() == 1);
            service.submitAnswer("Q001", "2", 1);
            check(service.getUnresolved().isEmpty());
            service.submitAnswer("Q001", "1", 1);
            check(service.getUnresolved().size() == 1
                    && service.getAttemptsSnapshot().size() == 3);
        });

        run("S316 console numeric validation and EOF", () -> {
            QuizService service = loadedService(temporaryRepository());
            String output = runUi(service, "abc\n-1\n99\n0\n");
            check(output.contains("0~5 사이의 숫자를 입력하세요.")
                    && output.contains("StudyLens를 종료합니다."));
            String eofOutput = runUi(service, "");
            check(eofOutput.contains("입력이 종료되어 StudyLens를 종료합니다."));
        });

        run("S317 console add and management search", () -> {
            TemporaryRepository repository = temporaryRepository();
            QuizService service = loadedService(repository);
            String input = String.join("\n", "1", "2", "OOP", "1", "What keyword?",
                    "extends", "Inheritance", "Self-authored", "2", "", "What", "", "",
                    "n", "0") + "\n";
            String output = runUi(service, input);
            check(output.contains("등록 완료: Q001") && output.contains("검색 결과: 1개")
                    && output.contains("정답: extends"));
            check(service.getQuestionsSnapshot().size() == 1);
        });

        run("S318 console back cancels without mutation", () -> {
            QuizService service = loadedService(temporaryRepository());
            String output = runUi(service, "1\n:back\n0\n");
            check(output.contains("StudyLens를 종료합니다.")
                    && service.getQuestionsSnapshot().isEmpty());
        });

        System.out.printf("Stage 03 tests: %d passed, %d failed%n", passed, failed);
        System.out.println("Temporary fixture directories: " + TEMPORARY_DIRECTORIES.size()
                + " (runtime/live and runtime/demo untouched)");
        cleanupTemporaryDirectories();
        if (failed > 0) System.exit(1);
    }

    private static void cleanupTemporaryDirectories() {
        for (Path directory : TEMPORARY_DIRECTORIES) {
            try {
                Files.deleteIfExists(directory);
            } catch (IOException error) {
                System.out.println("WARN could not remove temporary directory: " + directory);
            }
        }
    }
}
