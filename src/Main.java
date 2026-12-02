import java.nio.file.Path;
import java.util.Scanner;

/** 프로그램 진입점. Stage 01에서는 초기 골격만 기동한다. */
public class Main {
    public static void main(String[] args) {
        if (args.length > 1 || (args.length == 1 && !args[0].equals("--demo"))) {
            System.err.println("Usage: java -cp out Main [--demo]");
            System.exit(2);
        }
        boolean demo = args.length == 1;
        Path dataDir = Path.of("runtime", demo ? "demo" : "live");
        // Stage 01: 의존성 조립만 수행. 파일 초기화는 F08 구현 후 추가한다.
        FileRepository repository = new FileRepository(dataDir);
        QuizService quizService = new QuizService(repository);
        AnalyticsService analyticsService = new AnalyticsService();
        ConsoleUI ui = new ConsoleUI(new Scanner(System.in), quizService, analyticsService);
        System.out.println("Mode: " + (demo ? "DEMO" : "LIVE"));
        System.out.println("Runtime directory: " + dataDir);
        ui.run();
    }
}
