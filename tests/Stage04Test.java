import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/** 실제 파일 저장소 테스트. 모든 데이터는 테스트별 시스템 임시 디렉터리에서 관리한다. */
public final class Stage04Test {
    private static final String Q_HEADER = "questionId\ttype\ttopic\tdifficulty\tcontent\toption1\toption2\toption3\toption4\tcorrectAnswer\texplanation\tsource\tactive\n";
    private static final String A_HEADER = "attemptId\tquestionId\ttopic\tdifficulty\tsubmittedAnswer\tcorrect\tansweredAt\tdurationSeconds\n";
    private static final String Q1 = "Q001\tMCQ\tBASIC\t1\tJava 자료형?\tint\tDog\tCar\tCat\t1\t설명\t자체 제작\ttrue\n";
    private static final String Q2 = "Q002\tSHORT\tOOP\t2\t클래스 이름?\t\t\t\t\tDog\t설명\t자체 제작\ttrue\n";
    private static final String A1 = "A000001\tQ001\tBASIC\t1\t2\tfalse\t2026-11-01T00:00:00Z\t12\n";
    private static final Instant TIME = Instant.parse("2026-11-01T00:00:00Z");
    private static int passed;
    private static int failed;

    @FunctionalInterface
    private interface CheckedTest { void run(Fixture fixture) throws Exception; }
    @FunctionalInterface
    private interface CheckedAction { void run() throws Exception; }

    private static final class Fixture implements AutoCloseable {
        final Path root;
        final Path qSeed;
        final Path aSeed;
        final FileRepository repository;
        Fixture() throws IOException {
            root = Files.createTempDirectory("studylens-s04-");
            qSeed = root.resolve("seed-questions.tsv");
            aSeed = root.resolve("seed-attempts.tsv");
            repository = new FileRepository(root.resolve("live"));
            write(qSeed, Q_HEADER + Q1 + Q2);
            write(aSeed, A_HEADER + A1);
        }
        Path questions() { return repository.getDataDir().resolve("questions.tsv"); }
        Path attempts() { return repository.getDataDir().resolve("attempts.tsv"); }
        void initialize() throws IOException { repository.initialize(qSeed, null); }
        @Override public void close() throws IOException {
            try (Stream<Path> paths = Files.walk(root)) {
                for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(path);
            }
        }
    }

    private static void write(Path path, String value) throws IOException {
        Files.writeString(path, value, StandardCharsets.UTF_8);
    }
    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
    private static void expectIOException(CheckedAction action) throws Exception {
        try { action.run(); }
        catch (IOException expected) { return; }
        throw new AssertionError("IOException이 발생해야 합니다.");
    }
    private static void expectIllegal(CheckedAction action) throws Exception {
        try { action.run(); }
        catch (IllegalArgumentException expected) { return; }
        throw new AssertionError("IllegalArgumentException이 발생해야 합니다.");
    }
    private static void unchanged(Path path, byte[] before) throws IOException {
        require(Arrays.equals(before, Files.readAllBytes(path)), "원본 파일 변경: " + path);
    }
    private static void noTemps(Path dir) throws IOException {
        try (Stream<Path> files = Files.list(dir)) {
            require(files.noneMatch(p -> p.getFileName().toString().startsWith(".studylens-")), "임시 파일 잔존");
        }
    }
    private static void test(String name, CheckedTest action) {
        try (Fixture fixture = new Fixture()) {
            action.run(fixture);
            System.out.println("PASS " + name);
            passed++;
        } catch (Exception | AssertionError error) {
            System.err.println("FAIL " + name + ": " + error);
            failed++;
        }
    }
    private static Attempt attempt(String id, String question, String topic, int difficulty,
                                   String answer, boolean correct) {
        return new Attempt(id, question, topic, difficulty, answer, correct, TIME, 0);
    }
    private static Question extra(String text) {
        return new ShortAnswerQuestion("Q003", "OOP", 3, text, "해설", "테스트", true, "Java");
    }

