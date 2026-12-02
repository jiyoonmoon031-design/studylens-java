/** 단답형 문제: 앞뒤 공백 제거 및 대소문자 구분 채점. */
public class ShortAnswerQuestion extends Question {
    private final String correctAnswer;

    public ShortAnswerQuestion(String id, String topic, int difficulty, String content,
                               String explanation, String source, boolean active,
                               String correctAnswer) {
        super(id, topic, difficulty, content, explanation, source, active);
        this.correctAnswer = correctAnswer;
        // TODO: 정답 문자열 유효성 검증.
    }
    public String getCorrectAnswer() { return correctAnswer; }
    @Override public boolean isValidAnswer(String answer) { throw new UnsupportedOperationException("TODO: short answer validation"); }
    @Override public boolean isCorrect(String answer) { throw new UnsupportedOperationException("TODO: short answer grading"); }
    @Override public Question deactivate() { throw new UnsupportedOperationException("TODO: copy with inactive status"); }
    @Override public Question editMetadata(String explanation, String source) { throw new UnsupportedOperationException("TODO: metadata copy"); }
}
