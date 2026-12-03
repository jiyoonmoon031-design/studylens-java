import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** UTF-8 TSV 읽기·검증·원자적 파일 저장. 단일 프로그램 프로세스에서 사용한다. */
public class FileRepository {
    private static final String QUESTION_HEADER = String.join("\t", "questionId", "type",
            "topic", "difficulty", "content", "option1", "option2", "option3", "option4",
            "correctAnswer", "explanation", "source", "active");
    private static final String ATTEMPT_HEADER = String.join("\t", "attemptId", "questionId",
            "topic", "difficulty", "submittedAnswer", "correct", "answeredAt", "durationSeconds");
    private final Path dataDir;

    public FileRepository(Path dataDir) { this.dataDir = Objects.requireNonNull(dataDir); }
    public Path getDataDir() { return dataDir; }
    private Path questionsPath() { return dataDir.resolve("questions.tsv"); }
    private Path attemptsPath() { return dataDir.resolve("attempts.tsv"); }

    /** 시드 검증을 마치기 전에는 런타임 디렉터리도 만들지 않는다. */
    public void initialize(Path questionSeed, Path attemptSeed) throws IOException {
        boolean questionsExist = regularFileExists(questionsPath());
        boolean attemptsExist = regularFileExists(attemptsPath());
        if (questionsExist != attemptsExist) {
            throw new IOException("부분 초기화 감지: questions.tsv와 attempts.tsv를 함께 확인하세요.");
        }
        if (questionsExist) {
            loadAttempts(loadQuestions());
            return;
        }
        if (questionSeed == null || !regularFileExists(questionSeed)) {
            throw new IOException("초기 문제 데이터 없음: " + questionSeed + " (Stage 06에서 제작)");
        }
        Map<String, Question> questions = readQuestions(questionSeed);
        if (questions.isEmpty()) throw new IOException("초기 문제 데이터가 비어 있습니다: " + questionSeed);
        // LIVE의 null 이력 시드는 빈 이력, DEMO의 지정 시드는 반드시 존재해야 한다.
        if (attemptSeed != null && !regularFileExists(attemptSeed)) {
            throw new IOException("초기 데모 이력 없음: " + attemptSeed + " (Stage 06에서 제작)");
        }
        List<Attempt> attempts = attemptSeed == null ? List.of() : readAttempts(attemptSeed, questions);
        if (attemptSeed != null && attempts.isEmpty()) {
            throw new IOException("초기 데모 이력이 비어 있습니다: " + attemptSeed);
        }
        String questionData = formatQuestions(questions);
        String attemptData = formatAttempts(attempts, questions);
        Files.createDirectories(dataDir);
        // 두 파일에 대한 단일 트랜잭션은 제공하지 않는다. 두 번째 이동 실패 시 다음 실행은 부분 초기화를 거부한다.
        if (regularFileExists(questionsPath()) || regularFileExists(attemptsPath())) {
            throw new IOException("초기화 대상이 이미 존재합니다. 기존 파일을 보호합니다.");
        }
        atomicWrite(questionsPath(), questionData);
        atomicWrite(attemptsPath(), attemptData);
    }

    public Map<String, Question> loadQuestions() throws IOException {
        return readQuestions(questionsPath());
    }

    public List<Attempt> loadAttempts(Map<String, Question> questions) throws IOException {
        return readAttempts(attemptsPath(), questions);
    }

    /** 기존 두 파일과 새 문제 목록의 참조 무결성을 검사하고 문제 파일만 교체한다. */
    public void saveQuestions(Map<String, Question> questions) throws IOException {
        Map<String, Question> previous = loadQuestions();
        List<Attempt> history = loadAttempts(previous);
        String data = formatQuestions(questions);
        // 변경된 문제 때문에 기존 정오답 기록을 해석할 수 없게 되는 경우도 거부한다.
        formatAttempts(history, questions);
        atomicWrite(questionsPath(), data);
    }

    /** 기존 파일이 정상인 경우에만 전체 이력의 유효성을 확인해 교체한다. */
    public void saveAttempts(List<Attempt> attempts) throws IOException {
        Map<String, Question> questions = loadQuestions();
        loadAttempts(questions);
        atomicWrite(attemptsPath(), formatAttempts(attempts, questions));
    }

    private static boolean regularFileExists(Path path) throws IOException {
        // Files.exists()만 사용하면 권한 오류를 파일 없음으로 오인할 수 있다.
        try {
            BasicFileAttributes attributes = Files.readAttributes(path, BasicFileAttributes.class,
                    LinkOption.NOFOLLOW_LINKS);
            if (!attributes.isRegularFile()) throw new IOException("일반 파일이 아닙니다: " + path);
            return true;
        } catch (NoSuchFileException error) {
            return false;
        } catch (SecurityException error) {
            throw new IOException("파일 접근 권한 오류: " + path, error);
        }
    }

