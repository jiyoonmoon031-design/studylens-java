import java.nio.file.Path;
import java.util.Scanner;

/** 프로그램 진입점. 안전한 파일 저장이 통합되기 전에는 대화형 메뉴를 열지 않는다. */
public class Main {
    public static void main(String[] args) {
        if (args.length > 1 || (args.length == 1 && !args[0].equals("--demo"))) {
            System.err.println("Usage: java -cp out Main [--demo]");
            System.exit(2);
        }
        boolean demo = args.length == 1;
        Path dataDir = Path.of("runtime", demo ? "demo" : "live");
        // Stage 03: 의존성 조립까지 확인한다. 파일 초기화와 메뉴 실행은 F08 구현 후 연결한다.
        FileRepository repository = new FileRepository(dataDir);
        QuizService quizService = new QuizService(repository);
        AnalyticsService analyticsService = new AnalyticsService();
        ConsoleUI ui = new ConsoleUI(new Scanner(System.in), quizService, analyticsService);
        System.out.println("Mode: " + (demo ? "DEMO" : "LIVE"));
        System.out.println("Runtime directory: " + dataDir);
        System.out.println("StudyLens - Stage 03 service and console UI implemented");
        System.out.println("Interactive mode is disabled until Stage 04 safe file persistence integration.");
        // ui.run()은 Stage 04에서 repository.initialize(), quizService.load() 이후 연결한다.
    }
}
