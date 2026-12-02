/** 공통 문제 데이터 및 다형성 기반 채점 계약. */
public abstract class Question {
    private final String id;
    private final String topic;
    private final int difficulty;
    private final String content;
    private final String explanation;
    private final String source;
    private final boolean active;

    protected Question(String id, String topic, int difficulty, String content,
                       String explanation, String source, boolean active) {
        // TODO: 도메인 규칙에 맞는 생성자 검증 추가.
        this.id = id;
        this.topic = topic;
        this.difficulty = difficulty;
        this.content = content;
        this.explanation = explanation;
        this.source = source;
        this.active = active;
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