    private List<String> readRows(Path file, String header) throws IOException {
        if (!regularFileExists(file)) throw new IOException("파일 없음: " + file);
        // UTF-8 오류는 IOException으로 전달하고 LF/CRLF 파일을 모두 읽는다.
        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        if (lines.isEmpty() || !header.equals(lines.get(0))) {
            throw new IOException("잘못된 TSV 헤더: " + file);
        }
        return lines;
    }

    private String[] fields(String row, int expected) {
        String[] parts = row.split("\t", -1);
        if (parts.length != expected) throw new IllegalArgumentException("필드 수는 " + expected + "개여야 합니다.");
        for (int i = 0; i < parts.length; i++) parts[i] = decodeField(parts[i]);
        return parts;
    }

    private static boolean parseBoolean(String value) {
        if ("true".equals(value)) return true;
        if ("false".equals(value)) return false;
        throw new IllegalArgumentException("boolean은 true 또는 false만 허용합니다.");
    }

    private static int parseDigit(String value, int maximum) {
        if (value.length() != 1 || value.charAt(0) < '1' || value.charAt(0) > '0' + maximum) {
            throw new IllegalArgumentException("숫자 범위 오류: " + value);
        }
        return value.charAt(0) - '0';
    }

    private Map<String, Question> readQuestions(Path file) throws IOException {
        List<String> lines = readRows(file, QUESTION_HEADER);
        Map<String, Question> result = new HashMap<>();
        for (int index = 1; index < lines.size(); index++) {
            try {
                String[] f = fields(lines.get(index), 13);
                int difficulty = parseDigit(f[3], 3);
                boolean active = parseBoolean(f[12]);
                Question question;
                if ("MCQ".equals(f[1])) {
                    question = new MultipleChoiceQuestion(f[0], f[2], difficulty, f[4], f[10], f[11],
                            active, List.of(f[5], f[6], f[7], f[8]), parseDigit(f[9], 4));
                } else if ("SHORT".equals(f[1])) {
                    for (int option = 5; option <= 8; option++) {
                        if (!f[option].isEmpty()) throw new IllegalArgumentException("SHORT의 선지는 비어야 합니다.");
                    }
                    question = new ShortAnswerQuestion(f[0], f[2], difficulty, f[4], f[10], f[11], active, f[9]);
                } else {
                    throw new IllegalArgumentException("지원하지 않는 문제 유형: " + f[1]);
                }
                if (result.putIfAbsent(question.getId(), question) != null) {
                    throw new IllegalArgumentException("중복 문제 ID: " + question.getId());
                }
            } catch (RuntimeException error) {
                throw rowError(file, index + 1, error);
            }
        }
        return result;
    }

    private List<Attempt> readAttempts(Path file, Map<String, Question> questions) throws IOException {
        List<String> lines = readRows(file, ATTEMPT_HEADER);
        List<Attempt> result = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        for (int index = 1; index < lines.size(); index++) {
            try {
                String[] f = fields(lines.get(index), 8);
                if (!f[6].endsWith("Z")) throw new IllegalArgumentException("풀이 시각은 UTC(Z)여야 합니다.");
                if (!f[7].matches("[0-9]+")) throw new IllegalArgumentException("풀이 시간 형식 오류");
                Attempt attempt = new Attempt(f[0], f[1], f[2], parseDigit(f[3], 3), f[4],
                        parseBoolean(f[5]), Instant.parse(f[6]), Long.parseLong(f[7]));
                if (!ids.add(attempt.getId())) throw new IllegalArgumentException("중복 풀이 ID: " + attempt.getId());
                validateAttempt(attempt, questions);
                result.add(attempt);
            } catch (RuntimeException error) {
                throw rowError(file, index + 1, error);
            }
        }
        return result;
    }

    private static IOException rowError(Path file, int line, RuntimeException error) {
        return new IOException(file + ":" + line + " — " + error.getMessage(), error);
    }

    private static void validateAttempt(Attempt attempt, Map<String, Question> questions) {
        Question question = questions.get(attempt.getQuestionId());
        if (question == null) throw new IllegalArgumentException("존재하지 않는 문제 참조: " + attempt.getQuestionId());
        // 비활성 문제라도 과거 기록은 남아 있어야 한다.
        if (!question.getTopic().equals(attempt.getTopic()) || question.getDifficulty() != attempt.getDifficulty()) {
            throw new IllegalArgumentException("풀이의 토픽/난이도가 문제와 불일치: " + attempt.getId());
        }
        if (!question.isValidAnswer(attempt.getSubmittedAnswer())
                || question.isCorrect(attempt.getSubmittedAnswer()) != attempt.isCorrect()) {
            throw new IllegalArgumentException("답안 또는 정오답 값이 실제 채점과 불일치: " + attempt.getId());
        }
    }

