import java.time.Instant;

/** 불변 풀이 기록. 정답 여부 및 당시 토픽/난이도 스냅샷 저장. */
public final class Attempt {
    private final String id;
    private final String questionId;
    private final String topic;
    private final int difficulty;
    private final String submittedAnswer;
    private final boolean correct;
    private final Instant answeredAt;
    private final long durationSeconds;

    public Attempt(String id, String questionId, String topic, int difficulty,
                   String submittedAnswer, boolean correct, Instant answeredAt,
                   long durationSeconds) {
        // TODO: ID/답안/토픽/시간 등 도메인 검증 추가.
        this.id = id;
        this.questionId = questionId;
        this.topic = topic;
        this.difficulty = difficulty;
        this.submittedAnswer = submittedAnswer;
        this.correct = correct;
        this.answeredAt = answeredAt;
        this.durationSeconds = durationSeconds;
    }
    public String getId() { return id; }
    public String getQuestionId() { return questionId; }
    public String getTopic() { return topic; }
    public int getDifficulty() { return difficulty; }
    public String getSubmittedAnswer() { return submittedAnswer; }
    public boolean isCorrect() { return correct; }
    public Instant getAnsweredAt() { return answeredAt; }
    public long getDurationSeconds() { return durationSeconds; }
}
