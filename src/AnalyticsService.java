import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;

/** 순수 집계와 정렬. UI 또는 파일에 직접 접근하지 않는다. */
public class AnalyticsService {
    // 결과 전달용 값 객체; 핵심 서비스 클래스 수에는 포함하지 않는다.
    public record Summary(long attempts, long correct, OptionalDouble accuracyPercent) {}
    public record ReviewItem(String questionId, String topic, long wrongCount, Instant latestWrongAt) {}

    public Summary summarize(List<Attempt> attempts) { throw new UnsupportedOperationException("TODO: F06 overall"); }
    public Map<String, Summary> topicStats(List<Attempt> attempts) { throw new UnsupportedOperationException("TODO: F06 by topic"); }
    public List<String> weakestTopics(List<Attempt> attempts) { throw new UnsupportedOperationException("TODO: F06 weakest"); }
    public List<ReviewItem> recommend(Map<String, Question> questions, List<Attempt> attempts, int limit) {
        throw new UnsupportedOperationException("TODO: F07");
    }
}