    private String formatQuestions(Map<String, Question> questions) throws IOException {
        try {
            StringBuilder output = new StringBuilder(QUESTION_HEADER).append('\n');
            // Map의 key와 객체의 ID가 동일해야 저장 후에도 같은 객체를 조회할 수 있다.
            for (Map.Entry<String, Question> entry : questions.entrySet()) {
                if (!Objects.equals(entry.getKey(), entry.getValue().getId())) {
                    throw new IllegalArgumentException("Map key와 문제 ID 불일치");
                }
            }
            List<Question> sorted = new ArrayList<>(questions.values());
            sorted.sort(Comparator.comparingLong((Question q) -> Long.parseLong(q.getId().substring(1)))
                    .thenComparing(Question::getId));
            for (Question question : sorted) {
                String type;
                List<String> options;
                String answer;
                if (question instanceof MultipleChoiceQuestion mcq) {
                    type = "MCQ";
                    options = mcq.getOptions();
                    answer = Integer.toString(mcq.getCorrectIndex());
                } else if (question instanceof ShortAnswerQuestion shortAnswer) {
                    type = "SHORT";
                    options = List.of("", "", "", "");
                    answer = shortAnswer.getCorrectAnswer();
                } else {
                    throw new IllegalArgumentException("지원하지 않는 문제 클래스");
                }
                appendRow(output, question.getId(), type, question.getTopic(),
                        Integer.toString(question.getDifficulty()), question.getContent(),
                        options.get(0), options.get(1), options.get(2), options.get(3), answer,
                        question.getExplanation(), question.getSource(), Boolean.toString(question.isActive()));
            }
            return output.toString();
        } catch (RuntimeException error) {
            throw new IOException("문제 데이터 저장 검증 실패: " + error.getMessage(), error);
        }
    }

    private String formatAttempts(List<Attempt> attempts, Map<String, Question> questions) throws IOException {
        try {
            StringBuilder output = new StringBuilder(ATTEMPT_HEADER).append('\n');
            Set<String> ids = new HashSet<>();
            for (Attempt attempt : attempts) {
                if (!ids.add(attempt.getId())) throw new IllegalArgumentException("중복 풀이 ID: " + attempt.getId());
                validateAttempt(attempt, questions);
                appendRow(output, attempt.getId(), attempt.getQuestionId(), attempt.getTopic(),
                        Integer.toString(attempt.getDifficulty()), attempt.getSubmittedAnswer(),
                        Boolean.toString(attempt.isCorrect()), attempt.getAnsweredAt().toString(),
                        Long.toString(attempt.getDurationSeconds()));
            }
            return output.toString();
        } catch (RuntimeException error) {
            throw new IOException("풀이 데이터 저장 검증 실패: " + error.getMessage(), error);
        }
    }

    private void appendRow(StringBuilder output, String... fields) {
        for (int i = 0; i < fields.length; i++) {
            if (i != 0) output.append('\t');
            output.append(encodeField(fields[i]));
        }
        output.append('\n');
    }

    /** 같은 디렉터리에 임시 파일을 쓰고 원자 이동만 허용한다. 비원자적 덮어쓰기 fallback 없음. */
    private static void atomicWrite(Path target, String content) throws IOException {
        Path temp = null;
        try {
            temp = Files.createTempFile(target.toAbsolutePath().getParent(), ".studylens-", ".tmp");
            Files.writeString(temp, content, StandardCharsets.UTF_8);
            Files.move(temp, target.toAbsolutePath(), StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING);
            temp = null;
        } catch (IOException | SecurityException error) {
            // 이동에 실패한 임시 파일만 정리하며 기존 대상 파일에는 손대지 않는다.
            if (temp != null) {
                try { Files.deleteIfExists(temp); }
                catch (IOException | SecurityException cleanupError) { error.addSuppressed(cleanupError); }
            }
            if (error instanceof IOException ioError) throw ioError;
            throw new IOException("저장 권한 오류: " + target, error);
        }
    }

    /** 실제 탭 금지; LF와 백슬래시를 서로 구분 가능한 escape로 저장한다. */
    public String encodeField(String field) {
        Objects.requireNonNull(field, "field");
        if (field.indexOf('\t') >= 0) throw new IllegalArgumentException("TSV 필드에 실제 탭을 넣을 수 없습니다.");
        return Question.normalizeLineEndings(field).replace("\\", "\\\\").replace("\n", "\\n");
    }

    /** escape를 한 번씩 읽어 literal \\n과 실제 줄바꿈을 구분한다. */
    public String decodeField(String field) {
        Objects.requireNonNull(field, "field");
        StringBuilder decoded = new StringBuilder();
        for (int i = 0; i < field.length(); i++) {
            char c = field.charAt(i);
            if (c == '\t' || c == '\n' || c == '\r') throw new IllegalArgumentException("잘못된 TSV 필드");
            if (c != '\\') {
                decoded.append(c);
                continue;
            }
            if (++i == field.length()) throw new IllegalArgumentException("미완성 escape");
            char escaped = field.charAt(i);
            if (escaped == '\\') decoded.append('\\');
            else if (escaped == 'n') decoded.append('\n');
            else throw new IllegalArgumentException("지원하지 않는 escape: \\" + escaped);
        }
        return decoded.toString();
    }
}