    public static void main(String[] args) {
        test("S401 LIVE initialization and immutable seeds", f -> {
            byte[] q = Files.readAllBytes(f.qSeed);
            byte[] a = Files.readAllBytes(f.aSeed);
            f.initialize();
            Map<String, Question> questions = f.repository.loadQuestions();
            require(questions.size() == 2 && questions.get("Q001") instanceof MultipleChoiceQuestion,
                    "문제 복원");
            require(f.repository.loadAttempts(questions).isEmpty(), "LIVE는 빈 이력");
            unchanged(f.qSeed, q); unchanged(f.aSeed, a);
        });
        test("S402 DEMO isolation and historical restore", f -> {
            f.initialize();
            byte[] live = Files.readAllBytes(f.attempts());
            FileRepository demo = new FileRepository(f.root.resolve("demo"));
            demo.initialize(f.qSeed, f.aSeed);
            List<Attempt> history = demo.loadAttempts(demo.loadQuestions());
            require(history.size() == 1 && !history.get(0).isCorrect(), "DEMO 이력");
            demo.saveAttempts(List.of(history.get(0), attempt("A000002", "Q002", "OOP", 2, "Dog", true)));
            demo.initialize(f.qSeed, f.aSeed);
            require(demo.loadAttempts(demo.loadQuestions()).size() == 2, "재초기화 금지");
            unchanged(f.attempts(), live);
        });
        test("S403 existing runtime does not require seeds", f -> {
            f.initialize();
            Files.delete(f.qSeed); Files.delete(f.aSeed);
            f.repository.initialize(f.qSeed, f.aSeed);
            require(f.repository.loadQuestions().size() == 2, "시드 없이 기존 복원");
        });
        test("S404 missing and header-only question seed fail closed", f -> {
            Files.delete(f.qSeed);
            expectIOException(() -> f.initialize());
            require(Files.notExists(f.repository.getDataDir()), "누락 시 런타임 생성 금지");
            write(f.qSeed, Q_HEADER);
            expectIOException(() -> f.initialize());
            require(Files.notExists(f.repository.getDataDir()), "빈 시드 런타임 생성 금지");
        });
        test("S405 missing and invalid DEMO seed fail closed", f -> {
            Files.delete(f.aSeed);
            expectIOException(() -> f.repository.initialize(f.qSeed, f.aSeed));
            write(f.aSeed, A_HEADER + A1.replace("Q001", "Q999"));
            expectIOException(() -> f.repository.initialize(f.qSeed, f.aSeed));
            require(Files.notExists(f.repository.getDataDir()), "DEMO 초기화 전 검증");
        });
        test("S406 partial initialization preserves bytes", f -> {
            f.initialize();
            Files.delete(f.attempts());
            byte[] q = Files.readAllBytes(f.questions());
            expectIOException(() -> f.initialize());
            unchanged(f.questions(), q);
            require(Files.notExists(f.attempts()), "누락 파일 자동 복구 금지");
        });
        test("S407 UTF-8 newline and backslash round trip", f -> {
            String value = "한글\r\n코드\\n\\경로\r끝";
            String encoded = f.repository.encodeField(value);
            require(!encoded.contains("\n") && !encoded.contains("\r"), "1레코드 1줄");
            require(f.repository.decodeField(encoded).equals("한글\n코드\\n\\경로\n끝"), "escape 왕복");
            f.initialize();
            Map<String, Question> questions = new HashMap<>(f.repository.loadQuestions());
            questions.put("Q003", extra(value));
            f.repository.saveQuestions(questions);
            Question q = f.repository.loadQuestions().get("Q003");
            require(q.getContent().equals("한글\n코드\\n\\경로\n끝"), "파일 왕복");
            require(Files.readAllLines(f.questions()).size() == 4, "행 수 확인");
        });
        test("S408 invalid escape and raw tabs", f -> {
            expectIllegal(() -> f.repository.decodeField("bad\\x"));
            expectIllegal(() -> f.repository.decodeField("bad\\"));
            expectIllegal(() -> f.repository.encodeField("bad\tvalue"));
            expectIllegal(() -> f.repository.decodeField("bad\tvalue"));
        });
        test("S409 CRLF and SHORT blank columns", f -> {
            write(f.qSeed, (Q_HEADER + Q1 + Q2).replace("\n", "\r\n"));
            f.initialize();
            require(((ShortAnswerQuestion) f.repository.loadQuestions().get("Q002")).getCorrectAnswer().equals("Dog"), "SHORT 복원");
            String[] row = Files.readAllLines(f.questions()).get(2).split("\t", -1);
            require(row.length == 13 && row[5].isEmpty() && row[8].isEmpty(), "빈 선지 유지");
        });
        test("S410 corrupt header and invalid UTF-8", f -> {
            write(f.qSeed, "bad\n" + Q1);
            expectIOException(() -> f.initialize());
            Files.write(f.qSeed, new byte[]{(byte) 0xc3, (byte) 0x28});
            expectIOException(() -> f.initialize());
            require(Files.notExists(f.repository.getDataDir()), "손상 시 생성 금지");
        });
        test("S411 malformed question field count/type/option/boolean", f -> {
            for (String row : List.of("bad\n", Q1.replace("MCQ", "OTHER"),
                    Q2.replace("\t\t\t\t\tDog", "\tA\t\t\t\tDog"), Q1.replace("true", "TRUE"),
                    Q1.replace("BASIC\t1", "BASIC\t+1"), Q1.replace("설명", "bad\\x"))) {
                write(f.qSeed, Q_HEADER + row);
                expectIOException(() -> f.initialize());
            }
        });
        test("S412 duplicate problem and attempt IDs", f -> {
            write(f.qSeed, Q_HEADER + Q1 + Q1);
            expectIOException(() -> f.initialize());
            write(f.qSeed, Q_HEADER + Q1 + Q2);
            write(f.aSeed, A_HEADER + A1 + A1);
            expectIOException(() -> f.repository.initialize(f.qSeed, f.aSeed));
        });
        test("S413 attempt reference, topic, grading and time validation", f -> {
            for (String row : List.of(A1.replace("Q001", "Q999"), A1.replace("BASIC", "OOP"),
                    A1.replace("BASIC\t1", "BASIC\t2"), A1.replace("false", "true"),
                    A1.replace("\t2\tfalse", "\t5\tfalse"), A1.replace("00:00:00Z", "00:00:00+09:00"),
                    A1.replace("\t12\n", "\t-1\n"), "bad\n")) {
                write(f.aSeed, A_HEADER + row);
                expectIOException(() -> f.repository.initialize(f.qSeed, f.aSeed));
            }
        });
        test("S414 safe attempt save and fresh repository reload", f -> {
            f.initialize();
            Attempt a = attempt("A000001", "Q001", "BASIC", 1, "1", true);
            f.repository.saveAttempts(List.of(a));
            FileRepository restarted = new FileRepository(f.repository.getDataDir());
            List<Attempt> list = restarted.loadAttempts(restarted.loadQuestions());
            require(list.size() == 1 && list.get(0).isCorrect() && list.get(0).getDurationSeconds() == 0,
                    "재시작 후 이력 일치");
            noTemps(f.repository.getDataDir());
        });
        test("S415 inactive problem preserves attempts", f -> {
            f.repository.initialize(f.qSeed, f.aSeed);
            Map<String, Question> questions = new HashMap<>(f.repository.loadQuestions());
            questions.put("Q001", questions.get("Q001").deactivate());
            f.repository.saveQuestions(questions);
            Map<String, Question> loaded = f.repository.loadQuestions();
            require(!loaded.get("Q001").isActive() && f.repository.loadAttempts(loaded).size() == 1, "과거 이력 보존");
        });
        test("S416 rejected saves preserve both original files", f -> {
            f.repository.initialize(f.qSeed, f.aSeed);
            byte[] q = Files.readAllBytes(f.questions()); byte[] a = Files.readAllBytes(f.attempts());
            expectIOException(() -> f.repository.saveAttempts(List.of(attempt("A000002", "Q001", "BASIC", 1, "2", true))));
            Map<String, Question> changed = new HashMap<>(f.repository.loadQuestions()); changed.remove("Q001");
            expectIOException(() -> f.repository.saveQuestions(changed));
            unchanged(f.questions(), q); unchanged(f.attempts(), a);
        });
        test("S417 corrupt runtime cannot be silently overwritten", f -> {
            f.initialize();
            Map<String, Question> questions = f.repository.loadQuestions();
            write(f.attempts(), "corrupt\n");
            byte[] bad = Files.readAllBytes(f.attempts()); byte[] q = Files.readAllBytes(f.questions());
            expectIOException(() -> f.initialize());
            expectIOException(() -> f.repository.saveQuestions(questions));
            expectIOException(() -> f.repository.saveAttempts(List.of()));
            unchanged(f.attempts(), bad); unchanged(f.questions(), q);
        });
        test("S418 actual UTF-8 write failure preserves original and cleans temp", f -> {
            f.initialize();
            byte[] before = Files.readAllBytes(f.questions());
            Map<String, Question> candidate = new HashMap<>(f.repository.loadQuestions());
            candidate.put("Q003", extra("invalid UTF-16 " + (char) 0xd800));
            expectIOException(() -> f.repository.saveQuestions(candidate));
            unchanged(f.questions(), before); noTemps(f.repository.getDataDir());
        });
        test("S419 directory instead of target rejected", f -> {
            Files.createDirectories(f.questions());
            expectIOException(() -> f.initialize());
            require(Files.isDirectory(f.questions()) && Files.notExists(f.attempts()), "대상 보호");
        });
        test("S420 deterministic row order and map key validation", f -> {
            f.initialize();
            Map<String, Question> questions = new HashMap<>(f.repository.loadQuestions());
            questions.put("Q003", extra("추가 문제"));
            f.repository.saveQuestions(questions);
            byte[] first = Files.readAllBytes(f.questions());
            f.repository.saveQuestions(questions);
            unchanged(f.questions(), first);
            questions.put("Q999", questions.get("Q001"));
            expectIOException(() -> f.repository.saveQuestions(questions));
            unchanged(f.questions(), first);
        });
        if (args.length == 0) {
            test("S421 real service persistence and restart", f -> {
                f.initialize();
                QuizService service = new QuizService(f.repository); service.load();
                service.addQuestion(extra("새 문제"));
                service.submitAnswer("Q003", "Wrong", 3);
                require(service.getUnresolved().size() == 1, "오답 추가");
                QuizService restarted = new QuizService(new FileRepository(f.repository.getDataDir()));
                restarted.load();
                require(restarted.getQuestionsSnapshot().size() == 3 && restarted.getAttemptsSnapshot().size() == 1, "재시작 복원");
                restarted.submitAnswer("Q003", "Java", 0);
                require(restarted.getUnresolved().isEmpty(), "오답 해결");
                restarted.remove("Q003");
                QuizService again = new QuizService(f.repository); again.load();
                require(!again.getQuestionsSnapshot().get("Q003").isActive() && again.getAttemptsSnapshot().size() == 2, "논리 삭제와 이력 복원");
            });
            test("S422 real write failure leaves service memory unchanged", f -> {
                f.initialize();
                QuizService service = new QuizService(f.repository); service.load();
                byte[] before = Files.readAllBytes(f.questions());
                expectIOException(() -> service.addQuestion(extra("bad " + (char) 0xd800)));
                require(service.getQuestionsSnapshot().size() == 2, "저장 실패 시 메모리 유지");
                unchanged(f.questions(), before); noTemps(f.repository.getDataDir());
                byte[] old = Files.readAllBytes(f.attempts());
                expectIOException(() -> service.submitAnswer("Q002", "bad " + (char) 0xd800, 1));
                require(service.getAttemptsSnapshot().isEmpty(), "풀이 저장 실패 시 메모리 유지");
                unchanged(f.attempts(), old); noTemps(f.repository.getDataDir());
            });
        }
        System.out.printf("Stage 04 tests: %d passed, %d failed%n", passed, failed);
        if (args.length != 0) System.out.println("Repository-only mode: S421/S422 not run.");
        if (failed != 0) System.exit(1);
    }
}
