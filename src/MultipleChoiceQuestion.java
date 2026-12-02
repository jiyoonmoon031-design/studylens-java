import java.util.ArrayList;
import java.util.List;

/** 객관식 문제: 네 개 선지와 1~4의 정답 번호. */
public class MultipleChoiceQuestion extends Question {
    private final List<String> options;
    private final int correctIndex;

    public MultipleChoiceQuestion(String id, String topic, int difficulty, String content,
                                  String explanation, String source, boolean active,
                                  List<String> options, int correctIndex) {
        super(id, topic, difficulty, content, explanation, source, active);
        if (options == null || options.size() != 4) {
            throw new IllegalArgumentException("객관식 선지는 정확히 4개여야 합니다.");
        }
        if (correctIndex < 1 || correctIndex > 4) {
            throw new IllegalArgumentException("정답 번호는 1~4이어야 합니다.");
        }
        // 방어 복사로 외부 List의 수정이 문제 상태에 영향을 주지 않게 한다.
        List<String> validated = new ArrayList<>();
        for (String option : options) validated.add(requireText(option, "선지"));
        this.options = List.copyOf(validated);
        this.correctIndex = correctIndex;
    }

    public List<String> getOptions() { return options; }
    public int getCorrectIndex() { return correctIndex; }

    @Override
    public boolean isValidAnswer(String answer) {
        return isValidText(answer) && answer.strip().matches("[1-4]");
    }

    @Override
    public boolean isCorrect(String answer) {
        // 형식 오류는 UI/서비스에서 별도로 처리하며 채점 자체는 false를 반환한다.
        return isValidAnswer(answer) && Integer.toString(correctIndex).equals(answer.strip());
    }

    @Override
    public Question deactivate() {
        return new MultipleChoiceQuestion(getId(), getTopic(), getDifficulty(), getContent(),
                getExplanation(), getSource(), false, options, correctIndex);
    }

    @Override
    public Question editMetadata(String explanation, String source) {
        return new MultipleChoiceQuestion(getId(), getTopic(), getDifficulty(), getContent(),
                explanation, source, isActive(), options, correctIndex);
    }
}
