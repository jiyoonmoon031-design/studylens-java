import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

/** 재현 가능한 합성 데이터 생성 도구. 실제 사용자 이력에는 접근하지 않는다. */
public final class DemoDataGenerator {
    public static final long SEED = 42L;
    public static final Instant START = Instant.parse("2026-11-01T09:00:00Z");
    private record Target(String topic, int total, int correct) {}
    private record Planned(Question question, boolean correct) {}

    private static final List<Target> TARGETS = List.of(
            new Target("BASIC", 40, 38), new Target("LOOP", 40, 34),
            new Target("OOP", 30, 24), new Target("INHERIT", 30, 18),
            new Target("COLLECTION", 30, 15), new Target("EXCEPTION_IO", 30, 7));

    // 각 단답형 문항에 대해 합성 오답 예시를 제공한다. 실제 사용자 답안은 아니다.
    private static final Map<String, String> SHORT_WRONG = Map.ofEntries(
            Map.entry("Q008", "bool"), Map.entry("Q009", "3"), Map.entry("Q010", "128"),
            Map.entry("Q018", "size"), Map.entry("Q019", "2"), Map.entry("Q020", "16"),
            Map.entry("Q028", "final"), Map.entry("Q029", "0"), Map.entry("Q030", "1"),
            Map.entry("Q038", "this"), Map.entry("Q039", "false"), Map.entry("Q040", "Sub"),
            Map.entry("Q048", "length"), Map.entry("Q049", "null"), Map.entry("Q050", "[2, 4, 7]"),
            Map.entry("Q058", "EOF"), Map.entry("Q059", "1"), Map.entry("Q060", "null"));

    private DemoDataGenerator() {}

    /** 토픽별 정오답 건수를 정확히 배정하고 고정 seed로 순서와 문제를 섞는다. */
    public static List<Attempt> generate(Map<String, Question> questions) {
        if (questions.size() != 60) throw new IllegalArgumentException("정식 문제 60개가 필요합니다.");
        Random random = new Random(SEED);
        List<Planned> plan = new ArrayList<>();
        for (Target target : TARGETS) {
            List<Question> pool = new ArrayList<>();
            for (Question q : questions.values()) {
                if (q.isActive() && q.getTopic().equals(target.topic())) pool.add(q);
            }
            pool.sort(Comparator.comparing(Question::getId));
            if (pool.size() != 10) throw new IllegalArgumentException("토픽별 활성 문제 10개 필요: " + target.topic());
            List<Boolean> outcomes = new ArrayList<>();
            for (int i = 0; i < target.total(); i++) outcomes.add(i < target.correct());
            Collections.shuffle(outcomes, random);
            // 한 순환마다 문제 10개를 모두 선택해 60개 문항의 풀이 기록을 보장한다.
            for (int i = 0; i < target.total(); i++) {
                if (i % pool.size() == 0) Collections.shuffle(pool, random);
                plan.add(new Planned(pool.get(i % pool.size()), outcomes.get(i)));
            }
        }
        Collections.shuffle(plan, random);
        List<Attempt> result = new ArrayList<>();
        for (int i = 0; i < plan.size(); i++) {
            Planned p = plan.get(i);
            Question q = p.question();
            String answer = answerFor(q, p.correct(), random);
            if (!q.isValidAnswer(answer) || q.isCorrect(answer) != p.correct()) {
                throw new IllegalStateException("합성 답안 채점 불일치: " + q.getId());
            }
            result.add(new Attempt(String.format(Locale.ROOT, "A%06d", i + 1), q.getId(),
                    q.getTopic(), q.getDifficulty(), answer, p.correct(), START.plusSeconds(i * 120L),
                    5L + random.nextInt(56)));
        }
        AnalyticsService analytics = new AnalyticsService();
        Map<String, AnalyticsService.Summary> stats = analytics.topicStats(result);
        for (Target t : TARGETS) {
            AnalyticsService.Summary s = stats.get(t.topic());
            if (s.attempts() != t.total() || s.correct() != t.correct()) {
                throw new IllegalStateException("합성 데이터 건수 불일치: " + t.topic());
            }
        }
        return List.copyOf(result);
    }

    private static String answerFor(Question question, boolean correct, Random random) {
        if (question instanceof MultipleChoiceQuestion mcq) {
            if (correct) return Integer.toString(mcq.getCorrectIndex());
            // 정답을 제외한 세 번호를 같은 확률로 고른다.
            int wrong = 1 + random.nextInt(3);
            if (wrong >= mcq.getCorrectIndex()) wrong++;
            return Integer.toString(wrong);
        }
        if (question instanceof ShortAnswerQuestion shortAnswer) {
            if (correct) return shortAnswer.getCorrectAnswer();
            String candidate = SHORT_WRONG.getOrDefault(question.getId(), "모르겠습니다");
            if (question.isCorrect(candidate)) candidate = "[synthetic wrong answer]";
            if (question.isCorrect(candidate)) candidate += "!";
            return candidate;
        }
        throw new IllegalArgumentException("지원하지 않는 문제 유형: " + question.getId());
    }

    /** FileRepository의 기존 검증과 직렬화를 재사용하고 출력 파일을 덮어쓰지 않는다. */
    public static void write(Path questionSeed, Path output) throws IOException {
        Path temp = Files.createTempDirectory("studylens-generator-");
        try {
            FileRepository repository = new FileRepository(temp);
            repository.initialize(questionSeed, null);
            Map<String, Question> questions = repository.loadQuestions();
            List<Attempt> attempts = generate(questions);
            repository.saveAttempts(attempts);
            // 기본 Files.copy는 기존 대상이 있으면 실패한다. 정식 시드는 자동 덮어쓰지 않는다.
            Files.copy(temp.resolve("attempts.tsv"), output);
        } finally {
            Files.deleteIfExists(temp.resolve("attempts.tsv"));
            Files.deleteIfExists(temp.resolve("questions.tsv"));
            Files.deleteIfExists(temp);
        }
    }

    public static void main(String[] args) throws IOException {
        if (args.length != 2) {
            System.err.println("Usage: java -cp out DemoDataGenerator <questions.tsv> <new-output.tsv>");
            System.exit(2);
        }
        write(Path.of(args[0]), Path.of(args[1]));
        System.out.println("Generated 200 synthetic attempts (136 correct, 64 incorrect), seed=42");
    }
}
