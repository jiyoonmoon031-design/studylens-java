import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/** 문제 및 풀이 이력 관리. 변경은 저장 성공 후 반영한다. */
public class QuizService {
    private static final Comparator<Question> QUESTION_ID_ORDER = Comparator
            .comparingLong((Question question) -> numericSuffix(question.getId()))
            .thenComparing(Question::getId);

    private Map<String, Question> questions = new HashMap<>();
    private List<Attempt> attempts = new ArrayList<>();
    private final FileRepository repository;

    public QuizService(FileRepository repository) {
        this.repository = Objects.requireNonNull(repository);
    }

    /** 두 파일을 모두 읽은 뒤에만 현재 상태를 교체한다. */
    public void load() throws IOException {
        Map<String, Question> loadedQuestions = new HashMap<>(repository.loadQuestions());
        List<Attempt> loadedAttempts = new ArrayList<>(repository.loadAttempts(loadedQuestions));
        questions = loadedQuestions;
        attempts = loadedAttempts;
    }

    public Map<String, Question> getQuestionsSnapshot() {
        return Map.copyOf(questions);
    }

    public List<Attempt> getAttemptsSnapshot() {
        return List.copyOf(attempts);
    }

    /** 현재 존재하는 가장 큰 숫자 접미사 다음 값을 Q001 형식으로 발급한다. */
    public String nextQuestionId() {
        return formatNextId("Q", 3, questions.keySet());
    }

    /** 새 문제를 저장한 뒤 메모리 컬렉션에 반영한다. */
    public void addQuestion(Question question) throws IOException {
        Objects.requireNonNull(question, "question");
        if (questions.containsKey(question.getId())) {
            throw new IllegalArgumentException("이미 존재하는 문제 ID: " + question.getId());
        }

        Map<String, Question> candidate = new HashMap<>(questions);
        candidate.put(question.getId(), question);
        repository.saveQuestions(candidate);
        questions = candidate;
    }

    /** 빈 검색 조건은 전체를 뜻하며, 결과는 문제 ID 숫자 오름차순이다. */
    public List<Question> search(String id, String keyword, String topic, Integer difficulty,
                                 boolean includeInactive) {
        String wantedId = normalizeFilter(id);
        String wantedKeyword = normalizeFilter(keyword);
        if (wantedKeyword != null) wantedKeyword = wantedKeyword.toLowerCase(Locale.ROOT);
        if (topic != null && !topic.isBlank()) Question.requireTopic(topic.strip());
        if (difficulty != null) Question.requireDifficulty(difficulty);

        List<Question> result = new ArrayList<>();
        for (Question question : questions.values()) {
            if (!includeInactive && !question.isActive()) continue;
            if (wantedId != null && !question.getId().equals(wantedId)) continue;
            if (topic != null && !topic.isBlank() && !question.getTopic().equals(topic.strip())) continue;
            if (difficulty != null && question.getDifficulty() != difficulty) continue;
            if (wantedKeyword != null
                    && !question.getContent().toLowerCase(Locale.ROOT).contains(wantedKeyword)) continue;
            result.add(question);
        }
        result.sort(QUESTION_ID_ORDER);
        return List.copyOf(result);
    }

    /**
     * 풀이 이력이 없으면 같은 ID의 문제 전체를 교체할 수 있다.
     * 풀이 이력이 있으면 해설과 출처만 변경할 수 있다.
     */
    public void edit(String id, Question replacement) throws IOException {
        Question current = requireQuestion(id);
        String currentId = current.getId();
        Objects.requireNonNull(replacement, "replacement");
        if (!currentId.equals(replacement.getId())) {
            throw new IllegalArgumentException("문제 ID는 변경할 수 없습니다.");
        }
        if (hasAttempt(currentId) && !sameAttemptProtectedFields(current, replacement)) {
            throw new IllegalStateException("풀이 이력이 있는 문제는 해설과 출처만 수정할 수 있습니다.");
        }

        Map<String, Question> candidate = new HashMap<>(questions);
        candidate.put(currentId, replacement);
        repository.saveQuestions(candidate);
        questions = candidate;
    }

    /** 문제를 물리적으로 삭제하지 않고 비활성 사본으로 교체한다. */
    public void remove(String id) throws IOException {
        Question current = requireQuestion(id);
        if (!current.isActive()) return;

        Map<String, Question> candidate = new HashMap<>(questions);
        candidate.put(current.getId(), current.deactivate());
        repository.saveQuestions(candidate);
        questions = candidate;
    }

