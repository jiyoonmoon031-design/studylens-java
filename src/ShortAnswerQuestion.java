/** 단답형 문제: 앞뒤 공백 제거 및 대소문자 구분 채점. */
public class ShortAnswerQuestion extends Question {
    private final String correctAnswer;

    public ShortAnswerQuestion(String id, String topic, int difficulty, String content,
                               String explanation, String source, boolean active,
                               String correctAnswer) {
        super(id, topic, difficulty, content, explanation, source, active);
        this.correctAnswer = requireText(correctAnswer, "정답").strip();
    }

    public String getCorrectAnswer() { return correctAnswer; }

    @Override
    public boolean isValidAnswer(String answer) {
        return isValidText(answer);
    }

    @Override
    public boolean isCorrect(String answer) {
        // Java 식별자와 실행 결과는 대소문자가 의미를 가지므로 equals로 비교한다.
        return isValidAnswer(answer)
                && correctAnswer.equals(normalizeLineEndings(answer).strip());
    }

    @Override
    public Question deactivate() {
        return new ShortAnswerQuestion(getId(), getTopic(), getDifficulty(), getContent(),
                getExplanation(), getSource(), false, correctAnswer);
    }

    @Override
    public Question editMetadata(String explanation, String source) {
        return new ShortAnswerQuestion(getId(), getTopic(), getDifficulty(), getContent(),
                explanation, source, isActive(), correctAnswer);
    }
}
