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
        // 문제와 동일한 토픽/난이도/텍스트 규칙을 적용한다.
        this.id = Question.requireId(id, "A");
        this.questionId = Question.requireId(questionId, "Q");
        this.topic = Question.requireTopic(topic);
        this.difficulty = Question.requireDifficulty(difficulty);
        this.submittedAnswer = Question.requireText(submittedAnswer, "제출 답안");
        this.correct = correct;
        if (answeredAt == null) throw new IllegalArgumentException("풀이 시각이 필요합니다.");
        if (durationSeconds < 0) throw new IllegalArgumentException("풀이 시간은 0 이상이어야 합니다.");
        this.answeredAt = answeredAt;
        this.durationSeconds = durationSeconds;
        // 참조 무결성과 correct 값의 실제 채점 일치 여부는 서비스/파일 로더가 검증한다.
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