    /** 활성 문제 중 요청한 개수만큼 중복 없이 무작위 선택한다. */
    public List<Question> selectQuestions(String topic, int count) {
        String wantedTopic = normalizeFilter(topic);
        if (wantedTopic != null) Question.requireTopic(wantedTopic);
        if (count < 1) throw new IllegalArgumentException("문항 수는 1개 이상이어야 합니다.");

        List<Question> candidates = new ArrayList<>();
        for (Question question : questions.values()) {
            if (question.isActive()
                    && (wantedTopic == null || question.getTopic().equals(wantedTopic))) {
                candidates.add(question);
            }
        }
        if (count > candidates.size()) {
            throw new IllegalArgumentException("출제 가능한 문제는 " + candidates.size() + "개입니다.");
        }

        Collections.shuffle(candidates);
        return List.copyOf(candidates.subList(0, count));
    }

    /** 유효한 답안만 채점하고, 저장에 성공한 경우에만 Attempt를 추가한다. */
    public Attempt submitAnswer(String questionId, String answer, long durationSeconds)
            throws IOException {
        Question question = requireQuestion(questionId);
        if (!question.isActive()) {
            throw new IllegalStateException("비활성 문제에는 답안을 제출할 수 없습니다.");
        }
        if (!question.isValidAnswer(answer)) {
            throw new IllegalArgumentException("답안 형식이 올바르지 않습니다.");
        }
        if (durationSeconds < 0) {
            throw new IllegalArgumentException("풀이 시간은 0 이상이어야 합니다.");
        }

        Attempt attempt = new Attempt(nextAttemptId(), question.getId(), question.getTopic(),
                question.getDifficulty(), answer, question.isCorrect(answer), Instant.now(),
                durationSeconds);
        List<Attempt> candidate = new ArrayList<>(attempts);
        candidate.add(attempt);
        repository.saveAttempts(candidate);
        attempts = candidate;
        return attempt;
    }

    /** 활성 문제 중 가장 최근 풀이가 오답인 문제를 ID 오름차순으로 반환한다. */
    public List<Question> getUnresolved() {
        Map<String, Attempt> latestByQuestion = new HashMap<>();
        for (Attempt attempt : attempts) {
            Attempt previous = latestByQuestion.get(attempt.getQuestionId());
            if (previous == null || compareAttemptOrder(attempt, previous) > 0) {
                latestByQuestion.put(attempt.getQuestionId(), attempt);
            }
        }

        List<Question> result = new ArrayList<>();
        for (Question question : questions.values()) {
            Attempt latest = latestByQuestion.get(question.getId());
            if (question.isActive() && latest != null && !latest.isCorrect()) result.add(question);
        }
        result.sort(QUESTION_ID_ORDER);
        return List.copyOf(result);
    }

    private String nextAttemptId() {
        List<String> ids = new ArrayList<>();
        for (Attempt attempt : attempts) ids.add(attempt.getId());
        return formatNextId("A", 6, ids);
    }

    private Question requireQuestion(String id) {
        if (id == null) throw new IllegalArgumentException("문제 ID가 필요합니다.");
        Question question = questions.get(id.strip());
        if (question == null) throw new IllegalArgumentException("존재하지 않는 문제 ID: " + id);
        return question;
    }

    private boolean hasAttempt(String questionId) {
        for (Attempt attempt : attempts) {
            if (attempt.getQuestionId().equals(questionId)) return true;
        }
        return false;
    }

    private static boolean sameAttemptProtectedFields(Question first, Question second) {
        if (first.getClass() != second.getClass()
                || !first.getTopic().equals(second.getTopic())
                || first.getDifficulty() != second.getDifficulty()
                || !first.getContent().equals(second.getContent())
                || first.isActive() != second.isActive()) {
            return false;
        }
        if (first instanceof MultipleChoiceQuestion left
                && second instanceof MultipleChoiceQuestion right) {
            return left.getOptions().equals(right.getOptions())
                    && left.getCorrectIndex() == right.getCorrectIndex();
        }
        if (first instanceof ShortAnswerQuestion left
                && second instanceof ShortAnswerQuestion right) {
            return left.getCorrectAnswer().equals(right.getCorrectAnswer());
        }
        return false;
    }

    private static int compareAttemptOrder(Attempt first, Attempt second) {
        int time = first.getAnsweredAt().compareTo(second.getAnsweredAt());
        if (time != 0) return time;
        return Long.compare(numericSuffix(first.getId()), numericSuffix(second.getId()));
    }

    private static String formatNextId(String prefix, int width, Iterable<String> ids) {
        long maximum = 0;
        for (String id : ids) maximum = Math.max(maximum, numericSuffix(id));
        if (maximum == Long.MAX_VALUE) {
            throw new IllegalStateException("더 이상 ID를 발급할 수 없습니다.");
        }
        return prefix + String.format(Locale.ROOT, "%0" + width + "d", maximum + 1);
    }

    private static long numericSuffix(String id) {
        return Long.parseLong(id.substring(1));
    }

    private static String normalizeFilter(String value) {
        if (value == null || value.isBlank()) return null;
        return value.strip();
    }
}
