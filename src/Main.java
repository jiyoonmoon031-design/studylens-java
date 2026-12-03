import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Scanner;

/** 프로그램 진입점. 유효한 데이터가 준비된 경우에만 콘솔 메뉴를 실행한다. */
public class Main {
    public static void main(String[] args) {
        if (args.length > 1 || (args.length == 1 && !args[0].equals("--demo"))) {
            System.err.println("Usage: java -cp out Main [--demo]");
            System.exit(2);
        }
        boolean demo = args.length == 1;
        Path dataDir = Path.of("runtime", demo ? "demo" : "live");
        FileRepository repository = new FileRepository(dataDir);
        QuizService quizService = new QuizService(repository);
        AnalyticsService analyticsService = new AnalyticsService();
        System.out.println("Mode: " + (demo ? "DEMO" : "LIVE"));
        System.out.println("Runtime directory: " + dataDir);
        // 초기화와 두 파일 검증이 모두 성공한 경우에만 UI를 시작한다.
        try {
            repository.initialize(Path.of("data", "questions.tsv"),
                    demo ? Path.of("examples", "demo-attempts.tsv") : null);
            quizService.load();
        } catch (IOException | SecurityException error) {
            System.err.println("시작 실패: " + error.getMessage());
            System.err.println("저장된 데이터를 자동으로 초기화하거나 덮어쓰지 않습니다.");
            System.exit(1);
            return;
        }
        System.out.println("Loaded: " + quizService.getQuestionsSnapshot().size()
                + " questions, " + quizService.getAttemptsSnapshot().size() + " attempts");
        // UTF-8 입력과 EOF 정상 종료를 기존 ConsoleUI에 위임한다.
        try (Scanner scanner = new Scanner(System.in, StandardCharsets.UTF_8)) {
            new ConsoleUI(scanner, quizService, analyticsService).run();
        }
    }
}
