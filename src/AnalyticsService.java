import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalDouble;

/** 순수 집계와 정렬. UI 또는 파일에 직접 접근하지 않는다. */
public class AnalyticsService {
    private static final List<String> TOPICS = List.of(
            "BASIC", "LOOP", "OOP", "INHERIT", "COLLECTION", "EXCEPTION_IO");
    private static final int MAX_RECOMMENDATIONS = 3;

    // 결과 전달용 값 객체; 핵심 서비스 클래스 수에는 포함하지 않는다.
    public record Summary(long attempts, long correct, OptionalDouble accuracyPercent) {}
    public record ReviewItem(String questionId, String topic, long wrongCount, Instant latestWrongAt) {}

    /** 비활성 문제를 포함한 모든 유효 풀이 이력을 집계한다. */
    public Summary summarize(List<Attempt> attempts) {
        Objects.requireNonNull(attempts, "attempts");
        long correct = 0;
        for (Attempt attempt : attempts) {
            if (attempt.isCorrect()) correct++;
        }
        return summary(attempts.size(), correct);
    }

    /** 6개 토픽을 고정 순서로 표시한다. 미풀이 토픽도 N/A로 반환한다. */
    public Map<String, Summary> topicStats(List<Attempt> attempts) {
        Objects.requireNonNull(attempts, "attempts");
        Map<String, Long> totals = new HashMap<>();
        Map<String, Long> corrects = new HashMap<>();
        for (Attempt attempt : attempts) {
            totals.merge(attempt.getTopic(), 1L, Long::sum);
            if (attempt.isCorrect()) corrects.merge(attempt.getTopic(), 1L, Long::sum);
        }
        Map<String, Summary> result = new LinkedHashMap<>();
        for (String topic : TOPICS) {
            result.put(topic, summary(totals.getOrDefault(topic, 0L),
                    corrects.getOrDefault(topic, 0L)));
        }
        return Collections.unmodifiableMap(result);
    }

    /** 표시용 반올림과 무관하게 최저 정답률인 모든 토픽을 반환한다. */
    public List<String> weakestTopics(List<Attempt> attempts) {
        List<String> weakest = new ArrayList<>();
        Summary minimum = null;
        for (Map.Entry<String, Summary> entry : topicStats(attempts).entrySet()) {
            Summary current = entry.getValue();
            if (current.attempts() == 0) continue;
            // 두 분수의 교차곱으로 정확히 비교한다. 각 건수는 List.size() 이하라 long 범위에 들어간다.
            int comparison = minimum == null ? -1 : Long.compare(
                    current.correct() * minimum.attempts(), minimum.correct() * current.attempts());
            if (comparison < 0) {
                weakest.clear();
                weakest.add(entry.getKey());
                minimum = current;
            } else if (comparison == 0) {
                weakest.add(entry.getKey());
            }
        }
        return List.copyOf(weakest);
    }

    /** 최신 풀이가 오답인 활성 문제만 누적 오답/최근 시각/ID 순으로 추천한다. */
    public List<ReviewItem> recommend(Map<String, Question> questions, List<Attempt> attempts, int limit) {
        Objects.requireNonNull(questions, "questions");
        Objects.requireNonNull(attempts, "attempts");
        if (limit < 0) throw new IllegalArgumentException("추천 개수는 0 이상이어야 합니다.");
        if (limit == 0) return List.of();

        Map<String, Attempt> latest = new HashMap<>();
        Map<String, Long> wrongCounts = new HashMap<>();
        for (Attempt attempt : attempts) {
            String id = attempt.getQuestionId();
            Attempt previous = latest.get(id);
            if (previous == null || compareAttempts(attempt, previous) > 0) latest.put(id, attempt);
            if (!attempt.isCorrect()) wrongCounts.merge(id, 1L, Long::sum);
        }

        List<ReviewItem> candidates = new ArrayList<>();
        for (Question question : questions.values()) {
            Attempt recent = latest.get(question.getId());
            if (!question.isActive() || recent == null || recent.isCorrect()) continue;
            candidates.add(new ReviewItem(question.getId(), question.getTopic(),
                    wrongCounts.get(question.getId()), recent.getAnsweredAt()));
        }
        candidates.sort(Comparator.comparingLong(ReviewItem::wrongCount).reversed()
                .thenComparing(ReviewItem::latestWrongAt, Comparator.reverseOrder())
                .thenComparingLong(item -> numericSuffix(item.questionId()))
                .thenComparing(ReviewItem::questionId));
        return List.copyOf(candidates.subList(0,
                Math.min(candidates.size(), Math.min(limit, MAX_RECOMMENDATIONS))));
    }

    private static Summary summary(long attempts, long correct) {
        return new Summary(attempts, correct, attempts == 0 ? OptionalDouble.empty()
                : OptionalDouble.of(100.0 * correct / attempts));
    }

    private static int compareAttempts(Attempt first, Attempt second) {
        int time = first.getAnsweredAt().compareTo(second.getAnsweredAt());
        if (time != 0) return time;
        // QuizService의 최신 이력 판정 규칙과 일치시킨다.
        return Long.compare(numericSuffix(first.getId()), numericSuffix(second.getId()));
    }

    private static long numericSuffix(String id) {
        return Long.parseLong(id.substring(1));
    }
}
