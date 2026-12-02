import java.util.List;

/** 객관식 문제: 네 개 선지와 1~4의 정답 번호. */
public class MultipleChoiceQuestion extends Question {
    private final List<String> options;
    private final int correctIndex;

    public MultipleChoiceQuestion(String id, String topic, int difficulty, String content,
                                  String explanation, String source, boolean active,
                                  List<String> options, int correctIndex) {
        super(id, topic, difficulty, content, explanation, source, active);
        this.options = List.copyOf(options);
        this.correctIndex = correctIndex;
        // TODO: 선지 수, 값, 정답 범위 검증.
    }
    public List<String> getOptions() { return options; }
    public int getCorrectIndex() { return correctIndex; }
    @Override public boolean isValidAnswer(String answer) { throw new UnsupportedOperationException("TODO: MCQ validation"); }
    @Override public boolean isCorrect(String answer) { throw new UnsupportedOperationException("TODO: MCQ grading"); }
    @Override public Question deactivate() { throw new UnsupportedOperationException("TODO: copy with inactive status"); }
    @Override public Question editMetadata(String explanation, String source) { throw new UnsupportedOperationException("TODO: metadata copy"); }
}
