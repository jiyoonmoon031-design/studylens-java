import java.util.Set;

/** 공통 문제 데이터 및 다형성 기반 채점 계약. */
public abstract class Question {
    private static final Set<String> TOPICS = Set.of(
            "BASIC", "LOOP", "OOP", "INHERIT", "COLLECTION", "EXCEPTION_IO");
    private final String id;
    private final String topic;
    private final int difficulty;
    private final String content;
    private final String explanation;
    private final String source;
    private final boolean active;

    protected Question(String id, String topic, int difficulty, String content,
                       String explanation, String source, boolean active) {
        // 생성 시 공통 불변조건을 검증해 잘못된 객체의 생성을 방지한다.
        this.id = requireId(id, "Q");
        this.topic = requireTopic(topic);
        this.difficulty = requireDifficulty(difficulty);
        this.content = requireText(content, "문제 내용");
        this.explanation = requireText(explanation, "해설");
        this.source = requireText(source, "출처");
        this.active = active;
    }

    // ID는 양의 정수 접미사를 가져야 하며, 후속 서비스의 long 기반 발급 범위에 맞춘다.
    static String requireId(String id, String prefix) {
        if (id == null || !id.matches(prefix + "[0-9]+")) {
            throw new IllegalArgumentException("잘못된 ID: " + id);
        }
        try {
            if (Long.parseLong(id.substring(prefix.length())) > 0) return id;
        } catch (NumberFormatException ignored) {
            // 숫자 범위 초과도 유효하지 않은 ID로 처리한다.
        }
        throw new IllegalArgumentException("ID 숫자 범위 오류: " + id);
    }

    static String requireTopic(String topic) {
        if (topic == null || !TOPICS.contains(topic)) {
            throw new IllegalArgumentException("지원하지 않는 학습 개념: " + topic);
        }
        return topic;
    }

    static int requireDifficulty(int difficulty) {
        if (difficulty < 1 || difficulty > 3) {
            throw new IllegalArgumentException("난이도는 1~3이어야 합니다.");
        }
        return difficulty;
    }

    // 탭은 TSV 열 구분자이므로 금지한다. 줄바꿈은 LF로 통일한다.
    static boolean isValidText(String value) {
        return value != null && !value.isBlank() && value.indexOf('\t') < 0;
    }

    static String normalizeLineEndings(String value) {
        return value.replace("\r\n", "\n").replace('\r', '\n');
    }

    static String requireText(String value, String field) {
        if (!isValidText(value)) {
            throw new IllegalArgumentException(field + ": 빈 값 또는 탭은 허용되지 않습니다.");
        }
        return normalizeLineEndings(value);
    }

    public String getId() { return id; }
    public String getTopic() { return topic; }
    public int getDifficulty() { return difficulty; }
    public String getContent() { return content; }
    public String getExplanation() { return explanation; }
    public String getSource() { return source; }
    public boolean isActive() { return active; }

    public abstract boolean isValidAnswer(String answer);
    public abstract boolean isCorrect(String answer);
    // 변경 후 새 객체를 반환하는 계약. 원본은 변경하지 않는다.
    public abstract Question deactivate();
    public abstract Question editMetadata(String explanation, String source);
}
