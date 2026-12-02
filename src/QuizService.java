import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** 문제 및 풀이 이력 관리. 변경은 저장 성공 후 반영한다. */
public class QuizService {
    private Map<String, Question> questions = new HashMap<>();
    private List<Attempt> attempts = new ArrayList<>();
    private final FileRepository repository;

    public QuizService(FileRepository repository) {
        this.repository = Objects.requireNonNull(repository);
    }

    public void load() throws IOException { throw new UnsupportedOperationException("TODO: load validated repository data"); }
    public Map<String, Question> getQuestionsSnapshot() { return Map.copyOf(questions); }
    public List<Attempt> getAttemptsSnapshot() { return List.copyOf(attempts); }
    public String nextQuestionId() { throw new UnsupportedOperationException("TODO: ID allocation"); }
    public void addQuestion(Question question) throws IOException { throw new UnsupportedOperationException("TODO: F01"); }
    public List<Question> search(String id, String keyword, String topic, Integer difficulty,
                                 boolean includeInactive) { throw new UnsupportedOperationException("TODO: F02"); }
    public void edit(String id, Question replacement) throws IOException { throw new UnsupportedOperationException("TODO: F03 edit"); }
    public void remove(String id) throws IOException { throw new UnsupportedOperationException("TODO: F03 deactivate"); }
    public List<Question> selectQuestions(String topic, int count) { throw new UnsupportedOperationException("TODO: F04 selection"); }
    public Attempt submitAnswer(String questionId, String answer, long durationSeconds) throws IOException {
        throw new UnsupportedOperationException("TODO: F04 grading and persistence");
    }
    public List<Question> getUnresolved() { throw new UnsupportedOperationException("TODO: F05"); }
}
